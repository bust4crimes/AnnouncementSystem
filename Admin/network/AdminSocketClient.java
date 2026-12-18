/*
 * AdminSocketClient.java
 * TCP client used by the Admin application. Sends protocol requests and waits
 * for the matching ACK response (matched by request id).
 *
 * Blocking network calls must never run on the Swing Event Dispatch Thread;
 * callers use SwingWorker for that reason.
 */
package com.announcement.admin.network;

import com.announcement.admin.config.AdminConfig;
import com.announcement.admin.model.Announcement;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class AdminSocketClient {

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int RESPONSE_TIMEOUT_MS = 10000;

    private final BlockingQueue<String> incoming = new LinkedBlockingQueue<>();
    private final AtomicInteger requestCounter = new AtomicInteger(0);

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private Thread readerThread;
    private volatile boolean connected = false;

    /** Opens the TCP connection and starts the response reader thread. */
    public synchronized void connect() throws IOException {
        if (connected) {
            return;
        }
        Socket newSocket = new Socket();
        newSocket.connect(
                new InetSocketAddress(AdminConfig.getHost(), AdminConfig.getPort()),
                CONNECT_TIMEOUT_MS);
        socket = newSocket;
        reader = new BufferedReader(
                new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
        writer = new PrintWriter(
                new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true);
        connected = true;

        readerThread = new Thread(this::readLoop, "admin-socket-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void readLoop() {
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                // Only acknowledgements matter to the Admin application.
                if (line.startsWith("ACK|")) {
                    incoming.add(line);
                }
            }
        } catch (IOException e) {
            // Connection closed or broken; handled below.
        } finally {
            connected = false;
        }
    }

    /**
     * Sends one request and waits for its acknowledgement.
     *
     * @return the decoded payload of a successful response
     * @throws IOException when the connection fails, the server reports an
     *                     error, or the response times out
     */
    public String sendRequest(String type, String... plainFields) throws IOException {
        if (!connected) {
            throw new IOException("Not connected to the server.");
        }
        int requestId = requestCounter.incrementAndGet();
        StringBuilder sb = new StringBuilder(type).append('|').append(requestId);
        for (String field : plainFields) {
            sb.append('|').append(encode(field));
        }

        PrintWriter w = writer;
        if (w == null) {
            throw new IOException("Not connected to the server.");
        }
        synchronized (w) {
            w.println(sb.toString());
        }

        long deadline = System.currentTimeMillis() + RESPONSE_TIMEOUT_MS;
        while (true) {
            long remaining = deadline - System.currentTimeMillis();
            if (remaining <= 0) {
                throw new IOException("Timed out waiting for the server response.");
            }
            if (!connected && incoming.isEmpty()) {
                throw new IOException("Connection to the server was lost.");
            }
            String response;
            try {
                response = incoming.poll(remaining, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Request interrupted.");
            }
            if (response == null) {
                continue;
            }
            String[] parts = split(response);
            if (parts.length < 3) {
                continue;
            }
            if (!parts[1].equals(String.valueOf(requestId))) {
                // Response for an older request - ignore it.
                continue;
            }
            String status = parts[2];
            String payload = parts.length > 3 ? decode(parts[3]) : "";
            if ("OK".equals(status)) {
                return payload;
            }
            throw new IOException(payload.isEmpty() ? "Server returned an error." : payload);
        }
    }

    // ----- high level operations -----------------------------------------

    public void login(String username, String password) throws IOException {
        sendRequest("LOGIN", username, password);
    }

    public Announcement postAnnouncement(String title, String message, String duration)
            throws IOException {
        String payload = sendRequest("POST", title, message, duration);
        return parseAnnouncement(payload);
    }

    public Announcement editAnnouncement(String id, String title, String message, String duration)
            throws IOException {
        String payload = sendRequest("EDIT", id, title, message, duration);
        return parseAnnouncement(payload);
    }

    public void deleteAnnouncement(String id) throws IOException {
        sendRequest("DELETE", id);
    }

    public List<Announcement> listAnnouncements() throws IOException {
        String payload = sendRequest("LIST");
        List<Announcement> result = new ArrayList<>();
        if (payload.isEmpty()) {
            return result;
        }
        for (String record : payload.split(";")) {
            if (!record.isEmpty()) {
                result.add(parseAnnouncement(record));
            }
        }
        return result;
    }

    public void ping() throws IOException {
        sendRequest("PING");
    }

    /** Sends DISCONNECT (best effort) and closes the socket. */
    public void disconnect() {
        if (connected) {
            try {
                sendRequest("DISCONNECT");
            } catch (IOException ignored) {
                // The connection may already be gone.
            }
        }
        close();
    }

    /** Closes the socket without sending anything. */
    public void close() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
            // Already closed.
        }
    }

    public boolean isConnected() {
        return connected;
    }

    // ----- protocol helpers ----------------------------------------------

    private static String encode(String value) {
        if (value == null) {
            value = "";
        }
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String[] split(String line) {
        return line.split("\\|", -1);
    }

    private static Announcement parseAnnouncement(String record) throws IOException {
        String[] parts = record.split(",", -1);
        if (parts.length < 6) {
            throw new IOException("Invalid announcement data received from the server.");
        }
        try {
            return new Announcement(
                    decode(parts[0]),
                    decode(parts[1]),
                    decode(parts[2]),
                    Long.parseLong(parts[3]),
                    decode(parts[4]),
                    Long.parseLong(parts[5]));
        } catch (RuntimeException e) {
            throw new IOException("Invalid announcement data received from the server.", e);
        }
    }
}
