/*
 * AnnouncementServer.java
 * Listens for TCP connections, starts one ClientHandler per connection and
 * broadcasts announcement changes to subscribed Client connections.
 */
package com.announcement.server.network; // Sets the server network package so ClientHandler and ServerConfig share package visibility.

import com.announcement.server.config.ServerConfig; // Imports backlog, storage, and admin constants so start() and log() can read them.
import com.announcement.server.storage.AnnouncementStore; // Imports the persistence layer so the constructor can load or prepare announcements.

import java.io.File; // Represents the storage path so start() can log the resolved database file location.
import java.io.IOException; // Declares bind, accept, and close failures so start() and stop() can handle them cleanly.
import java.net.InetSocketAddress; // Pairs port and backlog so serverSocket.bind() can open the LAN listener.
import java.net.ServerSocket; // Listens for incoming TCP connections so start() can accept Admin and Client sessions.
import java.net.Socket; // Represents one accepted connection so start() can wrap it in a ClientHandler.
import java.text.SimpleDateFormat; // Formats HH:mm:ss timestamps so log() outputs consistent console lines.
import java.util.Date; // Captures the current time so SimpleDateFormat can format each log entry.
import java.util.List; // Exposes the active handler collection type for broadcast() and cleanup loops.
import java.util.concurrent.CopyOnWriteArrayList; // Provides a thread-safe handler list so accept, remove, and broadcast don't collide.

public class AnnouncementServer { // Coordinates TCP listening, per-connection handlers, storage access, and client broadcasts.

    private final int port; // Stores the TCP port so start() knows which address to bind.
    private final AnnouncementStore store; // Holds the persistent store initialized in the constructor for handlers to read/write.
    private final List<ClientHandler> handlers = new CopyOnWriteArrayList<>(); // Tracks live sessions so broadcast() and stop() can iterate safely.

    private volatile boolean running = false; // Tracks accept-loop state across threads so stop() and catch blocks see shutdowns immediately.
    private ServerSocket serverSocket; // Holds the bound listening socket so start(), stop(), and close checks share it.

    public AnnouncementServer(int port) { // Initializes server fields before start() is called.
        this.port = port; // Saves the requested port so start() can bind it.
        this.store = new AnnouncementStore(); // Creates the storage backend so getStore() and handlers have persisted data ready.
    }

    public AnnouncementStore getStore() { // Exposes the shared store so ClientHandler can persist and query announcements.
        return store; // Returns the initialized AnnouncementStore instance.
    }

    /** Accepts connections forever (until stop() is called). */
    public void start() { // Binds the listening socket, runs the accept loop, and guarantees cleanup on exit.
        try { // Wraps socket setup and accept() so failures route to logging and finally cleanup.
            serverSocket = new ServerSocket(); // Creates an unbound socket so setReuseAddress() and bind() can configure it first.
            serverSocket.setReuseAddress(true); // Allows quick rebinding after restarts so TIME_WAIT doesn't block start().
            // Bind to all interfaces so other computers on the LAN can connect.
            serverSocket.bind(new InetSocketAddress(port), ServerConfig.BACKLOG); // Opens the listener on all NICs using the configured backlog.
            running = true; // Marks the loop active only after bind() succeeds so shutdown checks match reality.

            log("Server started. Listening on port " + port + " (all interfaces)."); // Confirms the bound port in console output.
            log("Storage file: " // Starts the storage-path log line using the configured directory and filename.
                    + new File(ServerConfig.STORAGE_DIR, ServerConfig.STORAGE_FILE).getAbsolutePath()); // Resolves and prints the full disk path.
            log("Admin username: " + ServerConfig.ADMIN_USERNAME); // Logs the configured admin account for operator visibility.
            log("Waiting for Admin and Client connections..."); // Signals that the accept loop is ready for incoming sockets.

            while (running) { // Loops across connections so the server stays up until stop() flips running.
                Socket socket = serverSocket.accept(); // Blocks until a client dials in, returning a live session socket.
                log("Connection accepted from " + socket.getRemoteSocketAddress()); // Records the remote IP/port for debugging.

                ClientHandler handler = new ClientHandler(socket, this); // Wraps socket and server reference so the handler can use getStore()/broadcast().
                handlers.add(handler); // Registers the handler before starting its thread so broadcasts and stop() can reach it.
                Thread thread = new Thread(handler, "client-" + socket.getPort()); // Names a worker thread from the socket port for easier logs.
                thread.setDaemon(true); // Lets the JVM exit cleanly if a handler thread is still winding down.
                thread.start(); // Launches the handler loop so commands from this socket are processed concurrently.
            }
        } catch (IOException e) { // Catches bind, accept, or close errors thrown during the session.
            if (running) { // Suppresses expected errors from stop() closing serverSocket during shutdown.
                log("Server socket error: " + e.getMessage()); // Reports unexpected socket failures to the console.
            }
        } finally { // Runs on every exit path so open sockets and handlers are never leaked.
            stop(); // Tears down the listening socket and every active ClientHandler.
        }
    }

    /** Stops the listener and closes every open connection. */
    public void stop() { // Idempotently closes the server socket, disconnects handlers, and clears state.
        if (!running && serverSocket == null) { // Skips redundant teardown if stop() already ran or start() never bound.
            return; // Exits early without logging a duplicate stop message.
        }
        running = false; // Flips the loop guard first so accept loops and error checks stop immediately.
        try { // Guards listening-socket closure against shutdown I/O exceptions.
            if (serverSocket != null && !serverSocket.isClosed()) { // Avoids closing a null or already-closed socket.
                serverSocket.close(); // Releases the port and unblocks any thread waiting in accept().
            }
        } catch (IOException ignored) { // Absorbs close errors so handler cleanup still runs.
            // Already closed. // Safe to proceed directly to client teardown.
        }
        for (ClientHandler handler : handlers) { // Iterates the snapshot list so each session is closed once.
            handler.close(); // Drops the client socket and stops its handler loop.
        }
        handlers.clear(); // Empties the registry so stale handlers aren't retained in memory.
        log("Server stopped."); // Confirms shutdown completion in the console.
    }

    public void removeHandler(ClientHandler handler) { // Unregisters a finished session so broadcasts skip dead handlers.
        handlers.remove(handler); // Removes handler thread-safely from CopyOnWriteArrayList.
    }

    /**
     * Sends one broadcast line to every subscribed Client connection except
     * the sender. A broken connection is skipped without interrupting others.
     *
     * @return number of connections the line was sent to
     */
    public int broadcast(String line, ClientHandler sender) { // Pushes a protocol line to active subscribed clients and counts deliveries.
        int count = 0; // Initializes the recipient counter before iterating handlers.
        for (ClientHandler handler : handlers) { // Scans all active connections without blocking concurrent adds/removals.
            if (handler == sender || !handler.isSubscribedClient()) { // Filters out the originator and non-subscribed/Admin sockets.
                continue; // Moves to the next handler without sending.
            }
            handler.sendLine(line); // Writes the broadcast frame over the recipient's socket.
            count++; // Records one successful delivery for the return value.
        }
        return count; // Returns how many clients were notified.
    }

    /** Console log with a timestamp. */
    public static void log(String message) { // Prints a local-time-prefixed message to standard output.
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date()); // Formats the current clock time for the prefix.
        System.out.println("[" + time + "] " + message); // Emits the timestamped line to the server console.
    }
}