/*
- ClientHandler.java
- Handles one TCP connection. Each connection runs on its own background
- thread, reads protocol lines, validates them and answers with ACK lines.
- Announcement changes are broadcast to all subscribed Client connections.
 */
package com.announcement.server.network; // Puts this file inside the server network folder.

import com.announcement.server.config.ServerConfig; // Holds admin credentials and password hash constants.
import com.announcement.server.model.Announcement; // Server-side announcement data model.
import com.announcement.server.protocol.MessageProtocol; // Shared text protocol helpers (commands, encoding, hashing).

import java.io.BufferedReader; // Reads incoming text commands line by line.
import java.io.IOException; // Signals socket read/write or disconnect failures.
import java.io.InputStreamReader; // Converts socket bytes into characters.
import java.io.OutputStreamWriter; // Converts outgoing characters into UTF-8 bytes.
import java.io.PrintWriter; // Sends protocol responses back over TCP.
import java.net.Socket; // Connected socket for one Admin or Client app.
import java.nio.charset.StandardCharsets; // Forces UTF-8 encoding across the connection.
import java.util.List; // Ordered collection type.

public class ClientHandler implements Runnable { // Worker that handles one connected Admin or Client session.

    private final Socket socket; // TCP socket for this connection.
    private final AnnouncementServer server; // Parent server holding the store and broadcast list.

    private BufferedReader reader; // Reader for incoming commands from this socket.
    private PrintWriter writer; // Writer for sending ACK and BROADCAST lines.

    private volatile boolean adminAuthenticated = false; // True after a valid Admin LOGIN.
    private volatile boolean subscribedClient = false; // True once a read-only Client requests LIST.
    private volatile boolean closed = false; // Prevents duplicate error logs during shutdown.

    public ClientHandler(Socket socket, AnnouncementServer server) { // Saves the socket and server reference.
        this.socket = socket; // Connected client socket.
        this.server = server; // Parent server instance.
    }

    @Override
    public void run() { // Main loop for this connection: open streams, read commands, clean up on exit.
        String remote = String.valueOf(socket.getRemoteSocketAddress()); // Readable IP:port for logs.
        try { // Guards stream setup and the command-reading loop.
            reader = new BufferedReader( // Line-based UTF-8 input stream.
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)); // Wraps socket input.
            writer = new PrintWriter( // Auto-flushing UTF-8 output stream.
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true); // Wraps socket output.

            AnnouncementServer.log("Connection opened: " + remote); // Logs new session.
            String line; // Holds one incoming protocol line.
            while ((line = reader.readLine()) != null) { // Loops until the remote side disconnects.
                handleLine(line); // Parses and executes the command.
            }
        } catch (IOException e) { // Handles drops, resets, or socket errors.
            if (!closed) { // Only log unexpected errors.
                AnnouncementServer.log("Connection error (" + remote + "): " + e.getMessage()); // Logs failure details.
            }
        } finally { // Always cleans up when the loop ends.
            server.removeHandler(this); // Removes this session from broadcast recipients.
            close(); // Closes the socket.
            AnnouncementServer.log("Connection closed: " + remote); // Logs disconnect.
        }
    }

    private void handleLine(String line) { // Parses one command line and dispatches it to the right handler.
        if (line == null || line.isBlank()) { // Ignores blank lines.
            return; // Nothing to process.
        }
        String[] parts = MessageProtocol.split(line); // Splits pipe-delimited protocol fields.
        if (parts.length < 2) { // Needs at least a command type and request ID.
            sendError("-", "Malformed message."); // Reports bad framing.
            return; // Stop processing.
        }
        String type = parts[0].toUpperCase(); // Normalizes command name (LOGIN, POST, LIST, etc.).
        String requestId = parts[1]; // Correlation ID echoed back in the ACK.
        try { // Catches bad inputs or unexpected runtime issues per command.
            switch (type) { // Routes by command type.
                case MessageProtocol.LOGIN: // Admin authentication request.
                    handleLogin(requestId, parts); // Checks username and password hash.
                    break; // Done.
                case MessageProtocol.POST: // Create a new announcement.
                    handlePost(requestId, parts); // Validates, saves, ACKs, and broadcasts.
                    break; // Done.
                case MessageProtocol.EDIT: // Update an existing announcement.
                    handleEdit(requestId, parts); // Validates, updates, ACKs, and broadcasts.
                    break; // Done.
                case MessageProtocol.DELETE: // Remove an announcement.
                    handleDelete(requestId, parts); // Deletes, ACKs, and broadcasts.
                    break; // Done.
                case MessageProtocol.LIST: // Fetch announcements (full history for Admin, active for Client).
                    handleList(requestId); // Sends encoded list in ACK.
                    break; // Done.
                case MessageProtocol.PING: // Connection health check.
                    sendAck(requestId, MessageProtocol.OK, ""); // Replies OK.
                    break; // Done.
                case MessageProtocol.DISCONNECT: // Polite disconnect request.
                    sendAck(requestId, MessageProtocol.OK, ""); // Confirms before closing.
                    close(); // Closes the socket.
                    break; // Done.
                default: // Unrecognized command verb.
                    sendError(requestId, "Unknown command: " + type); // Rejects unknown command.
            }
        } catch (IllegalArgumentException e) { // Bad decoding or formatting in request fields.
            sendError(requestId, "Invalid request: " + e.getMessage()); // Sends client-side error ACK.
        } catch (RuntimeException e) { // Unexpected server-side failure.
            sendError(requestId, "Server error: " + e.getMessage()); // Sends error ACK without crashing thread.
        }
    }

    // ----- LOGIN ---------------------------------------------------------

    private void handleLogin(String requestId, String[] parts) { // Verifies Admin username and SHA-256 password hash.
        if (parts.length < 4) { // Requires requestId, encoded username, and encoded password.
            sendError(requestId, "Username and password are required."); // Rejects incomplete login.
            return; // Stop here.
        }
        String username = MessageProtocol.decodeField(parts[2]); // Decodes entered username.
        String password = MessageProtocol.decodeField(parts[3]); // Decodes entered password.

        boolean validUser = ServerConfig.ADMIN_USERNAME.equals(username); // Checks configured admin username.
        boolean validPassword = ServerConfig.ADMIN_PASSWORD_HASH.equals(MessageProtocol.sha256(password)); // Compares hashed password.

        if (validUser && validPassword) { // Credentials match...
            adminAuthenticated = true; // Grants Admin privileges on this socket.
            subscribedClient = false; // Ensures an Admin socket is never treated as a read-only Client.
            AnnouncementServer.log("Admin login success from " + socket.getRemoteSocketAddress()); // Logs login.
            sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(username)); // Confirms login.
        } else { // Credentials do not match...
            adminAuthenticated = false; // Keeps Admin access off.
            AnnouncementServer.log("Admin login failed from " + socket.getRemoteSocketAddress()); // Logs failed attempt.
            sendError(requestId, "Invalid username or password."); // Rejects login.
        }
    }

    private boolean requireAdmin(String requestId) { // Blocks write commands from unauthenticated sockets.
        if (!adminAuthenticated) { // Not logged in as Admin...
            sendError(requestId, "Not authorized. Please log in as admin."); // Sends permission error.
            return false; // Caller aborts the action.
        }
        return true; // Authorized.
    }

    // ----- POST / EDIT / DELETE ------------------------------------------

    private void handlePost(String requestId, String[] parts) { // Creates a new announcement and notifies Clients.
        if (!requireAdmin(requestId)) { // Must be logged in as Admin.
            return; // Unauthorized.
        }
        if (parts.length < 5) { // Needs title, message, and duration.
            sendError(requestId, "Title, message and duration are required."); // Rejects incomplete POST.
            return; // Stop here.
        }
        String title = MessageProtocol.decodeField(parts[2]).trim(); // Decodes and trims title.
        String message = MessageProtocol.decodeField(parts[3]).trim(); // Decodes and trims body text.
        String duration = MessageProtocol.decodeField(parts[4]).trim(); // Decodes and trims duration label.

        if (title.isEmpty()) { // Blocks blank titles.
            sendError(requestId, "Title must not be empty."); // Sends validation error.
            return; // Stop here.
        }
        if (message.isEmpty()) { // Blocks blank messages.
            sendError(requestId, "Message must not be empty."); // Sends validation error.
            return; // Stop here.
        }

        Announcement created = server.getStore().create(title, message, duration); // Saves new record to disk/memory.
        AnnouncementServer.log("Announcement created: \"" + title + "\" (id " + created.getId() + ")"); // Logs creation.

        String record = MessageProtocol.encodeAnnouncement(created); // Serializes the created record.
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(record)); // Confirms to Admin.
        broadcast(MessageProtocol.CREATED, record); // Pushes `CREATED` to subscribed Clients.
    }

    private void handleEdit(String requestId, String[] parts) { // Updates an existing announcement and notifies Clients.
        if (!requireAdmin(requestId)) { // Must be logged in as Admin.
            return; // Unauthorized.
        }
        if (parts.length < 6) { // Needs id, title, message, and duration.
            sendError(requestId, "Announcement id, title, message and duration are required."); // Rejects incomplete EDIT.
            return; // Stop here.
        }
        String id = MessageProtocol.decodeField(parts[2]); // Target announcement ID.
        String title = MessageProtocol.decodeField(parts[3]).trim(); // Updated title.
        String message = MessageProtocol.decodeField(parts[4]).trim(); // Updated message body.
        String duration = MessageProtocol.decodeField(parts[5]).trim(); // Updated duration label.

        if (title.isEmpty() || message.isEmpty()) { // Blocks empty title or body.
            sendError(requestId, "Title and message must not be empty."); // Sends validation error.
            return; // Stop here.
        }

        Announcement updated = server.getStore().update(id, title, message, duration); // Saves changes in the store.
        if (updated == null) { // No matching ID found...
            sendError(requestId, "Announcement not found."); // Sends not-found error.
            return; // Stop here.
        }
        AnnouncementServer.log("Announcement edited: \"" + title + "\" (id " + id + ")"); // Logs edit.

        String record = MessageProtocol.encodeAnnouncement(updated); // Serializes updated record.
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(record)); // Confirms to Admin.
        broadcast(MessageProtocol.UPDATED, record); // Pushes `UPDATED` to subscribed Clients.
    }

    private void handleDelete(String requestId, String[] parts) { // Deletes an announcement and notifies Clients.
        if (!requireAdmin(requestId)) { // Must be logged in as Admin.
            return; // Unauthorized.
        }
        if (parts.length < 3) { // Needs announcement ID.
            sendError(requestId, "Announcement id is required."); // Rejects incomplete DELETE.
            return; // Stop here.
        }
        String id = MessageProtocol.decodeField(parts[2]); // Target announcement ID.
        if (!server.getStore().delete(id)) { // Removes record if it exists; false if missing.
            sendError(requestId, "Announcement not found."); // Sends not-found error.
            return; // Stop here.
        }
        AnnouncementServer.log("Announcement deleted (id " + id + ")"); // Logs deletion.

        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(id)); // Confirms deletion to Admin.
        broadcast(MessageProtocol.DELETED, id); // Pushes `DELETED` with the ID to subscribed Clients.
    }

    // ----- LIST ----------------------------------------------------------

    private void handleList(String requestId) { // Sends announcements filtered by role (all for Admin, active for Client).
        List<Announcement> list; // Records to return.
        if (adminAuthenticated) { // Authenticated Admin...
            // Admins see the complete history, including expired records.
            list = server.getStore().listAll(); // Fetches every stored announcement.
            AnnouncementServer.log("Admin history requested (" + list.size() + " records)"); // Logs request.
        } else { // Read-only Client...
            // Clients are read-only and only see active announcements.
            subscribedClient = true; // Marks this connection to receive future `BROADCAST` updates.
            list = server.getStore().listActive(); // Fetches only non-expired announcements.
        }

        StringBuilder sb = new StringBuilder(); // Joins encoded records with semicolons.
        for (Announcement a : list) { // Loops through each announcement.
            if (sb.length() > 0) { // Separate records after the first.
                sb.append(';'); // Record delimiter.
            }
            sb.append(MessageProtocol.encodeAnnouncement(a)); // Appends encoded announcement.
        }
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(sb.toString())); // Returns payload in ACK.
    }

    // ----- helpers -------------------------------------------------------

    private void broadcast(String action, String payload) { // Builds and sends a `BROADCAST` line to subscribed Clients.
        String line = MessageProtocol.build( // Formats the wire message.
                MessageProtocol.BROADCAST, // Message type.
                "-", // No single request ID for server-initiated pushes.
                MessageProtocol.encodeField(action), // CREATED, UPDATED, or DELETED.
                MessageProtocol.encodeField(payload)); // Encoded record or deleted ID.
        int count = server.broadcast(line, this); // Sends to every subscribed Client except the sender.
        AnnouncementServer.log("Broadcast " + action + " to " + count + " client(s)"); // Logs delivery count.
    }

    private void sendAck(String requestId, String status, String encodedPayload) { // Sends a success/status `ACK` line.
        sendLine(MessageProtocol.build(MessageProtocol.ACK, requestId, status, encodedPayload)); // Formats and writes.
    }

    private void sendError(String requestId, String message) { // Sends an `ERROR` `ACK` line with an encoded message.
        sendLine(MessageProtocol.build( // Formats error reply.
                MessageProtocol.ACK, requestId, MessageProtocol.ERROR, // ACK with ERROR status.
                MessageProtocol.encodeField(message))); // Encoded error text.
    }

    /** Thread-safe write of one protocol line. */
    public void sendLine(String line) { // Writes one line to this socket without interleaving concurrent broadcasts.
        PrintWriter w = writer; // Local copy of the output writer.
        if (w != null) { // Safe if still open.
            synchronized (w) { // Synchronizes writes on this socket.
                w.println(line); // Sends the line with automatic flush.
            }
        }
    }

    public boolean isSubscribedClient() { // Tells `AnnouncementServer` whether this socket should receive broadcasts.
        return subscribedClient; // True for read-only Clients that have called LIST.
    }

    public void close() { // Marks the handler closed and shuts down its TCP socket.
        closed = true; // Suppresses expected disconnect error logs.
        try { // Attempts to close the socket.
            if (socket != null && !socket.isClosed()) { // Only close if still open.
                socket.close(); // Drops the TCP connection.
            }
        } catch (IOException ignored) { // Ignores close errors.
            // Socket already closed - nothing more to do. // Safe to skip.
        }
    }
}