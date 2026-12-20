/*
- AuthService.java
- Handles admin authentication through the Server. The password is sent to
- the Server for validation; the Server is the only component that knows
- whether the credentials are valid.
 */
package com.announcement.admin.auth; // Says this file lives inside the admin login/auth folder.

import com.announcement.admin.model.AdminSession; // Brings in the info saved for a logged-in admin.
import com.announcement.admin.network.AdminSocketClient; // Brings in the helper that talks to the Server.

import java.io.IOException; // Lets this class report connection or network problems.

public class AuthService { // Handles logging an admin in and out.

    private final AdminSocketClient client = new AdminSocketClient(); // Creates one network helper to talk to the Server.
    private AdminSession session; // Remembers who is currently logged in (or null if logged out).

    /**
- Connects to the Server and validates the credentials.
     *
- @return the active session on success
- @throws IOException with a readable message on failure
     */
    public AdminSession login(String username, String password) throws IOException { // Tries to sign in with a username and password.
        try { // Starts a safe block in case the network fails.
            client.connect(); // Opens the connection to the Server.
            client.login(username, password); // Sends the username and password to the Server to check them.
            session = new AdminSession(username, System.currentTimeMillis()); // Saves the login session with the current time.
            return session; // Gives back the active login session.
        } catch (IOException e) { // Runs if connecting or logging in fails.
            client.close(); // Cleans up the connection so it doesn't stay half-open.
            throw e; // Passes the error back up so the screen can show a message.
        } // Ends the login try/catch block.
    } // Ends the login method.

    public AdminSocketClient getClient() { // Lets other code grab the active Server connection helper.
        return client; // Returns the client object.
    } // Ends getClient.

    public AdminSession getSession() { // Lets other code check who is logged in right now.
        return session; // Returns the saved session.
    } // Ends getSession.

    public void logout() { // Signs the admin out.
        client.disconnect(); // Closes the connection to the Server.
        session = null; // Clears the saved login session.
    } // Ends logout.
} // Ends the AuthService class.