/*
- ServerMain.java
- Entry point of the Announcement Server.
 *
- Usage:  java -cp out com.announcement.server.app.ServerMain [port]
 */
package com.announcement.server.app; // Puts this file inside the server application entry-point folder.

import com.announcement.server.config.ServerConfig; // Holds default server settings such as the port number.
import com.announcement.server.network.AnnouncementServer; // Main TCP server that listens for Admin and Client apps.

public class ServerMain { // Starting class for the Announcement Server process.

    public static void main(String[] args) { // Program entry point when launching the Server from the command line.
        int port = ServerConfig.DEFAULT_PORT; // Starts with the default port (for example, 8080).
        if (args.length > 0) { // Checks if the user passed a custom port argument.
            try { // Attempts to turn the first argument into a whole number.
                port = Integer.parseInt(args[0].trim()); // Uses the custom port after trimming spaces.
            } catch (NumberFormatException e) { // Runs if the argument is not a valid number.
                System.err.println("Invalid port \"" + args[0] + "\". Using default port " + port + "."); // Warns and keeps the default.
            }
        }

        AnnouncementServer server = new AnnouncementServer(port); // Creates the server instance bound to the chosen port.

        // Make sure sockets are closed when the process is stopped (Ctrl+C).
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "server-shutdown")); // Cleans up connections on exit.

        AnnouncementServer.log("LAN Announcement Server"); // Prints the server banner to the console.
        AnnouncementServer.log("Starting up..."); // Logs that startup is beginning.
        server.start(); // Opens the listening socket and begins accepting connections.
    }
}