/*
- AdminSession.java
- Holds information about the currently logged-in administrator.
 */
package com.announcement.admin.model; // Puts this file inside the admin model (data) folder.

public class AdminSession { // Small data object that remembers who is signed in and when.

    private final String username; // Saved admin username (cannot be changed after creation).
    private final long loginTime; // Time the admin logged in, stored as milliseconds since 1970.

    public AdminSession(String username, long loginTime) { // Creates a new login session record.
        this.username = username; // Stores the admin's username.
        this.loginTime = loginTime; // Stores the login timestamp.
    }

    public String getUsername() { // Returns the logged-in admin's username.
        return username; // Sends back `username`.
    }

    public long getLoginTime() { // Returns when the admin logged in.
        return loginTime; // Sends back `loginTime`.
    }
}