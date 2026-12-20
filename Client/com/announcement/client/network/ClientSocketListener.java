/*
- ClientSocketListener.java
- Maintains the TCP connection to the Server on a background thread.
 *
- - Sends LIST on connect and on manual refresh.
- - Receives LIST responses and BROADCAST updates.
- - Reconnects automatically every few seconds after a disconnect.
- - Never touches Swing directly; the UI listener is called with data and the
-   frame forwards updates to the Event Dispatch Thread.
 */
package com.announcement.client.network; // Puts this file inside the client network folder.

import com.announcement.client.config.ClientConfig; // Reads the saved Server IP address and port.
import com.announcement.client.model.Announcement; // Data model representing one announcement post.

import java.io.BufferedReader; // Reads text lines sent by the Server.
import java.io.IOException; // Signals network read/write or disconnect errors.
import java.io.InputStreamReader; // Converts raw socket bytes into characters.
import java.io.OutputStreamWriter; // Converts outgoing characters into UTF-8 bytes.
import java.io.PrintWriter; // Sends text lines over the socket.
import java.net.InetSocketAddress; // Combines host IP and port with a connect timeout.
import java.net.Socket; // TCP network connection to the Server.
import java.nio.charset.StandardCharsets; // Forces consistent UTF-8 encoding.
import java.util.ArrayList; // Resizable list for stored announcements.
import java.util.Base64; // Decodes Base64-encoded protocol fields.
import java.util.Comparator; // Sorts announcements from newest to oldest.
import java.util.List; // Ordered collection type.

public class ClientSocketListener { // Background network worker that keeps the Client synced with the Server.

    /** Callbacks used by the UI. They are invoked from a background thread. */
    public interface Listener { // Contract implemented by the UI window to receive connection and data updates.
        void onConnectionChanged(boolean connected); // Called when online/offline status changes.

        void onAnnouncementsChanged(List<Announcement> announcements); // Called whenever the announcement list changes.
    }

    private static final int CONNECT_TIMEOUT_MS = 5000; // Gives up on a single connect attempt after 5 seconds.
    private static final int RETRY_DELAY_MS = 4000; // Waits 4 seconds before trying to reconnect after a failure.

    private final Listener listener; // UI callback target.
    private final List<Announcement> announcements = new ArrayList<>(); // Local cache of announcements from the Server.

    private volatile boolean running = false; // True while the background connection loop should stay alive.
    private volatile boolean connected = false; // True while an active TCP connection is open.
    private final Object retryLock = new Object(); // Lock used to wake up the reconnect sleep early.
    private boolean reconnectRequested = false; // Flags that the user asked for an immediate reconnect.

    private Socket socket; // Active or in-progress TCP socket.
    private PrintWriter writer; // Outgoing message writer for the current socket.
    private Thread worker; // Background thread running `connectionLoop`.

    public ClientSocketListener(Listener listener) { // Saves the UI listener callback.
        this.listener = listener; // Stores the listener reference.
    }

    /** Starts the connection loop. Safe to call once. */
    public synchronized void start() { // Launches the background socket thread if not already running.
        if (running) { // Prevents starting duplicate threads.
            return; // Already running.
        }
        running = true; // Marks the loop as active.
        worker = new Thread(this::connectionLoop, "client-socket"); // Creates a named background thread.
        worker.setDaemon(true); // Allows the JVM to exit even if this thread is waiting.
        worker.start(); // Starts the connection loop.
    }

    /** Stops the loop and closes the socket (called when the window closes). */
    public synchronized void stop() { // Cleanly shuts down networking when the app closes.
        running = false; // Stops the reconnect loop.
        closeConnection(); // Closes any open socket.
        synchronized (retryLock) { // Wakes up the retry timer if it's sleeping.
            retryLock.notifyAll(); // Releases waiting threads.
        }
        if (worker != null) { // If a worker thread exists...
            worker.interrupt(); // ...interrupts any blocking wait.
        }
    }

    /**
- Drops the current connection and reconnects immediately using the
- current values in ClientConfig. Safe to call from the UI thread.
     */
    public void reconnect() { // Forces a fresh connection (used after changing Server settings).
        synchronized (retryLock) { // Signals the loop to skip the 4-second wait.
            reconnectRequested = true; // Marks immediate reconnect requested.
            retryLock.notifyAll(); // Wakes the background thread.
        }
        closeConnection(); // Drops the old socket so `connectAndRead` exits and retries.
    }

    /** Asks the Server for the current announcement list (manual refresh). */
    public void requestRefresh() { // Sends a `LIST` command if currently connected.
        if (connected) { // Only writes when a socket is open.
            sendListRequest(); // Requests fresh announcements from the Server.
        }
    }

    public List<Announcement> getAnnouncements() { // Returns a safe copy of the cached announcements.
        synchronized (this) { // Prevents reading while the list is being updated.
            return new ArrayList<>(announcements); // Snapshot copy.
        }
    }

    // ----- connection handling -------------------------------------------

    private void connectionLoop() { // Main background loop: connect, listen, retry on disconnect.
        while (running) { // Keeps trying until `stop()` is called.
            try { // Attempts one full connection session.
                connectAndRead(); // Connects, requests initial list, and reads incoming lines.
            } catch (IOException e) { // Connection failed or dropped mid-session.
                // Could not connect or the connection was lost. Retry below. // Handled by the retry wait.
            } finally { // Always cleans up the socket after an attempt.
                closeConnection(); // Closes socket and reports disconnect if it was open.
            }
            if (!running) { // Exit immediately if the window closed.
                break; // Breaks out of the loop.
            }
            // Let the UI know we are offline (also covers the first attempt).
            listener.onConnectionChanged(false); // Updates the status indicator to offline/reconnecting.
            synchronized (retryLock) { // Waits before the next retry unless `reconnect()` wakes us.
                if (running && !reconnectRequested) { // Only sleep if no immediate reconnect was asked for.
                    try { // Waits up to `RETRY_DELAY_MS`.
                        retryLock.wait(RETRY_DELAY_MS); // Pause before retrying.
                    } catch (InterruptedException e) { // Thread was interrupted during shutdown.
                        Thread.currentThread().interrupt(); // Restores interrupt flag.
                        break; // Exits loop.
                    }
                }
                reconnectRequested = false; // Resets the one-shot reconnect flag.
            }
        }
    }

    private void connectAndRead() throws IOException { // Opens the TCP connection and streams Server messages.
        Socket newSocket = new Socket(); // Creates an unconnected socket.
        synchronized (this) { // Publishes the socket so `stop()` or `reconnect()` can cancel it.
            if (!running) { // Abort if stopped before connecting.
                return; // Exit early.
            }
            // Publish the socket before connecting so reconnect()/stop() can
            // abort a connection attempt that is still in progress.
            socket = newSocket; // Stores reference to the in-progress socket.
        }

        newSocket.connect( // Connects to the Server IP and port from `ClientConfig`.
                new InetSocketAddress(ClientConfig.getHost(), ClientConfig.getPort()), // Target endpoint.
                CONNECT_TIMEOUT_MS); // Timeout in milliseconds.
        BufferedReader newReader = new BufferedReader( // Line-based UTF-8 reader for incoming Server messages.
                new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8)); // Wraps socket input.
        PrintWriter newWriter = new PrintWriter( // Auto-flushing UTF-8 writer for outgoing commands.
                new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true); // Wraps socket output.

        synchronized (this) { // Verifies the socket wasn't cancelled while connecting.
            if (!running || socket != newSocket || newSocket.isClosed()) { // Stale or cancelled connection...
                try { // ...close it cleanly.
                    newSocket.close(); // Closes the extra socket.
                } catch (IOException ignored) { // Ignore close errors.
                    // Already closed. // Nothing more to do.
                }
                return; // Exit without marking connected.
            }
            writer = newWriter; // Saves the writer for refresh requests.
        }

        connected = true; // Marks session as live.
        listener.onConnectionChanged(true); // Tells the UI we are online.

        sendListRequest(); // Fetches the initial list of announcements right away.

        String line; // Holds each incoming protocol line.
        while (running && (line = newReader.readLine()) != null) { // Reads until disconnect or shutdown.
            handleLine(line); // Parses and applies the Server message.
        }
        if (running) { // If we exited because the Server closed the stream...
            throw new IOException("Server closed the connection."); // ...trigger the reconnect loop.
        }
    }

    private void closeConnection() { // Closes the current socket and notifies the UI if it was connected.
        boolean wasConnected = connected; // Remembers previous online state.
        connected = false; // Marks offline.
        synchronized (this) { // Safely clears socket and writer references.
            if (socket != null) { // Close socket if present.
                try { // Attempt close.
                    socket.close(); // Drops the TCP connection.
                } catch (IOException ignored) { // Ignore close errors.
                    // Already closed. // Safe to ignore.
                }
            }
            socket = null; // Clears socket reference.
            writer = null; // Clears writer reference.
        }
        if (wasConnected) { // Only fire a disconnect callback if we had been online.
            listener.onConnectionChanged(false); // Updates UI status.
        }
    }

    private void sendListRequest() { // Sends the `LIST|0` protocol command to the Server.
        PrintWriter w; // Local copy of the writer reference.
        synchronized (this) { // Safely grabs the current writer.
            w = writer; // Current writer.
        }
        if (w != null) { // If still available...
            synchronized (w) { // Synchronizes writes on this stream.
                w.println("LIST|0"); // Sends the request line.
            }
        }
    }

    // ----- protocol handling ---------------------------------------------

    private void handleLine(String line) { // Parses `ACK` (LIST responses) and `BROADCAST` push updates.
        String[] parts = line.split("\\|", -1); // Splits pipe-delimited protocol fields, keeping empty tails.
        if (parts.length < 2) { // Ignores malformed lines.
            return; // Nothing to process.
        }

        if ("ACK".equals(parts[0])) { // Response to a command like `LIST`.
            // LIST response: ACK|0|OK|<base64 payload>
            if (parts.length >= 4 && "0".equals(parts[1]) && "OK".equals(parts[2])) { // Checks valid LIST reply.
                List<Announcement> list = parseAnnouncements(decode(parts[3])); // Decodes and parses all records.
                synchronized (this) { // Replaces cached list thread-safely.
                    announcements.clear(); // Removes old items.
                    announcements.addAll(list); // Loads fresh items.
                    sortNewestFirst(); // Orders newest announcements first.
                }
                notifyAnnouncements(); // Pushes the updated list to the UI listener.
            }
            return; // Done handling ACK.
        }

        if ("BROADCAST".equals(parts[0]) && parts.length >= 4) { // Real-time push from the Server.
            String action = decode(parts[2]); // Action name: CREATED, UPDATED, or DELETED.
            String payload = decode(parts[3]); // Encoded announcement record or deleted ID.
            try { // Guards against bad/corrupted broadcast payloads.
                synchronized (this) { // Updates the local cache thread-safely.
                    if ("CREATED".equals(action) || "UPDATED".equals(action)) { // New or edited post...
                        Announcement changed = parseAnnouncement(payload); // Parses the updated announcement.
                        removeById(changed.getId()); // Removes any older copy with the same ID.
                        announcements.add(changed); // Adds the new/updated version.
                        sortNewestFirst(); // Keeps the list sorted newest-first.
                    } else if ("DELETED".equals(action)) { // Removed post...
                        removeById(payload); // Deletes it from the local cache.
                    }
                }
                notifyAnnouncements(); // Pushes the updated list to the UI listener.
            } catch (RuntimeException e) { // Malformed data or decode error.
                System.err.println("Ignoring malformed broadcast: " + e.getMessage()); // Logs and keeps running.
            }
        }
    }

    private List<Announcement> parseAnnouncements(String payload) { // Splits semicolon-separated records into a list.
        List<Announcement> result = new ArrayList<>(); // Output list.
        if (payload == null || payload.isEmpty()) { // Empty server list.
            return result; // Returns empty list.
        }
        for (String record : payload.split(";")) { // Loops through each announcement record.
            if (record.isEmpty()) { // Skips trailing/empty segments.
                continue; // Next record.
            }
            try { // Parses one record safely.
                result.add(parseAnnouncement(record)); // Adds valid announcement.
            } catch (RuntimeException e) { // Skips corrupted entries without breaking the whole list.
                System.err.println("Ignoring malformed announcement: " + e.getMessage()); // Logs bad record.
            }
        }
        return result; // Returns parsed announcements.
    }

    private Announcement parseAnnouncement(String record) { // Converts one comma-delimited Base64 record into an `Announcement`.
        String[] parts = record.split(",", -1); // Splits the 6 expected fields.
        if (parts.length < 6) { // Ensures all required fields exist.
            throw new IllegalArgumentException("Not enough fields"); // Rejects incomplete record.
        }
        return new Announcement( // Builds the `Announcement` object.
                decode(parts[0]), // ID.
                decode(parts[1]), // Title.
                decode(parts[2]), // Message body.
                Long.parseLong(parts[3]), // Created-at timestamp.
                decode(parts[4]), // Duration label.
                Long.parseLong(parts[5])); // Expiration timestamp.
    }

    private void removeById(String id) { // Deletes any cached announcement matching `id`.
        announcements.removeIf(a -> a.getId().equals(id)); // Removes matching entry in place.
    }

    private void sortNewestFirst() { // Sorts cached announcements with the most recent post at index 0.
        announcements.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed()); // Descending order by `createdAt`.
    }

    private void notifyAnnouncements() { // Sends a snapshot of the current list to the UI callback.
        listener.onAnnouncementsChanged(getAnnouncements()); // Background-thread callback; UI forwards to EDT.
    }

    private static String decode(String value) { // Decodes a Base64 UTF-8 string, or returns "" if blank/null.
        if (value == null || value.isEmpty()) { // Nothing to decode.
            return ""; // Safe empty string.
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8); // Decodes bytes to UTF-8 text.
    }
}