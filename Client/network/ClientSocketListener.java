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
package com.announcement.client.network;

import com.announcement.client.config.ClientConfig;
import com.announcement.client.model.Announcement;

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
import java.util.Comparator;
import java.util.List;

public class ClientSocketListener {

    /** Callbacks used by the UI. They are invoked from a background thread. */
    public interface Listener {
        void onConnectionChanged(boolean connected);

        void onAnnouncementsChanged(List<Announcement> announcements);
    }

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int RETRY_DELAY_MS = 4000;

    private final Listener listener;
    private final List<Announcement> announcements = new ArrayList<>();

    private volatile boolean running = false;
    private volatile boolean connected = false;

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private Thread worker;

    public ClientSocketListener(Listener listener) {
        this.listener = listener;
    }

    /** Starts the connection loop. Safe to call once. */
    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        worker = new Thread(this::connectionLoop, "client-socket");
        worker.setDaemon(true);
        worker.start();
    }

    /** Stops the loop and closes the socket (called when the window closes). */
    public synchronized void stop() {
        running = false;
        closeConnection();
        if (worker != null) {
            worker.interrupt();
        }
    }

    /** Asks the Server for the current announcement list (manual refresh). */
    public void requestRefresh() {
        if (connected) {
            sendListRequest();
        }
    }

    public List<Announcement> getAnnouncements() {
        synchronized (this) {
            return new ArrayList<>(announcements);
        }
    }

    // ----- connection handling -------------------------------------------

    private void connectionLoop() {
        while (running) {
            try {
                connectAndRead();
            } catch (IOException e) {
                // Could not connect or the connection was lost. Retry below.
            } finally {
                closeConnection();
            }
            if (!running) {
                break;
            }
            // Let the UI know we are offline (also covers the first attempt).
            listener.onConnectionChanged(false);
            try {
                Thread.sleep(RETRY_DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void connectAndRead() throws IOException {
        Socket newSocket = new Socket();
        newSocket.connect(
                new InetSocketAddress(ClientConfig.getHost(), ClientConfig.getPort()),
                CONNECT_TIMEOUT_MS);
        BufferedReader newReader = new BufferedReader(
                new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
        PrintWriter newWriter = new PrintWriter(
                new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true);

        synchronized (this) {
            socket = newSocket;
            reader = newReader;
            writer = newWriter;
        }

        connected = true;
        listener.onConnectionChanged(true);

        sendListRequest();

        String line;
        while (running && (line = newReader.readLine()) != null) {
            handleLine(line);
        }
        if (running) {
            throw new IOException("Server closed the connection.");
        }
    }

    private void closeConnection() {
        boolean wasConnected = connected;
        connected = false;
        synchronized (this) {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                    // Already closed.
                }
            }
            socket = null;
            reader = null;
            writer = null;
        }
        if (wasConnected) {
            listener.onConnectionChanged(false);
        }
    }

    private void sendListRequest() {
        PrintWriter w;
        synchronized (this) {
            w = writer;
        }
        if (w != null) {
            synchronized (w) {
                w.println("LIST|0");
            }
        }
    }

    // ----- protocol handling ---------------------------------------------

    private void handleLine(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 2) {
            return;
        }

        if ("ACK".equals(parts[0])) {
            // LIST response: ACK|0|OK|<base64 payload>
            if (parts.length >= 4 && "0".equals(parts[1]) && "OK".equals(parts[2])) {
                List<Announcement> list = parseAnnouncements(decode(parts[3]));
                synchronized (this) {
                    announcements.clear();
                    announcements.addAll(list);
                    sortNewestFirst();
                }
                notifyAnnouncements();
            }
            return;
        }

        if ("BROADCAST".equals(parts[0]) && parts.length >= 4) {
            String action = decode(parts[2]);
            String payload = decode(parts[3]);
            try {
                synchronized (this) {
                    if ("CREATED".equals(action) || "UPDATED".equals(action)) {
                        Announcement changed = parseAnnouncement(payload);
                        removeById(changed.getId());
                        announcements.add(changed);
                        sortNewestFirst();
                    } else if ("DELETED".equals(action)) {
                        removeById(payload);
                    }
                }
                notifyAnnouncements();
            } catch (RuntimeException e) {
                System.err.println("Ignoring malformed broadcast: " + e.getMessage());
            }
        }
    }

    private List<Announcement> parseAnnouncements(String payload) {
        List<Announcement> result = new ArrayList<>();
        if (payload == null || payload.isEmpty()) {
            return result;
        }
        for (String record : payload.split(";")) {
            if (record.isEmpty()) {
                continue;
            }
            try {
                result.add(parseAnnouncement(record));
            } catch (RuntimeException e) {
                System.err.println("Ignoring malformed announcement: " + e.getMessage());
            }
        }
        return result;
    }

    private Announcement parseAnnouncement(String record) {
        String[] parts = record.split(",", -1);
        if (parts.length < 6) {
            throw new IllegalArgumentException("Not enough fields");
        }
        return new Announcement(
                decode(parts[0]),
                decode(parts[1]),
                decode(parts[2]),
                Long.parseLong(parts[3]),
                decode(parts[4]),
                Long.parseLong(parts[5]));
    }

    private void removeById(String id) {
        announcements.removeIf(a -> a.getId().equals(id));
    }

    private void sortNewestFirst() {
        announcements.sort(Comparator.comparingLong(Announcement::getCreatedAt).reversed());
    }

    private void notifyAnnouncements() {
        listener.onAnnouncementsChanged(getAnnouncements());
    }

    private static String decode(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
