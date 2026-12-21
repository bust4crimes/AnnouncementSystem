/*
 * AdminSocketClient.java
 * TCP client used by the Admin application. Sends protocol requests and waits
 * for the matching ACK response (matched by request id).
 *
 * Blocking network calls must never run on the Swing Event Dispatch Thread;
 * callers use SwingWorker for that reason.
 */
package com.announcement.admin.network; // Sets the Admin network package so the compiler resolves same-package visibility for later classes.

import com.announcement.admin.config.AdminConfig; // Imports saved host/port config so connect() can read the target address.
import com.announcement.admin.model.Announcement; // Imports the announcement model so list/post/edit methods can return typed records.

import java.io.BufferedReader; // Buffers inbound lines so readLoop() can pull complete protocol frames efficiently.
import java.io.IOException; // Declares transport/protocol failures so callers can handle disconnects and timeouts.
import java.io.InputStreamReader; // Decodes socket bytes into characters so BufferedReader can read text lines.
import java.io.OutputStreamWriter; // Encodes outgoing characters into bytes so PrintWriter can write to the socket.
import java.io.PrintWriter; // Writes line-based requests so sendRequest() can frame commands over TCP.
import java.net.InetSocketAddress; // Combines host and port so newSocket.connect() has a dial target.
import java.net.Socket; // Represents the TCP socket so connect(), readLoop(), and close() share one connection.
import java.nio.charset.StandardCharsets; // Locks in UTF-8 so stream readers, writers, and Base64 helpers agree on bytes.
import java.util.ArrayList; // Provides a growable list so listAnnouncements() can collect parsed records.
import java.util.Base64; // Encodes/decodes fields so delimiters and newlines don't corrupt wire lines.
import java.util.List; // Exposes an ordered collection type for callers of listAnnouncements().
import java.util.concurrent.BlockingQueue; // Coordinates threads so sendRequest() can block until readLoop() delivers an ACK.
import java.util.concurrent.LinkedBlockingQueue; // Implements the FIFO queue so ACKs arrive in order for request matching.
import java.util.concurrent.TimeUnit; // Supplies poll timeout units so sendRequest() can enforce RESPONSE_TIMEOUT_MS.
import java.util.concurrent.atomic.AtomicInteger; // Generates unique IDs atomically so concurrent calls never collide on requestId.

public class AdminSocketClient { // Coordinates TCP setup, request framing, ACK matching, and cleanup for the Admin app.

    private static final int CONNECT_TIMEOUT_MS = 5000; // Sets the dial budget used by newSocket.connect() in connect().
    private static final int RESPONSE_TIMEOUT_MS = 10000; // Sets the reply budget used to compute deadline in sendRequest().

    private final BlockingQueue<String> incoming = new LinkedBlockingQueue<>(); // Holds ACK lines added by readLoop() until sendRequest() polls them.
    private final AtomicInteger requestCounter = new AtomicInteger(0); // Starts at 0 so incrementAndGet() issues 1, 2, 3... for ACK matching.

    private Socket socket; // Stores the connected socket from connect() so close() can shut it down later.
    private BufferedReader reader; // Stores the inbound line reader from connect() so readLoop() can loop on readLine().
    private PrintWriter writer; // Stores the outbound writer from connect() so sendRequest() can snapshot and flush lines.
    private Thread readerThread; // Holds the listener thread started in connect() for lifecycle tracking.
    private volatile boolean connected = false; // Tracks live state across threads so guards and finally blocks see updates immediately.

    /** Opens the TCP connection and starts the response reader thread. */
    public synchronized void connect() throws IOException { // Serializes setup so two callers cannot race into duplicate sockets.
        if (connected) { // Reads the prior session flag so an already-live connection is left untouched.
            return; // Exits early and skips allocating a second Socket.
        }
        Socket newSocket = new Socket(); // Creates an unconnected socket so the next line can apply a timeout.
        newSocket.connect( // Dials the server with a timeout so a failed handshake throws before state mutates.
                new InetSocketAddress(AdminConfig.getHost(), AdminConfig.getPort()), // Supplies target host/port from settings for the dial.
                CONNECT_TIMEOUT_MS); // Caps the handshake wait so connect() fails fast if unreachable.
        socket = newSocket; // Publishes the verified socket so close() can release it later.
        reader = new BufferedReader( // Buffers decoded lines from the socket so readLoop() reads full frames.
                new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8)); // Wraps inbound socket bytes in UTF-8 for BufferedReader.
        writer = new PrintWriter( // Wraps outbound UTF-8 with auto-flush so sendRequest() pushes lines immediately.
                new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true); // Converts socket output to UTF-8 for PrintWriter.
        connected = true; // Marks the session live before thread start so readLoop()'s finally won't race.

        readerThread = new Thread(this::readLoop, "admin-socket-reader"); // Binds the new thread to readLoop() using the initialized reader.
        readerThread.setDaemon(true); // Marks the thread daemon before start() so JVM shutdown isn't blocked on readLine().
        readerThread.start(); // Launches the listener so queued ACKs start flowing into incoming.
    }

    private void readLoop() { // Drains server lines in the background until EOF or socket failure.
        try { // Wraps blocking I/O so disconnects route to cleanup instead of crashing the thread.
            String line; // Holds each frame so the while condition and ACK check can inspect it.
            while ((line = reader.readLine()) != null) { // Reads from connect()'s reader and feeds non-null lines into the filter.
                // Only acknowledgements matter to the Admin application.
                if (line.startsWith("ACK|")) { // Drops non-ACK traffic so only replies reach the matcher queue.
                    incoming.add(line); // Enqueues the ACK so a waiting sendRequest() poll wakes and matches it.
                }
            }
        } catch (IOException e) { // Catches resets/closures so execution falls through to finally.
            // Connection closed or broken; handled below.
        } finally { // Runs on every exit path so waiting callers observe the teardown.
            connected = false; // Clears the flag so sendRequest() detects a lost connection and fails fast.
        }
    }

    /**
     * Sends one request and waits for its acknowledgement.
     *
     * @return the decoded payload of a successful response
     * @throws IOException when the connection fails, the server reports an
     *                     error, or the response times out
     */
    public String sendRequest(String type, String... plainFields) throws IOException { // Encodes, transmits, and correlates one request/ACK pair.
        if (!connected) { // Checks live state first so disconnected calls fail before allocating an ID.
            throw new IOException("Not connected to the server."); // Aborts early with a clear connection error.
        }
        int requestId = requestCounter.incrementAndGet(); // Mints a unique ID for the wire header and later ACK comparison.
        StringBuilder sb = new StringBuilder(type).append('|').append(requestId); // Builds TYPE|id so the loop can append fields.
        for (String field : plainFields) { // Iterates arguments so each gets encoded into the same line.
            sb.append('|').append(encode(field)); // Appends Base64 fields so sb is ready for w.println().
        }

        PrintWriter w = writer; // Snapshots the writer reference so a concurrent close() cannot NPE after the guard.
        if (w == null) { // Catches mid-teardown races before synchronizing on the stream.
            throw new IOException("Not connected to the server."); // Rejects the write cleanly when no writer exists.
        }
        synchronized (w) { // Serializes writes so concurrent threads cannot interleave one protocol line.
            w.println(sb.toString()); // Sends and flushes the framed request so the server can reply.
        }

        long deadline = System.currentTimeMillis() + RESPONSE_TIMEOUT_MS; // Sets a fixed cutoff so every loop pass measures remaining time.
        while (true) { // Loops until a matching ACK arrives, the deadline expires, or the socket dies.
            long remaining = deadline - System.currentTimeMillis(); // Computes leftover budget from deadline for the next guards/poll.
            if (remaining <= 0) { // Uses remaining to detect expiry before blocking on the queue.
                throw new IOException("Timed out waiting for the server response."); // Fails the call on timeout.
            }
            if (!connected && incoming.isEmpty()) { // Checks teardown after draining queued replies so valid ACKs aren't dropped.
                throw new IOException("Connection to the server was lost."); // Reports the dead socket to the caller.
            }
            String response; // Holds the polled ACK line for the null check and split() below.
            try { // Guards the blocking wait so thread cancellation can be reported cleanly.
                response = incoming.poll(remaining, TimeUnit.MILLISECONDS); // Waits up to remaining ms for an ACK from readLoop().
            } catch (InterruptedException e) { // Handles cancellation during poll() so interrupt state isn't lost.
                Thread.currentThread().interrupt(); // Restores the interrupt flag for upstream callers.
                throw new IOException("Request interrupted."); // Converts cancellation into an IOException.
            }
            if (response == null) { // Handles a timed-out/spurious poll so the next iteration re-checks deadline.
                continue; // Loops back to recalculate remaining time.
            }
            String[] parts = split(response); // Tokenizes ACK|id|STATUS|payload so length and ID checks can index it.
            if (parts.length < 3) { // Rejects malformed lines from split() before reading ID/status.
                continue; // Ignores the bad frame and keeps waiting.
            }
            if (!parts[1].equals(String.valueOf(requestId))) { // Compares parts[1] to requestId so stale ACKs don't satisfy this call.
                // Response for an older request - ignore it.
                continue; // Keeps polling for the matching reply.
            }
            String status = parts[2]; // Extracts the outcome token from parts for the OK check.
            String payload = parts.length > 3 ? decode(parts[3]) : ""; // Decodes optional data from parts so OK/error paths use plain text.
            if ("OK".equals(status)) { // Uses status to decide whether payload is a valid result.
                return payload; // Returns the decoded server result to the caller.
            }
            throw new IOException(payload.isEmpty() ? "Server returned an error." : payload); // Surfaces decoded/fallback error text.
        }
    }

    // ----- high level operations -----------------------------------------

    public void login(String username, String password) throws IOException { // Wraps LOGIN framing and ACK validation via sendRequest().
        sendRequest("LOGIN", username, password); // Sends credentials and throws if rejected or timed out.
    }

    public Announcement postAnnouncement(String title, String message, String duration) // Publishes a post and returns the saved model.
            throws IOException { // Propagates sendRequest() and parseAnnouncement() failures.
        String payload = sendRequest("POST", title, message, duration); // Fetches the serialized record from the server.
        return parseAnnouncement(payload); // Converts payload into an Announcement for the UI.
    }

    public Announcement editAnnouncement(String id, String title, String message, String duration) // Updates a post and returns it.
            throws IOException { // Propagates transport or parsing failures.
        String payload = sendRequest("EDIT", id, title, message, duration); // Fetches the updated record from the server.
        return parseAnnouncement(payload); // Converts payload into an Announcement for the UI.
    }

    public void deleteAnnouncement(String id) throws IOException { // Sends DELETE for id and waits for server confirmation.
        sendRequest("DELETE", id); // Throws if deletion fails or times out.
    }

    public List<Announcement> listAnnouncements() throws IOException { // Fetches and parses all stored announcements.
        String payload = sendRequest("LIST"); // Retrieves semicolon-delimited records from the server.
        List<Announcement> result = new ArrayList<>(); // Allocates the output list before checking payload.
        if (payload.isEmpty()) { // Skips splitting an empty response so no blank entry is created.
            return result; // Returns the empty list cleanly.
        }
        for (String record : payload.split(";")) { // Splits payload into records so each can be parsed.
            if (!record.isEmpty()) { // Skips trailing empty segments from split(";").
                result.add(parseAnnouncement(record)); // Parses record and appends it to result.
            }
        }
        return result; // Returns the populated announcement list.
    }

    public void ping() throws IOException { // Sends a lightweight PING to verify reachability.
        sendRequest("PING"); // Throws if the server is unresponsive.
    }

    /** Sends DISCONNECT (best effort) and closes the socket. */
    public void disconnect() { // Attempts a polite sign-off before tearing down the socket.
        if (connected) { // Skips DISCONNECT if already closed so no useless write happens.
            try { // Swallows errors so a dead server cannot block local cleanup.
                sendRequest("DISCONNECT"); // Notifies the server before close() runs.
            } catch (IOException ignored) { // Absorbs stale-socket errors so close() still executes.
                // The connection may already be gone.
            }
        }
        close(); // Always releases the local socket after the disconnect attempt.
    }

    /** Closes the socket without sending anything. */
    public void close() { // Immediately tears down the TCP socket and marks disconnected.
        connected = false; // Flips state before socket.close() so new calls fail fast.
        try { // Guards socket teardown against cleanup I/O errors.
            if (socket != null && !socket.isClosed()) { // Avoids redundant closes on null/closed sockets.
                socket.close(); // Releases the OS socket and unblocks readLoop().
            }
        } catch (IOException ignored) { // Ignores shutdown errors since the socket is going away.
            // Already closed.
        }
    }

    public boolean isConnected() { // Exposes the live connection flag to callers.
        return connected; // Returns the current volatile state.
    }

    // ----- protocol helpers ----------------------------------------------

    private static String encode(String value) { // Encodes a field as UTF-8 Base64 for safe line framing.
        if (value == null) { // Normalizes null so getBytes() cannot throw NPE.
            value = ""; // Supplies an empty string for encoding.
        }
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)); // Produces delimiter-safe text for sendRequest().
    }

    private static String decode(String value) { // Decodes a Base64 UTF-8 field back into plain text.
        if (value == null || value.isEmpty()) { // Skips decoding blank values so Base64 never throws.
            return ""; // Returns empty text for callers.
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8); // Restores UTF-8 text for sendRequest()/parseAnnouncement().
    }

    private static String[] split(String line) { // Splits a protocol line on '|' while keeping empty slots.
        return line.split("\\|", -1); // Preserves trailing fields so index checks in sendRequest() stay accurate.
    }

    private static Announcement parseAnnouncement(String record) throws IOException { // Parses one comma-delimited record into a model.
        String[] parts = record.split(",", -1); // Splits into 6 fields so the length guard and decoding can index them.
        if (parts.length < 6) { // Rejects truncated records before indexing parts[0..5].
            throw new IOException("Invalid announcement data received from the server."); // Reports structural corruption.
        }
        try { // Catches bad Base64 or non-numeric timestamps during construction.
            return new Announcement( // Builds the Announcement using decoded fields and parsed longs.
                    decode(parts[0]), // Decodes the announcement ID for the constructor.
                    decode(parts[1]), // Decodes the title for the constructor.
                    decode(parts[2]), // Decodes the body text for the constructor.
                    Long.parseLong(parts[3]), // Parses creation epoch millis for the constructor.
                    decode(parts[4]), // Decodes the duration label for the constructor.
                    Long.parseLong(parts[5])); // Parses expiration epoch millis for the constructor.
        } catch (RuntimeException e) { // Normalizes IllegalArgumentException/NumberFormatException from parsing.
            throw new IOException("Invalid announcement data received from the server.", e); // Wraps parse errors as IOException.
        }
    }
}