/*
 * ClientSocketListener.java
 * Maintains the TCP connection to the Server on a background thread.
 *
 * - Sends LIST on connect and on manual refresh.
 * - Receives LIST responses and BROADCAST updates.
 * - Reconnects automatically every few seconds after a disconnect.
 * - Never touches Swing directly; the UI listener is called with data and the
 *   frame forwards updates to the Event Dispatch Thread.
 */
package com.announcement.client.network; // Sets the client network package so the compiler resolves same-package visibility for later classes.

import com.announcement.client.config.ClientConfig; // Reads saved host/port settings so connectAndRead() knows which server address to dial.
import com.announcement.client.model.Announcement; // Imports the announcement model so cache methods can store and sort typed records.

import java.io.BufferedReader; // Buffers inbound lines so connectAndRead() can pull complete protocol frames efficiently.
import java.io.IOException; // Declares transport/read/close errors so connectionLoop() can catch disconnects and retry.
import java.io.InputStreamReader; // Decodes inbound socket bytes into characters so BufferedReader can split text lines.
import java.io.OutputStreamWriter; // Encodes outgoing characters into UTF-8 bytes so PrintWriter can write to the socket.
import java.io.PrintWriter; // Sends text lines over the socket so sendListRequest() can frame LIST commands.
import java.net.InetSocketAddress; // Pairs host and port so newSocket.connect() has a timeout-bounded target.
import java.net.Socket; // Holds the live TCP socket so connectAndRead() and closeConnection() share one connection.
import java.nio.charset.StandardCharsets; // Locks in UTF-8 so readers, writers, and decode() agree on byte representations.
import java.util.ArrayList; // Provides a growable list so announcements and snapshots can be copied safely.
import java.util.Base64; // Decodes Base64 protocol fields so handleLine() and parseAnnouncement() recover original text.
import java.util.Comparator; // Supplies ordering logic so sortNewestFirst() ranks announcements descending by createdAt.
import java.util.List; // Exposes an ordered list type for listener callbacks and snapshots.

public class ClientSocketListener { // Runs the background sync loop that connects, caches announcements, and pushes UI updates.

    /** Callbacks used by the UI. They are invoked from a background thread. */
    public interface Listener { // Defines the UI contract so the window receives connection and data events without touching Swing here.
        void onConnectionChanged(boolean connected); // Reports online/offline transitions so the UI can update its status indicator.

        void onAnnouncementsChanged(List<Announcement> announcements); // Delivers updated snapshots so the UI can re-render posts on the EDT.
    }

    private static final int CONNECT_TIMEOUT_MS = 5000; // Caps each dial attempt so connectAndRead() fails fast on unreachable servers.
    private static final int RETRY_DELAY_MS = 4000; // Sets the backoff wait so connectionLoop() pauses before re-dialing.

    private final Listener listener; // Stores the UI callback target so connectionLoop(), closeConnection(), and notifyAnnouncements() can notify it.
    private final List<Announcement> announcements = new ArrayList<>(); // Holds the local cache so handleLine() can merge updates and getAnnouncements() can snapshot it.

    private volatile boolean running = false; // Controls the loop lifecycle across threads so stop() and connectionLoop() exit cleanly.
    private volatile boolean connected = false; // Tracks active socket state so requestRefresh() and closeConnection() guard writes and callbacks.
    private final Object retryLock = new Object(); // Coordinates timed retry waits so reconnect() and stop() can wake connectionLoop() early.
    private boolean reconnectRequested = false; // Flags a manual retry so connectionLoop() skips RETRY_DELAY_MS on the next pass.

    private Socket socket; // Publishes the active/in-progress socket so stop() and reconnect() can abort a pending handshake.
    private PrintWriter writer; // Holds the current outbound stream so sendListRequest() can write LIST|0 safely.
    private Thread worker; // Tracks the background thread so stop() can interrupt any blocking wait during shutdown.

    public ClientSocketListener(Listener listener) { // Accepts the UI callback target before start() is called.
        this.listener = listener; // Saves listener so later lifecycle and protocol methods can emit events.
    }

    /** Starts the connection loop. Safe to call once. */
    public synchronized void start() { // Serializes startup so concurrent callers cannot spawn duplicate worker threads.
        if (running) { // Checks prior state so an active listener is not started twice.
            return; // Exits early without creating another thread.
        }
        running = true; // Enables the loop before starting worker so connectionLoop() enters its while condition.
        worker = new Thread(this::connectionLoop, "client-socket"); // Binds the new thread to connectionLoop() for background I/O.
        worker.setDaemon(true); // Allows JVM exit even if worker is waiting so shutdown never hangs on the socket thread.
        worker.start(); // Launches the loop so initial connection and sync begin immediately.
    }

    /** Stops the loop and closes the socket (called when the window closes). */
    public synchronized void stop() { // Coordinates full teardown so sockets, timers, and threads shut down together.
        running = false; // Clears the loop flag first so connectionLoop() stops retrying after cleanup.
        closeConnection(); // Drops any open socket and clears writer so blocked reads unblock immediately.
        synchronized (retryLock) { // Locks the retry monitor so notifyAll() safely wakes a sleeping backoff.
            retryLock.notifyAll(); // Releases connectionLoop() from retryLock.wait() if it was sleeping.
        }
        if (worker != null) { // Guards against stopping before start() so null never throws.
            worker.interrupt(); // Interrupts any remaining wait/sleep so shutdown finishes promptly.
        }
    }

    /**
     * Drops the current connection and reconnects immediately using the
     * current values in ClientConfig. Safe to call from the UI thread.
     */
    public void reconnect() { // Forces an immediate re-dial after host/port changes without waiting 4 seconds.
        synchronized (retryLock) { // Synchronizes flag mutation with connectionLoop()'s retry wait.
            reconnectRequested = true; // Tells the next loop pass to bypass RETRY_DELAY_MS.
            retryLock.notifyAll(); // Wakes connectionLoop() early if it is currently sleeping.
        }
        closeConnection(); // Closes the old socket so connectAndRead() exits and enters the retry pass right away.
    }

    /** Asks the Server for the current announcement list (manual refresh). */
    public void requestRefresh() { // Triggers an on-demand sync when the user hits refresh.
        if (connected) { // Guards against writing to a closed stream so offline refreshes no-op safely.
            sendListRequest(); // Sends LIST|0 over the live socket to fetch fresh records.
        }
    }

    public List<Announcement> getAnnouncements() { // Returns a defensive copy so callers never mutate the internal cache.
        synchronized (this) { // Synchronizes with handleLine()'s cache mutations so snapshots stay consistent.
            return new ArrayList<>(announcements); // Copies the current list for notifyAnnouncements() or external callers.
        }
    }

    // ----- connection handling -------------------------------------------

    private void connectionLoop() { // Drives repeated connect/read sessions and backoff retries until stopped.
        while (running) { // Loops across sessions so transient drops recover automatically.
            try { // Isolates one session's errors so the retry/cleanup path always runs.
                connectAndRead(); // Connects, requests initial LIST, and processes incoming lines until disconnect.
            } catch (IOException e) { // Absorbs connect/read/EOF failures so the loop can wait and retry.
                // Could not connect or the connection was lost. Retry below. // Handled by finally and the retry wait.
            } finally { // Guarantees socket teardown after every attempt, whether it threw or returned.
                closeConnection(); // Closes the socket, clears state, and emits offline if previously connected.
            }
            if (!running) { // Checks shutdown flag after cleanup so stop() exits without extra callbacks.
                break; // Leaves connectionLoop() cleanly.
            }
            // Let the UI know we are offline (also covers the first attempt).
            listener.onConnectionChanged(false); // Keeps the UI in an offline/reconnecting state during the backoff window.
            synchronized (retryLock) { // Coordinates timed sleep with reconnect() and stop().
                if (running && !reconnectRequested) { // Skips sleeping when shutdown happened or immediate reconnect was requested.
                    try { // Guards the timed wait against interruption during app exit.
                        retryLock.wait(RETRY_DELAY_MS); // Pauses before re-dialing unless woken early.
                    } catch (InterruptedException e) { // Handles interrupt from stop() so the thread exits promptly.
                        Thread.currentThread().interrupt(); // Restores the interrupt status for clean thread termination.
                        break; // Exits the retry loop immediately.
                    }
                }
                reconnectRequested = false; // Consumes the one-shot override so later drops wait normally again.
            }
        }
    }

    private void connectAndRead() throws IOException { // Establishes one TCP session, loads initial data, and streams updates.
        Socket newSocket = new Socket(); // Creates an unconnected socket so connect() can enforce CONNECT_TIMEOUT_MS.
        synchronized (this) { // Synchronizes socket publication with stop() and reconnect().
            if (!running) { // Aborts before dialing if shutdown happened right before this block.
                return; // Exits early without opening a connection.
            }
            // Publish the socket before connecting so reconnect()/stop() can
            // abort a connection attempt that is still in progress.
            socket = newSocket; // Exposes newSocket to closeConnection() so in-flight dials can be cancelled.
        }

        newSocket.connect( // Dials the configured host/port with a timeout so unreachable servers throw cleanly.
                new InetSocketAddress(ClientConfig.getHost(), ClientConfig.getPort()), // Builds the endpoint from current settings.
                CONNECT_TIMEOUT_MS); // Bounds the handshake wait to 5 seconds.
        BufferedReader newReader = new BufferedReader( // Wraps inbound bytes as UTF-8 lines for the read loop below.
                new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8)); // Decodes socket input into characters.
        PrintWriter newWriter = new PrintWriter( // Wraps outbound bytes with auto-flush so LIST requests leave immediately.
                new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true); // Encodes socket output as UTF-8.

        synchronized (this) { // Re-checks cancellation after the blocking handshake completes.
            if (!running || socket != newSocket || newSocket.isClosed()) { // Detects if stop() or reconnect() superseded this socket.
                try { // Guards cleanup of the superseded socket.
                    newSocket.close(); // Closes the stale socket so no orphan TCP connection remains.
                } catch (IOException ignored) { // Ignores errors if already closed by reconnect()/stop().
                    // Already closed. // Safe to continue returning.
                }
                return; // Exits without publishing writer or marking connected.
            }
            writer = newWriter; // Publishes the live writer so sendListRequest() and requestRefresh() can use it.
        }

        connected = true; // Marks the session live before notifying the UI or sending LIST.
        listener.onConnectionChanged(true); // Updates the UI status indicator to online.

        sendListRequest(); // Fetches the initial announcement snapshot right after connecting.

        String line; // Holds each server frame for handleLine().
        while (running && (line = newReader.readLine()) != null) { // Streams lines from newReader until EOF or stop().
            handleLine(line); // Applies ACK list responses and BROADCAST mutations to the cache.
        }
        if (running) { // Distinguishes a server-initiated EOF from an intentional stop().
            throw new IOException("Server closed the connection."); // Forces connectionLoop() into its reconnect backoff.
        }
    }

    private void closeConnection() { // Tears down the current socket/writer and reports disconnect once if online.
        boolean wasConnected = connected; // Captures prior state before clearing so the callback fires only if online.
        connected = false; // Marks offline immediately so requestRefresh() stops sending.
        synchronized (this) { // Serializes socket/writer teardown against connectAndRead() and sendListRequest().
            if (socket != null) { // Guards null socket so repeated closeConnection() calls are safe.
                try { // Guards socket close against I/O exceptions.
                    socket.close(); // Drops the TCP connection and unblocks any pending readLine().
                } catch (IOException ignored) { // Ignores errors during teardown.
                    // Already closed. // Safe to proceed to clearing references.
                }
            }
            socket = null; // Clears the socket reference after closing.
            writer = null; // Clears the writer reference so sendListRequest() skips writes.
        }
        if (wasConnected) { // Uses the saved flag so initial failed attempts don't double-report disconnect.
            listener.onConnectionChanged(false); // Notifies the UI that the live session ended.
        }
    }

    private void sendListRequest() { // Sends LIST|0 over the current writer if one is published.
        PrintWriter w; // Snapshots the writer reference so closing mid-call won't NPE.
        synchronized (this) { // Reads writer under the same lock used by connectAndRead() and closeConnection().
            w = writer; // Captures the active PrintWriter for this send.
        }
        if (w != null) { // Skips writing if the connection already closed.
            synchronized (w) { // Serializes writes on the stream so concurrent calls cannot interleave lines.
                w.println("LIST|0"); // Transmits and flushes the LIST command to the server.
            }
        }
    }

    // ----- protocol handling ---------------------------------------------

    private void handleLine(String line) { // Routes ACK list replies and BROADCAST updates into the local cache.
        String[] parts = line.split("\\|", -1); // Splits pipe-delimited fields while keeping empty trailing slots.
        if (parts.length < 2) { // Rejects truncated frames before inspecting message type.
            return; // Ignores malformed input and waits for the next line.
        }

        if ("ACK".equals(parts[0])) { // Handles command responses such as the initial or refreshed LIST reply.
            // LIST response: ACK|0|OK|<base64 payload>
            if (parts.length >= 4 && "0".equals(parts[1]) && "OK".equals(parts[2])) { // Confirms this ACK is a valid LIST payload.
                List<Announcement> list = parseAnnouncements(decode(parts[3])); // Decodes Base64 and parses all records into models.
                synchronized (this) { // Locks the cache while replacing its contents atomically.
                    announcements.clear(); // Removes stale cached posts before loading the snapshot.
                    announcements.addAll(list); // Populates the cache with the server's current list.
                    sortNewestFirst(); // Orders the refreshed cache descending by createdAt.
                }
                notifyAnnouncements(); // Pushes the new snapshot to the UI listener after releasing the lock.
            }
            return; // Stops processing after handling the ACK frame.
        }

        if ("BROADCAST".equals(parts[0]) && parts.length >= 4) { // Handles real-time server push events.
            String action = decode(parts[2]); // Decodes the mutation verb (CREATED, UPDATED, or DELETED) for branching.
            String payload = decode(parts[3]); // Decodes the record or ID so the cache branch can apply it.
            try { // Isolates malformed broadcasts so one bad push does not drop the socket.
                synchronized (this) { // Synchronizes cache mutation with getAnnouncements() and ACK replaces.
                    if ("CREATED".equals(action) || "UPDATED".equals(action)) { // Handles both new posts and edits identically.
                        Announcement changed = parseAnnouncement(payload); // Converts the decoded record into an Announcement.
                        removeById(changed.getId()); // Evicts any prior copy so updates do not duplicate entries.
                        announcements.add(changed); // Inserts the new or edited post into the cache.
                        sortNewestFirst(); // Re-sorts the cache so the UI stays newest-first.
                    } else if ("DELETED".equals(action)) { // Handles post removals where payload is the announcement ID.
                        removeById(payload); // Deletes the matching entry from the cache.
                    }
                }
                notifyAnnouncements(); // Publishes the updated cache snapshot to the UI listener.
            } catch (RuntimeException e) { // Catches decode, parse, or field-count errors from bad payloads.
                System.err.println("Ignoring malformed broadcast: " + e.getMessage()); // Logs the error and keeps the connection alive.
            }
        }
    }

    private List<Announcement> parseAnnouncements(String payload) { // Splits semicolon-joined records into a list of models.
        List<Announcement> result = new ArrayList<>(); // Collects valid records so partial corruption doesn't wipe the list.
        if (payload == null || payload.isEmpty()) { // Handles an empty server list before splitting.
            return result; // Returns an empty list without creating blank entries.
        }
        for (String record : payload.split(";")) { // Iterates serialized records produced by the server.
            if (record.isEmpty()) { // Skips trailing empty segments from split(";").
                continue; // Moves to the next record.
            }
            try { // Guards per-record parsing so one bad entry is skipped.
                result.add(parseAnnouncement(record)); // Parses record into an Announcement and appends to result.
            } catch (RuntimeException e) { // Catches malformed fields or bad timestamps on one record.
                System.err.println("Ignoring malformed announcement: " + e.getMessage()); // Logs the skip and continues parsing.
            }
        }
        return result; // Returns all successfully parsed announcements to handleLine().
    }

    private Announcement parseAnnouncement(String record) { // Converts one comma-delimited Base64 record into an Announcement.
        String[] parts = record.split(",", -1); // Splits into the 6 protocol fields while preserving empty slots.
        if (parts.length < 6) { // Guards array indexing before decoding or parsing timestamps.
            throw new IllegalArgumentException("Not enough fields"); // Signals a truncated record to the caller's catch block.
        }
        return new Announcement( // Constructs the model from decoded strings and parsed epoch timestamps.
                decode(parts[0]), // Decodes the announcement ID for the constructor.
                decode(parts[1]), // Decodes the title for the constructor.
                decode(parts[2]), // Decodes the message body for the constructor.
                Long.parseLong(parts[3]), // Parses creation epoch millis for the constructor.
                decode(parts[4]), // Decodes the duration label for the constructor.
                Long.parseLong(parts[5])); // Parses expiration epoch millis for the constructor.
    }

    private void removeById(String id) { // Evicts any cached announcement matching id before insert or on delete.
        announcements.removeIf(a -> a.getId().equals(id)); // Mutates announcements in place so duplicates cannot linger.
    }

    private void sortNewestFirst() { // Orders cached announcements descending by createdAt for UI display.
        announcements.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed()); // Reorders announcements in place.
    }

    private void notifyAnnouncements() { // Emits a snapshot copy so the UI callback sees a consistent list.
        listener.onAnnouncementsChanged(getAnnouncements()); // Passes a snapshot to listener; the frame forwards it to the EDT.
    }

    private static String decode(String value) { // Decodes Base64 UTF-8 wire text or returns "" for blank/null inputs.
        if (value == null || value.isEmpty()) { // Prevents Base64 decoder errors on missing fields.
            return ""; // Returns an empty string for callers.
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8); // Converts decoded bytes back to UTF-8 text.
    }
}