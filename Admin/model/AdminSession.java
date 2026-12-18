/*
 * AdminSession.java
 * Holds information about the currently logged-in administrator.
 */
package com.announcement.admin.model;

public class AdminSession {

    private final String username;
    private final long loginTime;

    public AdminSession(String username, long loginTime) {
        this.username = username;
        this.loginTime = loginTime;
    }

    public String getUsername() {
        return username;
    }

    public long getLoginTime() {
        return loginTime;
    }
}
