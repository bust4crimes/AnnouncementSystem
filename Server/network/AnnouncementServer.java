/*
 * AnnouncementServer.java
 * Listens for TCP connections, starts one ClientHandler per connection and
 * broadcasts announcement changes to subscribed Client connections.
 */
package com.announcement.server.network;

import com.announcement.server.config.ServerConfig;
import com.announcement.server.storage.AnnouncementStore;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class AnnouncementServer {

    private final int port;
    private final AnnouncementStore store;
    private final List<ClientHandler> handlers = new CopyOnWriteArrayList<>();

    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public AnnouncementServer(int port) {
        this.port = port;
        this.store = new AnnouncementStore();
    }

    public AnnouncementStore getStore() {
        return store;
    }

    /** Accepts connections forever (until stop() is called). */
    public void start() {
        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            // Bind to all interfaces so other computers on the LAN can connect.
            serverSocket.bind(new InetSocketAddress(port), ServerConfig.BACKLOG);
            running = true;

            log("Server started. Listening on port " + port + " (all interfaces).");
            log("Storage file: "
                    + new File(ServerConfig.STORAGE_DIR, ServerConfig.STORAGE_FILE).getAbsolutePath());
            log("Admin username: " + ServerConfig.ADMIN_USERNAME);
            log("Waiting for Admin and Client connections...");

            while (running) {
                Socket socket = serverSocket.accept();
                log("Connection accepted from " + socket.getRemoteSocketAddress());

                ClientHandler handler = new ClientHandler(socket, this);
                handlers.add(handler);
                Thread thread = new Thread(handler, "client-" + socket.getPort());
                thread.setDaemon(true);
                thread.start();
            }
        } catch (IOException e) {
            if (running) {
                log("Server socket error: " + e.getMessage());
            }
        } finally {
            stop();
        }
    }

    /** Stops the listener and closes every open connection. */
    public void stop() {
        if (!running && serverSocket == null) {
            return;
        }
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // Already closed.
        }
        for (ClientHandler handler : handlers) {
            handler.close();
        }
        handlers.clear();
        log("Server stopped.");
    }

    public void removeHandler(ClientHandler handler) {
        handlers.remove(handler);
    }

    /**
     * Sends one broadcast line to every subscribed Client connection except
     * the sender. A broken connection is skipped without interrupting others.
     *
     * @return number of connections the line was sent to
     */
    public int broadcast(String line, ClientHandler sender) {
        int count = 0;
        for (ClientHandler handler : handlers) {
            if (handler == sender || !handler.isSubscribedClient()) {
                continue;
            }
            handler.sendLine(line);
            count++;
        }
        return count;
    }

    /** Console log with a timestamp. */
    public static void log(String message) {
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date());
        System.out.println("[" + time + "] " + message);
    }
}
