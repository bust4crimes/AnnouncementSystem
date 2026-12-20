/*
- AdminSocketClient.java
- TCP client used by the Admin application. Sends protocol requests and waits
- for the matching ACK response (matched by request id).
 *
- Blocking network calls must never run on the Swing Event Dispatch Thread;
- callers use SwingWorker for that reason.
 */
package com.announcement.admin.network; // Puts this file inside the admin network folder.

import com.announcement.admin.config.AdminConfig; // Reads the saved Server IP and port.
import com.announcement.admin.model.Announcement; // Brings in the Announcement data model.

import java.io.BufferedReader; // Reads incoming lines from the Server efficiently.
import java.io.IOException; // Signals network or protocol errors.
import java.io.InputStreamReader; // Converts incoming socket bytes into text.
import java.io.OutputStreamWriter; // Converts outgoing text into socket bytes.
import java.io.PrintWriter; // Sends line-based messages to the Server.
import java.net.InetSocketAddress; // Combines host IP and port into a connection target.
import java.net.Socket; // Represents the live TCP network connection.
import java.nio.charset.StandardCharsets; // Ensures UTF-8 text encoding across machines.
import java.util.ArrayList; // Resizable list for announcement records.
import java.util.Base64; // Encodes/decodes text safely so special characters don't break delimiters.
import java.util.List; // Ordered collection type.
import java.util.concurrent.BlockingQueue; // Thread-safe queue for responses coming from the background reader.
import java.util.concurrent.LinkedBlockingQueue; // Queue implementation that lets threads wait for items.
import java.util.concurrent.TimeUnit; // Time units (like milliseconds) for wait timeouts.
import java.util.concurrent.atomic.AtomicInteger; // Thread-safe counter for unique request IDs.

public class AdminSocketClient { // Handles TCP communication between the Admin app and the Server.

    private static final int CONNECT_TIMEOUT_MS = 5000; // Wait up to 5 seconds when first connecting.
    private static final int RESPONSE_TIMEOUT_MS = 10000; // Wait up to 10 seconds for a Server reply.

    private final BlockingQueue<String> incoming = new LinkedBlockingQueue<>(); // Holds ACK lines read from the Server.
    private final AtomicInteger requestCounter = new AtomicInteger(0); // Generates 1, 2, 3... for each request.

    private Socket socket; // Active TCP socket to the Server.
    private BufferedReader reader; // Stream for reading lines sent by the Server.
    private PrintWriter writer; // Stream for sending lines to the Server.
    private Thread readerThread; // Background thread that continuously listens for Server messages.
    private volatile boolean connected = false; // Tracks whether the connection is alive (visible across threads).

    /** Opens the TCP connection and starts the response reader thread. */
    public synchronized void connect() throws IOException { // Connects to the Server (one caller at a time).
        if (connected) { // Already connected, so nothing to do.
            return; // Exit early.
        }
        Socket newSocket = new Socket(); // Creates an unconnected socket.
        newSocket.connect( // Attempts to reach the Server with a timeout.
                new InetSocketAddress(AdminConfig.getHost(), AdminConfig.getPort()), // Target IP and port from settings.
                CONNECT_TIMEOUT_MS); // Stops trying after 5 seconds.
        socket = newSocket; // Saves the connected socket.
        reader = new BufferedReader( // Sets up UTF-8 text reading.
                new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8)); // Wraps the socket input stream.
        writer = new PrintWriter( // Sets up UTF-8 line writing with auto-flush.
                new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true); // Wraps the socket output stream.
        connected = true; // Marks the client as connected.

        readerThread = new Thread(this::readLoop, "admin-socket-reader"); // Creates the background listener thread.
        readerThread.setDaemon(true); // Lets the JVM exit cleanly even if this thread is still waiting.
        readerThread.start(); // Starts listening for Server replies.
    }

    private void readLoop() { // Constantly reads lines from the Server until disconnected.
        try { // Guards against socket disconnects or read errors.
            String line; // Holds one line received from the Server.
            while ((line = reader.readLine()) != null) { // Loops while the Server stays open.
                // Only acknowledgements matter to the Admin application.
                if (line.startsWith("ACK|")) { // Filters out non-ACK messages.
                    incoming.add(line); // Queues the ACK for `sendRequest` to match.
                }
            }
        } catch (IOException e) { // Socket closed or broke unexpectedly.
            // Connection closed or broken; handled below.
        } finally { // Always runs when the read loop ends.
            connected = false; // Marks the connection as closed.
        }
    }

    /**
- Sends one request and waits for its acknowledgement.
     *
- @return the decoded payload of a successful response
- @throws IOException when the connection fails, the server reports an
-                     error, or the response times out
     */
    public String sendRequest(String type, String... plainFields) throws IOException { // Sends a command and waits for its matching ACK.
        if (!connected) { // Fails fast if not connected.
            throw new IOException("Not connected to the server."); // Reports disconnected state.
        }
        int requestId = requestCounter.incrementAndGet(); // Assigns a unique ID to match the reply.
        StringBuilder sb = new StringBuilder(type).append('|').append(requestId); // Builds `TYPE|id`.
        for (String field : plainFields) { // Loops through each argument.
            sb.append('|').append(encode(field)); // Appends Base64-encoded field separated by `|`.
        }

        PrintWriter w = writer; // Local copy of the writer reference.
        if (w == null) { // Extra safety check if disconnected mid-call.
            throw new IOException("Not connected to the server."); // Reports disconnected state.
        }
        synchronized (w) { // Prevents two threads from interleaving a single line.
            w.println(sb.toString()); // Sends the request line to the Server.
        }

        long deadline = System.currentTimeMillis() + RESPONSE_TIMEOUT_MS; // Computes when to give up waiting.
        while (true) { // Waits until the matching ACK arrives, times out, or drops.
            long remaining = deadline - System.currentTimeMillis(); // How much wait time is left.
            if (remaining <= 0) { // Ran out of time waiting for the Server.
                throw new IOException("Timed out waiting for the server response."); // Reports timeout.
            }
            if (!connected && incoming.isEmpty()) { // Connection dropped with no queued reply left.
                throw new IOException("Connection to the server was lost."); // Reports lost connection.
            }
            String response; // Next ACK line from the queue.
            try { // Handles thread interruption while waiting.
                response = incoming.poll(remaining, TimeUnit.MILLISECONDS); // Waits for an ACK up to `remaining` ms.
            } catch (InterruptedException e) { // Thread was interrupted while waiting.
                Thread.currentThread().interrupt(); // Preserves the interrupt flag.
                throw new IOException("Request interrupted."); // Reports cancellation.
            }
            if (response == null) { // Poll timed out on this pass; loop checks deadline again.
                continue; // Next iteration.
            }
            String[] parts = split(response); // Splits `ACK|id|STATUS|payload`.
            if (parts.length < 3) { // Malformed ACK line.
                continue; // Ignore and keep waiting.
            }
            if (!parts[1].equals(String.valueOf(requestId))) { // Not the reply for this request ID.
                // Response for an older request - ignore it.
                continue; // Keep waiting for the matching ID.
            }
            String status = parts[2]; // Extracts status (e.g., `OK` or error).
            String payload = parts.length > 3 ? decode(parts[3]) : ""; // Decodes optional response payload.
            if ("OK".equals(status)) { // Server succeeded.
                return payload; // Returns the decoded result.
            }
            throw new IOException(payload.isEmpty() ? "Server returned an error." : payload); // Surfaces Server error message.
        }
    }

    // ----- high level operations -----------------------------------------

    public void login(String username, String password) throws IOException { // Sends admin login credentials to the Server.
        sendRequest("LOGIN", username, password); // Waits for OK/error ACK.
    }

    public Announcement postAnnouncement(String title, String message, String duration) // Creates a new announcement on the Server.
            throws IOException { // Propagates network/Server errors.
        String payload = sendRequest("POST", title, message, duration); // Sends POST request.
        return parseAnnouncement(payload); // Converts returned record into an Announcement.
    }

    public Announcement editAnnouncement(String id, String title, String message, String duration) // Updates an existing announcement.
            throws IOException { // Propagates network/Server errors.
        String payload = sendRequest("EDIT", id, title, message, duration); // Sends EDIT request.
        return parseAnnouncement(payload); // Converts updated record into an Announcement.
    }

    public void deleteAnnouncement(String id) throws IOException { // Deletes an announcement by ID.
        sendRequest("DELETE", id); // Sends DELETE request.
    }

    public List<Announcement> listAnnouncements() throws IOException { // Fetches all announcements (including expired) for history.
        String payload = sendRequest("LIST"); // Requests serialized list from Server.
        List<Announcement> result = new ArrayList<>(); // List to collect parsed records.
        if (payload.isEmpty()) { // Empty server history.
            return result; // Returns empty list.
        }
        for (String record : payload.split(";")) { // Splits records separated by `;`.
            if (!record.isEmpty()) { // Skips blank segments.
                result.add(parseAnnouncement(record)); // Parses and adds each announcement.
            }
        }
        return result; // Returns the full list.
    }

    public void ping() throws IOException { // Lightweight connection check.
        sendRequest("PING"); // Sends PING request.
    }

    /** Sends DISCONNECT (best effort) and closes the socket. */
    public void disconnect() { // Politely notifies the Server before closing.
        if (connected) { // Only try if currently connected.
            try { // Best-effort disconnect message.
                sendRequest("DISCONNECT"); // Tells Server this admin session is ending.
            } catch (IOException ignored) { // Ignore if already closed/unreachable.
                // The connection may already be gone.
            }
        }
        close(); // Closes the underlying socket.
    }

    /** Closes the socket without sending anything. */
    public void close() { // Immediately shuts down the TCP socket.
        connected = false; // Marks disconnected first.
        try { // Safe close block.
            if (socket != null && !socket.isClosed()) { // Only close if open.
                socket.close(); // Releases the network socket.
            }
        } catch (IOException ignored) { // Ignore errors while closing.
            // Already closed.
        }
    }

    public boolean isConnected() { // Returns whether the client thinks it's connected.
        return connected; // Current connection state.
    }

    // ----- protocol helpers ----------------------------------------------

    private static String encode(String value) { // Encodes a field as Base64 UTF-8.
        if (value == null) { // Treat null as empty text.
            value = ""; // Avoid NullPointerException.
        }
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)); // Returns encoded string.
    }

    private static String decode(String value) { // Decodes a Base64 UTF-8 field back to plain text.
        if (value == null || value.isEmpty()) { // Nothing to decode.
            return ""; // Returns empty string.
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8); // Returns decoded string.
    }

    private static String[] split(String line) { // Splits a protocol line on `|` while keeping empty trailing fields.
        return line.split("\\|", -1); // `-1` preserves empty slots.
    }

    private static Announcement parseAnnouncement(String record) throws IOException { // Parses one comma-separated Base64 record.
        String[] parts = record.split(",", -1); // Splits into the 6 announcement fields.
        if (parts.length < 6) { // Rejects incomplete records.
            throw new IOException("Invalid announcement data received from the server."); // Reports format error.
        }
        try { // Guards number parsing and Base64 decoding.
            return new Announcement( // Builds the Announcement object.
                    decode(parts[0]), // ID.
                    decode(parts[1]), // Title.
                    decode(parts[2]), // Message body.
                    Long.parseLong(parts[3]), // Created-at timestamp.
                    decode(parts[4]), // Duration label.
                    Long.parseLong(parts[5])); // Expiration timestamp.
        } catch (RuntimeException e) { // Catches bad numbers or malformed Base64.
            throw new IOException("Invalid announcement data received from the server.", e); // Wraps as IOException.
        }
    }
}