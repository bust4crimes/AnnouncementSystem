/*
- AnnouncementServer.java
- Listens for TCP connections, starts one ClientHandler per connection and
- broadcasts announcement changes to subscribed Client connections.
 */
package com.announcement.server.network; // Puts this file inside the server network folder.

import com.announcement.server.config.ServerConfig; // Holds server constants like port backlog, storage path, and admin user.
import com.announcement.server.storage.AnnouncementStore; // Handles saving and loading announcements from disk.

import java.io.File; // Represents the storage file path for logging.
import java.io.IOException; // Signals socket bind, accept, or close errors.
import java.net.InetSocketAddress; // Combines port and backlog for binding the server socket.
import java.net.ServerSocket; // Listens for incoming TCP connections from Admin and Client apps.
import java.net.Socket; // Represents one connected Admin or Client session.
import java.text.SimpleDateFormat; // Formats console log timestamps.
import java.util.Date; // Current time object used for log lines.
import java.util.List; // Ordered collection interface.
import java.util.concurrent.CopyOnWriteArrayList; // Thread-safe list of active connection handlers.

public class AnnouncementServer { // Core TCP server that accepts connections and pushes live updates to Clients.

    private final int port; // TCP port this server listens on.
    private final AnnouncementStore store; // Persistent storage for announcements.
    private final List<ClientHandler> handlers = new CopyOnWriteArrayList<>(); // All currently connected handlers.

    private volatile boolean running = false; // True while the server accept loop is active.
    private ServerSocket serverSocket; // Listening socket bound to the LAN port.

    public AnnouncementServer(int port) { // Initializes the server with its port and storage backend.
        this.port = port; // Saves the listening port.
        this.store = new AnnouncementStore(); // Loads or prepares the announcement storage file.
    }

    public AnnouncementStore getStore() { // Gives `ClientHandler` access to the shared announcement store.
        return store; // Returns the store instance.
    }

    /** Accepts connections forever (until stop() is called). */
    public void start() { // Opens the listening socket and spawns a handler thread for each caller.
        try { // Guards socket setup and the accept loop.
            serverSocket = new ServerSocket(); // Creates an unbound server socket.
            serverSocket.setReuseAddress(true); // Lets the port be reused quickly after restarts.
            // Bind to all interfaces so other computers on the LAN can connect.
            serverSocket.bind(new InetSocketAddress(port), ServerConfig.BACKLOG); // Starts listening on every network adapter.
            running = true; // Marks the server as running.

            log("Server started. Listening on port " + port + " (all interfaces)."); // Logs startup port.
            log("Storage file: " // Logs the full path of the database file.
                    + new File(ServerConfig.STORAGE_DIR, ServerConfig.STORAGE_FILE).getAbsolutePath()); // Resolves absolute path.
            log("Admin username: " + ServerConfig.ADMIN_USERNAME); // Prints configured admin account name.
            log("Waiting for Admin and Client connections..."); // Signals readiness in the console.

            while (running) { // Keeps accepting new connections until shutdown.
                Socket socket = serverSocket.accept(); // Blocks until an Admin or Client connects.
                log("Connection accepted from " + socket.getRemoteSocketAddress()); // Logs the caller's IP and port.

                ClientHandler handler = new ClientHandler(socket, this); // Creates a protocol handler for this socket.
                handlers.add(handler); // Tracks the active handler for broadcasts and cleanup.
                Thread thread = new Thread(handler, "client-" + socket.getPort()); // Names a worker thread for debugging.
                thread.setDaemon(true); // Allows JVM shutdown if needed.
                thread.start(); // Starts reading commands from this connection.
            }
        } catch (IOException e) { // Handles socket errors during accept or shutdown.
            if (running) { // Only reports an error if we didn't intentionally stop.
                log("Server socket error: " + e.getMessage()); // Logs the failure reason.
            }
        } finally { // Always runs when `start()` exits.
            stop(); // Ensures sockets and handlers are closed.
        }
    }

    /** Stops the listener and closes every open connection. */
    public void stop() { // Cleanly shuts down the listening socket and all active clients.
        if (!running && serverSocket == null) { // Avoids duplicate shutdown work.
            return; // Already stopped.
        }
        running = false; // Stops the accept loop.
        try { // Attempts to close the listening socket.
            if (serverSocket != null && !serverSocket.isClosed()) { // Only close if still open.
                serverSocket.close(); // Unblocks `accept()` and frees the port.
            }
        } catch (IOException ignored) { // Ignores close errors during shutdown.
            // Already closed. // Nothing else needed.
        }
        for (ClientHandler handler : handlers) { // Loops over every connected session.
            handler.close(); // Closes each client socket cleanly.
        }
        handlers.clear(); // Empties the active handler list.
        log("Server stopped."); // Confirms shutdown in the console.
    }

    public void removeHandler(ClientHandler handler) { // Removes a disconnected handler from the broadcast list.
        handlers.remove(handler); // Safe removal on `CopyOnWriteArrayList`.
    }

    /**
- Sends one broadcast line to every subscribed Client connection except
- the sender. A broken connection is skipped without interrupting others.
     *
- @return number of connections the line was sent to
     */
    public int broadcast(String line, ClientHandler sender) { // Pushes an announcement update to listening Clients.
        int count = 0; // Tracks how many Clients received the message.
        for (ClientHandler handler : handlers) { // Checks every connected session.
            if (handler == sender || !handler.isSubscribedClient()) { // Skips the sender and unsubscribed/Admin sockets.
                continue; // Move to next handler.
            }
            handler.sendLine(line); // Sends the `BROADCAST` line over TCP.
            count++; // Increments delivery counter.
        }
        return count; // Returns total recipients notified.
    }

    /** Console log with a timestamp. */
    public static void log(String message) { // Prints a timestamped `[HH:mm:ss]` line to standard output.
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date()); // Formats current local time.
        System.out.println("[" + time + "] " + message); // Writes the formatted log entry.
    }
}