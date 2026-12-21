/*
 * ClientHandler.java
 * Handles one TCP connection. Each connection runs on its own background
 * thread, reads protocol lines, validates them and answers with ACK lines.
 * Announcement changes are broadcast to all subscribed Client connections.
 */
package com.announcement.server.network; // Sets the server network package so AnnouncementServer and ServerConfig share package visibility.

import com.announcement.server.config.ServerConfig; // Imports admin username and password-hash constants so handleLogin() can verify credentials.
import com.announcement.server.model.Announcement; // Imports the announcement model so handlers can read and serialize records.
import com.announcement.server.protocol.MessageProtocol; // Imports protocol helpers so handleLine(), handlers, and helpers frame and decode lines consistently.

import java.io.BufferedReader; // Buffers inbound command lines so run() can read full protocol frames.
import java.io.IOException; // Declares socket read/write/close failures so run() and close() can handle disconnects.
import java.io.InputStreamReader; // Decodes inbound socket bytes into characters for BufferedReader.
import java.io.OutputStreamWriter; // Encodes outbound characters into UTF-8 bytes for PrintWriter.
import java.io.PrintWriter; // Sends ACK and BROADCAST lines so sendLine() can flush responses over TCP.
import java.net.Socket; // Represents the accepted session socket so run() and close() share one connection.
import java.nio.charset.StandardCharsets; // Locks in UTF-8 so stream readers, writers, and protocol helpers agree on bytes.
import java.util.List; // Exposes the list type returned by AnnouncementStore for handleList().

public class ClientHandler implements Runnable { // Processes commands, enforces auth, and sends ACKs/broadcasts for one connected socket.

    private final Socket socket; // Holds the connected client socket so run() and close() can read from and close it.
    private final AnnouncementServer server; // References the parent server so handlers can access the store, removeHandler(), and broadcast().

    private BufferedReader reader; // Stores the inbound line reader opened in run() for the command loop.
    private PrintWriter writer; // Stores the outbound writer opened in run() so sendLine() can write replies safely.

    private volatile boolean adminAuthenticated = false; // Tracks admin login state across threads so requireAdmin() and handleList() enforce roles.
    private volatile boolean subscribedClient = false; // Marks read-only clients after LIST so AnnouncementServer.broadcast() includes them.
    private volatile boolean closed = false; // Suppresses expected disconnect logs so close() and run()'s catch block don't double-report.

    public ClientHandler(Socket socket, AnnouncementServer server) { // Injects session dependencies before the thread starts.
        this.socket = socket; // Saves the socket so run() can open streams and close() can release it.
        this.server = server; // Saves the server reference so handlers can query storage and broadcast updates.
    }

    @Override
    public void run() { // Opens UTF-8 streams, loops on incoming commands, and cleans up on exit.
        String remote = String.valueOf(socket.getRemoteSocketAddress()); // Formats remote IP:port once so open, error, and close logs match.
        try { // Wraps stream setup and the read loop so disconnects route to finally cleanup.
            reader = new BufferedReader( // Buffers decoded lines from the socket so the while loop reads complete commands.
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)); // Converts inbound socket bytes to UTF-8.
            writer = new PrintWriter( // Wraps outbound UTF-8 with auto-flush so sendLine() pushes ACKs immediately.
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true); // Converts outgoing text to UTF-8.

            AnnouncementServer.log("Connection opened: " + remote); // Records the active session using the remote address computed above.
            String line; // Holds each raw protocol frame for handleLine().
            while ((line = reader.readLine()) != null) { // Reads until EOF so every incoming command is dispatched in order.
                handleLine(line); // Parses, authorizes, and executes the command line.
            }
        } catch (IOException e) { // Catches resets or drops so unexpected failures can be logged before teardown.
            if (!closed) { // Skips logging errors triggered intentionally by close().
                AnnouncementServer.log("Connection error (" + remote + "): " + e.getMessage()); // Reports the failure with session context.
            }
        } finally { // Runs on every exit path so dead handlers never stay in broadcasts or leak sockets.
            server.removeHandler(this); // Unregisters this session first so broadcasts skip the closing socket.
            close(); // Marks closed and releases the underlying TCP socket.
            AnnouncementServer.log("Connection closed: " + remote); // Confirms teardown completion in the server log.
        }
    }

    private void handleLine(String line) { // Validates framing, routes the command verb, and converts exceptions into error ACKs.
        if (line == null || line.isBlank()) { // Filters out empty keepalive/blank lines before splitting.
            return; // Exits early without sending an error ACK.
        }
        String[] parts = MessageProtocol.split(line); // Splits pipe-delimited fields so length and command checks can index them.
        if (parts.length < 2) { // Rejects frames missing a command type or request ID.
            sendError("-", "Malformed message."); // Sends a placeholder-ID error ACK so the caller sees invalid framing.
            return; // Stops dispatch on the malformed line.
        }
        String type = parts[0].toUpperCase(); // Normalizes the verb so the switch matches regardless of casing.
        String requestId = parts[1]; // Captures the correlation ID so handlers and error paths echo it back in ACK.
        try { // Isolates per-command validation and storage errors so one bad call doesn't kill the socket.
            switch (type) { // Routes the normalized command to its dedicated handler.
                case MessageProtocol.LOGIN: // Handles admin authentication requests.
                    handleLogin(requestId, parts); // Verifies credentials and sets adminAuthenticated.
                    break; // Exits switch after sending ACK.
                case MessageProtocol.POST: // Handles creating a new announcement.
                    handlePost(requestId, parts); // Authorizes, persists, ACKs, and broadcasts CREATED.
                    break; // Exits switch after completion.
                case MessageProtocol.EDIT: // Handles editing an existing announcement.
                    handleEdit(requestId, parts); // Authorizes, updates, ACKs, and broadcasts UPDATED.
                    break; // Exits switch after completion.
                case MessageProtocol.DELETE: // Handles removing an announcement.
                    handleDelete(requestId, parts); // Authorizes, deletes, ACKs, and broadcasts DELETED.
                    break; // Exits switch after completion.
                case MessageProtocol.LIST: // Handles fetching announcements and subscribing read-only clients.
                    handleList(requestId); // Returns role-filtered records in an ACK.
                    break; // Exits switch after sending ACK.
                case MessageProtocol.PING: // Handles liveness checks from connected peers.
                    sendAck(requestId, MessageProtocol.OK, ""); // Replies OK so the caller confirms reachability.
                    break; // Exits switch after ACK.
                case MessageProtocol.DISCONNECT: // Handles graceful session shutdown requests.
                    sendAck(requestId, MessageProtocol.OK, ""); // Acknowledges before close() so the client sees confirmation.
                    close(); // Closes the socket immediately after the ACK.
                    break; // Exits switch after teardown.
                default: // Catches unrecognized command verbs.
                    sendError(requestId, "Unknown command: " + type); // Reports the unsupported command using requestId.
            }
        } catch (IllegalArgumentException e) { // Catches Base64 decode or format errors thrown inside handlers.
            sendError(requestId, "Invalid request: " + e.getMessage()); // Reports client-side input failure as an error ACK.
        } catch (RuntimeException e) { // Catches unexpected storage or runtime failures during dispatch.
            sendError(requestId, "Server error: " + e.getMessage()); // Reports server failure while keeping the thread alive.
        }
    }

    // ----- LOGIN ---------------------------------------------------------

    private void handleLogin(String requestId, String[] parts) { // Authenticates admin credentials using SHA-256 comparison.
        if (parts.length < 4) { // Ensures username and password fields exist before decoding indices 2 and 3.
            sendError(requestId, "Username and password are required."); // Rejects incomplete LOGIN frames.
            return; // Aborts before touching auth flags.
        }
        String username = MessageProtocol.decodeField(parts[2]); // Decodes the submitted username for comparison.
        String password = MessageProtocol.decodeField(parts[3]); // Decodes the submitted password for hashing.

        boolean validUser = ServerConfig.ADMIN_USERNAME.equals(username); // Checks username match so both flags feed the auth decision.
        boolean validPassword = ServerConfig.ADMIN_PASSWORD_HASH.equals(MessageProtocol.sha256(password)); // Compares hashed input against stored hash.

        if (validUser && validPassword) { // Grants privileges only when both checks pass.
            adminAuthenticated = true; // Enables write commands on this socket for future requests.
            subscribedClient = false; // Clears client subscription so admins don't receive client broadcasts.
            AnnouncementServer.log("Admin login success from " + socket.getRemoteSocketAddress()); // Audits successful login.
            sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(username)); // Confirms login with encoded username.
        } else { // Rejects mismatched username or password without leaking which failed.
            adminAuthenticated = false; // Ensures failed attempts cannot reuse prior auth state.
            AnnouncementServer.log("Admin login failed from " + socket.getRemoteSocketAddress()); // Audits failed login attempt.
            sendError(requestId, "Invalid username or password."); // Returns generic auth failure ACK.
        }
    }

    private boolean requireAdmin(String requestId) { // Guards mutating commands so unauthenticated sockets cannot write.
        if (!adminAuthenticated) { // Checks the login flag set by handleLogin().
            sendError(requestId, "Not authorized. Please log in as admin."); // Sends permission error ACK before returning.
            return false; // Tells the caller to abort the write operation.
        }
        return true; // Signals that the caller may proceed with the mutation.
    }

    // ----- POST / EDIT / DELETE ------------------------------------------

    private void handlePost(String requestId, String[] parts) { // Validates, persists, ACKs, and broadcasts a new announcement.
        if (!requireAdmin(requestId)) { // Enforces admin login first; returns early if rejected.
            return; // Stops before reading POST fields.
        }
        if (parts.length < 5) { // Checks that title, message, and duration slots are present.
            sendError(requestId, "Title, message and duration are required."); // Rejects truncated POST frames.
            return; // Aborts before decoding fields.
        }
        String title = MessageProtocol.decodeField(parts[2]).trim(); // Decodes and trims title for the empty check and store.
        String message = MessageProtocol.decodeField(parts[3]).trim(); // Decodes and trims body for the empty check and store.
        String duration = MessageProtocol.decodeField(parts[4]).trim(); // Decodes and trims duration for store.create().

        if (title.isEmpty()) { // Blocks blank titles after trimming.
            sendError(requestId, "Title must not be empty."); // Reports validation error ACK.
            return; // Prevents creating an untitled announcement.
        }
        if (message.isEmpty()) { // Blocks blank bodies after trimming.
            sendError(requestId, "Message must not be empty."); // Reports validation error ACK.
            return; // Prevents creating an empty announcement.
        }

        Announcement created = server.getStore().create(title, message, duration); // Persists the new record and assigns its ID.
        AnnouncementServer.log("Announcement created: \"" + title + "\" (id " + created.getId() + ")"); // Logs creation with generated ID.

        String record = MessageProtocol.encodeAnnouncement(created); // Serializes created once for both ACK and broadcast.
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(record)); // Returns the saved record to the Admin.
        broadcast(MessageProtocol.CREATED, record); // Pushes the new record to subscribed Clients.
    }

    private void handleEdit(String requestId, String[] parts) { // Validates, updates, ACKs, and broadcasts an edited announcement.
        if (!requireAdmin(requestId)) { // Enforces admin login before mutating storage.
            return; // Stops before reading EDIT fields.
        }
        if (parts.length < 6) { // Ensures id, title, message, and duration exist before indexing.
            sendError(requestId, "Announcement id, title, message and duration are required."); // Rejects incomplete EDIT frames.
            return; // Aborts before decoding fields.
        }
        String id = MessageProtocol.decodeField(parts[2]); // Decodes target ID for store.update().
        String title = MessageProtocol.decodeField(parts[3]).trim(); // Decodes and trims updated title.
        String message = MessageProtocol.decodeField(parts[4]).trim(); // Decodes and trims updated body.
        String duration = MessageProtocol.decodeField(parts[5]).trim(); // Decodes and trims updated duration.

        if (title.isEmpty() || message.isEmpty()) { // Rejects blank title or body after trimming.
            sendError(requestId, "Title and message must not be empty."); // Sends validation error ACK.
            return; // Prevents overwriting with empty content.
        }

        Announcement updated = server.getStore().update(id, title, message, duration); // Applies the edit and returns null if missing.
        if (updated == null) { // Checks whether store.update() found a matching record.
            sendError(requestId, "Announcement not found."); // Reports missing ID without broadcasting.
            return; // Aborts ACK and broadcast.
        }
        AnnouncementServer.log("Announcement edited: \"" + title + "\" (id " + id + ")"); // Logs the confirmed edit.

        String record = MessageProtocol.encodeAnnouncement(updated); // Serializes updated once for ACK and broadcast.
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(record)); // Sends the updated record to the Admin.
        broadcast(MessageProtocol.UPDATED, record); // Pushes the edit to subscribed Clients.
    }

    private void handleDelete(String requestId, String[] parts) { // Authorizes, deletes, ACKs, and broadcasts a removed ID.
        if (!requireAdmin(requestId)) { // Blocks unauthenticated deletions before reading ID.
            return; // Aborts DELETE.
        }
        if (parts.length < 3) { // Ensures the target ID field is present.
            sendError(requestId, "Announcement id is required."); // Rejects incomplete DELETE frames.
            return; // Aborts before decoding ID.
        }
        String id = MessageProtocol.decodeField(parts[2]); // Decodes target ID for store.delete().
        if (!server.getStore().delete(id)) { // Attempts removal and checks whether any record existed.
            sendError(requestId, "Announcement not found."); // Reports missing ID without broadcasting.
            return; // Aborts ACK and broadcast.
        }
        AnnouncementServer.log("Announcement deleted (id " + id + ")"); // Logs confirmed deletion.

        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(id)); // Confirms deletion back to the Admin.
        broadcast(MessageProtocol.DELETED, id); // Pushes the deleted ID to subscribed Clients.
    }

    // ----- LIST ----------------------------------------------------------

    private void handleList(String requestId) { // Queries role-appropriate records, joins them, and returns them in an ACK.
        List<Announcement> list; // Holds the selected records before serialization.
        if (adminAuthenticated) { // Chooses full history for authenticated admins.
            // Admins see the complete history, including expired records.
            list = server.getStore().listAll(); // Loads every stored announcement including expired ones.
            AnnouncementServer.log("Admin history requested (" + list.size() + " records)"); // Logs admin list count.
        } else { // Treats non-admin sockets as read-only clients and subscribes them.
            // Clients are read-only and only see active announcements.
            subscribedClient = true; // Enables future BROADCAST delivery on this socket.
            list = server.getStore().listActive(); // Loads only currently active, non-expired announcements.
        }

        StringBuilder sb = new StringBuilder(); // Accumulates semicolon-joined records for the LIST payload.
        for (Announcement a : list) { // Iterates selected announcements in order.
            if (sb.length() > 0) { // Inserts a separator only after the first record.
                sb.append(';'); // Delimits serialized records for client splitting.
            }
            sb.append(MessageProtocol.encodeAnnouncement(a)); // Appends the encoded record to sb.
        }
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(sb.toString())); // Sends the encoded list back in ACK.
    }

    // ----- helpers -------------------------------------------------------

    private void broadcast(String action, String payload) { // Frames a BROADCAST line and delegates fan-out to AnnouncementServer.
        String line = MessageProtocol.build( // Builds the wire frame using action and payload encoded below.
                MessageProtocol.BROADCAST, // Sets message type to BROADCAST.
                "-", // Uses "-" since server pushes don't correspond to one client requestId.
                MessageProtocol.encodeField(action), // Encodes CREATED, UPDATED, or DELETED for the frame.
                MessageProtocol.encodeField(payload)); // Encodes the record or ID so delimiters stay safe.
        int count = server.broadcast(line, this); // Sends to subscribed clients except this sender and returns count.
        AnnouncementServer.log("Broadcast " + action + " to " + count + " client(s)"); // Logs delivery count from server.broadcast().
    }

    private void sendAck(String requestId, String status, String encodedPayload) { // Formats and sends an ACK frame with pre-encoded payload.
        sendLine(MessageProtocol.build(MessageProtocol.ACK, requestId, status, encodedPayload)); // Builds and writes the ACK line.
    }

    private void sendError(String requestId, String message) { // Formats and sends an ERROR ACK with an encoded error message.
        sendLine(MessageProtocol.build( // Builds the ACK error frame for sendLine().
                MessageProtocol.ACK, requestId, MessageProtocol.ERROR, // Sets type, echoed ID, and ERROR status.
                MessageProtocol.encodeField(message))); // Encodes the error text so pipes/newlines don't break framing.
    }

    /** Thread-safe write of one protocol line. */
    public void sendLine(String line) { // Serializes writes on this socket so concurrent ACKs and broadcasts don't interleave.
        PrintWriter w = writer; // Snapshots writer so a concurrent close() cannot NPE after the null check.
        if (w != null) { // Skips writing if streams were never opened or already cleared.
            synchronized (w) { // Locks the writer so parallel threads emit whole lines one at a time.
                w.println(line); // Writes and auto-flushes the protocol line over TCP.
            }
        }
    }

    public boolean isSubscribedClient() { // Exposes subscription status so AnnouncementServer.broadcast() filters recipients.
        return subscribedClient; // Returns true only for clients that have called LIST without admin login.
    }

    public void close() { // Marks the session closed and shuts down the TCP socket idempotently.
        closed = true; // Sets the flag first so run()'s catch block suppresses expected shutdown errors.
        try { // Guards socket closure against I/O exceptions.
            if (socket != null && !socket.isClosed()) { // Avoids redundant close calls on null or closed sockets.
                socket.close(); // Drops the connection and unblocks any pending reader.readLine().
            }
        } catch (IOException ignored) { // Absorbs close errors since the socket is being torn down.
            // Socket already closed - nothing more to do. // Safe to exit close().
        }
    }
}