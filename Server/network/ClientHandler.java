/*
 * ClientHandler.java
 * Handles one TCP connection. Each connection runs on its own background
 * thread, reads protocol lines, validates them and answers with ACK lines.
 * Announcement changes are broadcast to all subscribed Client connections.
 */
package com.announcement.server.network;

import com.announcement.server.config.ServerConfig;
import com.announcement.server.model.Announcement;
import com.announcement.server.protocol.MessageProtocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final AnnouncementServer server;

    private BufferedReader reader;
    private PrintWriter writer;

    private volatile boolean adminAuthenticated = false;
    private volatile boolean subscribedClient = false;
    private volatile boolean closed = false;

    public ClientHandler(Socket socket, AnnouncementServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        String remote = String.valueOf(socket.getRemoteSocketAddress());
        try {
            reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            AnnouncementServer.log("Connection opened: " + remote);
            String line;
            while ((line = reader.readLine()) != null) {
                handleLine(line);
            }
        } catch (IOException e) {
            if (!closed) {
                AnnouncementServer.log("Connection error (" + remote + "): " + e.getMessage());
            }
        } finally {
            server.removeHandler(this);
            close();
            AnnouncementServer.log("Connection closed: " + remote);
        }
    }

    private void handleLine(String line) {
        if (line == null || line.isBlank()) {
            return;
        }
        String[] parts = MessageProtocol.split(line);
        if (parts.length < 2) {
            sendError("-", "Malformed message.");
            return;
        }
        String type = parts[0].toUpperCase();
        String requestId = parts[1];
        try {
            switch (type) {
                case MessageProtocol.LOGIN:
                    handleLogin(requestId, parts);
                    break;
                case MessageProtocol.POST:
                    handlePost(requestId, parts);
                    break;
                case MessageProtocol.EDIT:
                    handleEdit(requestId, parts);
                    break;
                case MessageProtocol.DELETE:
                    handleDelete(requestId, parts);
                    break;
                case MessageProtocol.LIST:
                    handleList(requestId);
                    break;
                case MessageProtocol.PING:
                    sendAck(requestId, MessageProtocol.OK, "");
                    break;
                case MessageProtocol.DISCONNECT:
                    sendAck(requestId, MessageProtocol.OK, "");
                    close();
                    break;
                default:
                    sendError(requestId, "Unknown command: " + type);
            }
        } catch (IllegalArgumentException e) {
            sendError(requestId, "Invalid request: " + e.getMessage());
        } catch (RuntimeException e) {
            sendError(requestId, "Server error: " + e.getMessage());
        }
    }

    // ----- LOGIN ---------------------------------------------------------

    private void handleLogin(String requestId, String[] parts) {
        if (parts.length < 4) {
            sendError(requestId, "Username and password are required.");
            return;
        }
        String username = MessageProtocol.decodeField(parts[2]);
        String password = MessageProtocol.decodeField(parts[3]);

        boolean validUser = ServerConfig.ADMIN_USERNAME.equals(username);
        boolean validPassword = ServerConfig.ADMIN_PASSWORD_HASH.equals(MessageProtocol.sha256(password));

        if (validUser && validPassword) {
            adminAuthenticated = true;
            subscribedClient = false;
            AnnouncementServer.log("Admin login success from " + socket.getRemoteSocketAddress());
            sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(username));
        } else {
            adminAuthenticated = false;
            AnnouncementServer.log("Admin login failed from " + socket.getRemoteSocketAddress());
            sendError(requestId, "Invalid username or password.");
        }
    }

    private boolean requireAdmin(String requestId) {
        if (!adminAuthenticated) {
            sendError(requestId, "Not authorized. Please log in as admin.");
            return false;
        }
        return true;
    }

    // ----- POST / EDIT / DELETE ------------------------------------------

    private void handlePost(String requestId, String[] parts) {
        if (!requireAdmin(requestId)) {
            return;
        }
        if (parts.length < 5) {
            sendError(requestId, "Title, message and duration are required.");
            return;
        }
        String title = MessageProtocol.decodeField(parts[2]).trim();
        String message = MessageProtocol.decodeField(parts[3]).trim();
        String duration = MessageProtocol.decodeField(parts[4]).trim();

        if (title.isEmpty()) {
            sendError(requestId, "Title must not be empty.");
            return;
        }
        if (message.isEmpty()) {
            sendError(requestId, "Message must not be empty.");
            return;
        }

        Announcement created = server.getStore().create(title, message, duration);
        AnnouncementServer.log("Announcement created: \"" + title + "\" (id " + created.getId() + ")");

        String record = MessageProtocol.encodeAnnouncement(created);
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(record));
        broadcast(MessageProtocol.CREATED, record);
    }

    private void handleEdit(String requestId, String[] parts) {
        if (!requireAdmin(requestId)) {
            return;
        }
        if (parts.length < 6) {
            sendError(requestId, "Announcement id, title, message and duration are required.");
            return;
        }
        String id = MessageProtocol.decodeField(parts[2]);
        String title = MessageProtocol.decodeField(parts[3]).trim();
        String message = MessageProtocol.decodeField(parts[4]).trim();
        String duration = MessageProtocol.decodeField(parts[5]).trim();

        if (title.isEmpty() || message.isEmpty()) {
            sendError(requestId, "Title and message must not be empty.");
            return;
        }

        Announcement updated = server.getStore().update(id, title, message, duration);
        if (updated == null) {
            sendError(requestId, "Announcement not found.");
            return;
        }
        AnnouncementServer.log("Announcement edited: \"" + title + "\" (id " + id + ")");

        String record = MessageProtocol.encodeAnnouncement(updated);
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(record));
        broadcast(MessageProtocol.UPDATED, record);
    }

    private void handleDelete(String requestId, String[] parts) {
        if (!requireAdmin(requestId)) {
            return;
        }
        if (parts.length < 3) {
            sendError(requestId, "Announcement id is required.");
            return;
        }
        String id = MessageProtocol.decodeField(parts[2]);
        if (!server.getStore().delete(id)) {
            sendError(requestId, "Announcement not found.");
            return;
        }
        AnnouncementServer.log("Announcement deleted (id " + id + ")");

        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(id));
        broadcast(MessageProtocol.DELETED, id);
    }

    // ----- LIST ----------------------------------------------------------

    private void handleList(String requestId) {
        List<Announcement> list;
        if (adminAuthenticated) {
            // Admins see the complete history, including expired records.
            list = server.getStore().listAll();
            AnnouncementServer.log("Admin history requested (" + list.size() + " records)");
        } else {
            // Clients are read-only and only see active announcements.
            subscribedClient = true;
            list = server.getStore().listActive();
        }

        StringBuilder sb = new StringBuilder();
        for (Announcement a : list) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(MessageProtocol.encodeAnnouncement(a));
        }
        sendAck(requestId, MessageProtocol.OK, MessageProtocol.encodeField(sb.toString()));
    }

    // ----- helpers -------------------------------------------------------

    private void broadcast(String action, String payload) {
        String line = MessageProtocol.build(
                MessageProtocol.BROADCAST,
                "-",
                MessageProtocol.encodeField(action),
                MessageProtocol.encodeField(payload));
        int count = server.broadcast(line, this);
        AnnouncementServer.log("Broadcast " + action + " to " + count + " client(s)");
    }

    private void sendAck(String requestId, String status, String encodedPayload) {
        sendLine(MessageProtocol.build(MessageProtocol.ACK, requestId, status, encodedPayload));
    }

    private void sendError(String requestId, String message) {
        sendLine(MessageProtocol.build(
                MessageProtocol.ACK, requestId, MessageProtocol.ERROR,
                MessageProtocol.encodeField(message)));
    }

    /** Thread-safe write of one protocol line. */
    public void sendLine(String line) {
        PrintWriter w = writer;
        if (w != null) {
            synchronized (w) {
                w.println(line);
            }
        }
    }

    public boolean isSubscribedClient() {
        return subscribedClient;
    }

    public void close() {
        closed = true;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
            // Socket already closed - nothing more to do.
        }
    }
}
