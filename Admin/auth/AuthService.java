/*
 * AuthService.java
 * Handles admin authentication through the Server. The password is sent to
 * the Server for validation; the Server is the only component that knows
 * whether the credentials are valid.
 */
package com.announcement.admin.auth;

import com.announcement.admin.model.AdminSession;
import com.announcement.admin.network.AdminSocketClient;

import java.io.IOException;

public class AuthService {

    private final AdminSocketClient client = new AdminSocketClient();
    private AdminSession session;

    /**
     * Connects to the Server and validates the credentials.
     *
     * @return the active session on success
     * @throws IOException with a readable message on failure
     */
    public AdminSession login(String username, String password) throws IOException {
        try {
            client.connect();
            client.login(username, password);
            session = new AdminSession(username, System.currentTimeMillis());
            return session;
        } catch (IOException e) {
            client.close();
            throw e;
        }
    }

    public AdminSocketClient getClient() {
        return client;
    }

    public AdminSession getSession() {
        return session;
    }

    public void logout() {
        client.disconnect();
        session = null;
    }
}
