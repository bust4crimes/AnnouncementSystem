# LAN-Based Announcement System

A simple desktop announcement system for a local area network (LAN), written in
plain Java (Swing + TCP sockets). It is split into three independent
applications that talk to each other over real TCP connections:

| Application | Purpose |
|-------------|---------|
| **Server**  | Listens for connections, authenticates the Admin, stores announcements on disk, and broadcasts every change to connected Clients. |
| **Admin**   | Login-protected dashboard where an administrator posts, edits, and deletes announcements and configures the Server address. |
| **Client**  | Read-only viewer. It shows the latest announcement, recent announcements, a searchable history with full details, and live connection status. |

No external libraries, frameworks, Maven, or Gradle are needed - only the JDK.

---

## 1. Requirements

- **JDK 11 or newer** (developed and tested with OpenJDK 25 / Temurin 25).
  `java` and `javac` must be available on the `PATH`.
- **Windows** (the provided `.bat` scripts are for Windows; the Java code itself
  also works on any OS with a JDK).
- For multi-computer testing: all computers must be on the **same LAN** (same
  router / Wi-Fi network).

Check your JDK from Command Prompt:

```bat
java -version
javac -version
```

---

## 2. Folder Structure

```
AnnouncementSystem/
├── Server/
│   ├── config/ServerConfig.java        Port, storage location, admin credentials (hashed)
│   ├── model/Announcement.java         Announcement data model
│   ├── protocol/MessageProtocol.java   Line-based protocol, Base64 fields, record (de)serialization
│   ├── storage/AnnouncementStore.java  File storage, create/update/delete, expiry calculation
│   ├── network/AnnouncementServer.java TCP ServerSocket, accepts connections, broadcasts
│   ├── network/ClientHandler.java      One connection per thread; LOGIN/POST/EDIT/DELETE/LIST/PING
│   ├── app/ServerMain.java             Entry point
│   ├── build.bat                       Compile the Server
│   └── announcements/announcements.db  Created automatically at first start (persistent data)
├── Admin/
│   ├── config/AdminConfig.java         Server IP/port, saved to admin-config.properties
│   ├── model/Announcement.java         Announcement model
│   ├── model/AdminSession.java         Logged-in admin info
│   ├── auth/LoginPanel.java            Login card
│   ├── auth/AuthService.java           Login/logout through the Server
│   ├── network/AdminSocketClient.java  TCP client with request/response matching
│   ├── ui/AdminFrame.java              Main window, CardLayout navigation
│   ├── ui/SidebarPanel.java            Sidebar navigation
│   ├── ui/Theme.java                   Colours, fonts, shared styling
│   ├── compose/ComposePanel.java       Announcement form + send logic
│   ├── compose/PreviewPanel.java       Live preview (local only)
│   ├── history/HistoryPanel.java       History table, Edit, Delete
│   ├── history/RecentTableModel.java   JTable model
│   ├── settings/SettingsPanel.java     Server IP/port settings
│   ├── settings/AboutDialog.java       About dialog
│   ├── app/AdminMain.java              Entry point
│   ├── build.bat                       Compile the Admin app
│   └── admin-config.properties         Created when settings are saved
├── Client/
│   ├── config/ClientConfig.java        Server IP/port, saved to client-config.properties
│   ├── model/Announcement.java         Announcement model
│   ├── network/ClientSocketListener.java  Connection loop, auto-reconnect, broadcasts, LIST
│   ├── ui/ClientFrame.java             Main window, forwards socket events to the EDT
│   ├── ui/SidebarPanel.java            Sidebar + connection indicator
│   ├── ui/Theme.java                   Colours, fonts, shared styling
│   ├── home/HomePanel.java             Welcome banner + latest/recent sections
│   ├── home/LatestCardPanel.java       Prominent latest announcement card
│   ├── home/RecentListPanel.java       Recent announcements list
│   ├── history/HistoryPanel.java       Searchable history table
│   ├── history/DetailDialog.java       Full announcement details
│   ├── about/AboutPanel.java           About page
│   ├── app/ClientMain.java             Entry point
│   ├── build.bat                       Compile the Client app
│   └── client-config.properties        Created when settings are saved
├── build_all.bat                       Builds all three applications
├── run_server.bat                      Starts the Server
├── run_admin.bat                       Starts the Admin application
├── run_client.bat                      Starts the Client application
└── README.md
```

---

## 3. Default Admin Credentials

| Username | Password |
|----------|----------|
| `admin`  | `admin123` |

The Admin application does **not** check the password locally. It sends the
credentials to the Server, and only the Server decides whether they are valid.
The Server stores only a SHA-256 hash of the password (`Server/config/ServerConfig.java`).

---

## 4. Build and Run (same computer)

Open **Command Prompt** in the `AnnouncementSystem` folder.

### Build everything at once

```bat
build_all.bat
```

### Or build each application separately

```bat
cd Server
build.bat
cd ..

cd Admin
build.bat
cd ..

cd Client
build.bat
cd ..
```

Each `build.bat` compiles all `.java` files of that application into its own
`out` folder. The equivalent manual commands are:

```bat
cd Server
mkdir out
dir /s /b *.java > sources.txt
javac -d out @sources.txt
java -cp out com.announcement.server.app.ServerMain
```

```bat
cd Admin
mkdir out
dir /s /b *.java > sources.txt
javac -d out @sources.txt
java -cp out com.announcement.admin.app.AdminMain
```

```bat
cd Client
mkdir out
dir /s /b *.java > sources.txt
javac -d out @sources.txt
java -cp out com.announcement.client.app.ClientMain
```

### Run

Open **three separate Command Prompt windows** in the `AnnouncementSystem` folder:

```bat
:: Window 1 - Server (keep it open)
run_server.bat
```

```bat
:: Window 2 - Admin
run_admin.bat
```

```bat
:: Window 3 - Client
run_client.bat
```

`run_server.bat` also accepts an optional port: `run_server.bat 8080`.

### Server console output

The Server prints timestamped logs for startup, the listening port, the storage
file location, every connection/disconnection, Admin login attempts,
announcement creation/editing/deletion, and every broadcast (including how many
Clients received it). Example:

```
[10:15:02] Server started. Listening on port 8080 (all interfaces).
[10:15:02] Storage file: C:\...\Server\announcements\announcements.db
[10:15:20] Connection accepted from /192.168.1.25:51244
[10:15:26] Admin login success from /192.168.1.25:51244
[10:15:41] Announcement created: "Office closed on Friday" (id 5d0c...)
[10:15:41] Broadcast CREATED to 2 client(s)
```

---

## 5. Configuration (Server IP and Port)

- **Server port:** `Server/config/ServerConfig.java` → `DEFAULT_PORT = 8080`
  (or pass a port on the command line: `run_server.bat 9090`).
- **Admin:** sidebar → **Settings** → enter Server IP address and port → **Save Settings**.
  Saved to `Admin/admin-config.properties`. After saving you are returned to the
  login screen so the new address is used.
- **Client:** there is no settings screen; edit `Client/client-config.properties`
  (created next to the Client working folder) or create it manually:

  ```properties
  server.host=192.168.1.50
  server.port=8080
  ```

  Then start the Client again.

Defaults when no settings file exists: `127.0.0.1` port `8080`.

> `127.0.0.1` (localhost) only works when the Client/Admin run on the **same
> computer** as the Server. For two or more computers, use the Server PC's LAN
> IPv4 address (for example `192.168.1.50`).

If you change the port on the Server, use the same port in Admin and Client.

---

## 6. Local Testing (one computer)

1. Start the Server: `run_server.bat`.
2. Start the Admin: `run_admin.bat`. Log in with `admin` / `admin123`.
3. Start one or more Clients: `run_client.bat`.
   The Client sidebar shows a green dot and **"Connected to Server"**.
4. In the Admin, type a **Title** and **Message**, choose a **Duration**
   (1 Day, 3 Days, 1 Week, Until Removed). The right-hand panel previews the
   announcement live without contacting the Server.
5. Click **Send Announcement**.
   - The form clears only after the Server acknowledges the announcement.
   - All connected Clients immediately show it in the **Latest Announcement**
     card and the **Recent Announcements** list; no restart is needed.
6. Click **View All** (or **History** in the sidebar) to see the history table:
   Date & Time, Title, Duration. Select a row and click **Edit** or **Delete**.
   - Edit: change title, message and/or duration; save. Clients update instantly.
   - Delete: confirm; the announcement disappears from Clients immediately.
7. Try the Client features: search field in **History**, double-click a row (or
   **View Details**) to open the full announcement, **Refresh** button on Home,
   and the "Last updated" timestamp.
8. Test disconnect: close the Server window. The Client indicator turns red and
   shows **"Disconnected from Server"**. Start the Server again - the Client
   reconnects automatically within about 4 seconds and refreshes its list.
9. Test persistence: post an announcement, close the Server, start it again.
   The announcement is still there (stored in
   `Server/announcements/announcements.db`) and is reloaded for Clients.
10. Test logout: in the Admin sidebar click **Logout**, confirm, and you return
    to the login screen.

**Duration / expiry:** the Server calculates the expiry time. Expired
announcements are no longer sent to Clients (they disappear on the next refresh
or list request), but they remain in the Admin history table marked
`(expired)` and can still be edited or deleted by the Admin.

---

## 7. Two-PC (or more) LAN Testing

Use one computer as the **Server PC** and one or more other computers as
**Admin PC / Client PC**. All computers must be connected to the same router or
Wi-Fi network.

### Step 1 - Start the Server on the Server PC

```bat
run_server.bat
```

Allow Java through Windows Firewall when prompted (see section 8). The Server
listens on **all network interfaces**, so other computers can connect.

### Step 2 - Find the Server PC's LAN IPv4 address

On the Server PC, open Command Prompt and run:

```bat
ipconfig
```

Look at the adapter you are using (for example **Wireless LAN adapter Wi-Fi**
or **Ethernet adapter Ethernet**):

```
IPv4 Address. . . . . . . . . . . : 192.168.1.50
Subnet Mask . . . . . . . . . . . : 255.255.255.0
Default Gateway . . . . . . . . . : 192.168.1.1
```

Write down the **IPv4 Address** (here `192.168.1.50`). Do **not** use the
Default Gateway address and do not use `127.0.0.1` on the other PCs.

### Step 3 - Configure the Admin PC

On the Admin PC:

1. Start `run_admin.bat`.
2. Go to **Settings**, enter:
   - Server IP address: `192.168.1.50` (the Server PC's IPv4 address)
   - Server port: `8080`
3. Click **Save Settings**.
4. Log in with `admin` / `admin123`.

### Step 4 - Configure the Client PC(s)

On each Client PC, create/edit `Client/client-config.properties`:

```properties
server.host=192.168.1.50
server.port=8080
```

(The Client reads this file at startup. Replace the IP with your Server PC's
address.) Start `run_client.bat`. The indicator should turn green:
**"Connected to Server"**.

### Step 5 - Test broadcasting, edit, and delete

1. From the Admin (on the Admin PC), post an announcement.
2. Every connected Client PC should display it immediately.
3. Edit the announcement in **History**. Every Client PC should show the new
   text right away.
4. Delete the announcement. It should disappear from every Client PC.
5. Start a second Client on another PC (or on the same PC) - it receives the
   current active announcements as soon as it connects.

### Step 6 - Test reconnection

1. Close the Server window on the Server PC. All Clients show
   **"Disconnected from Server"**.
2. Start the Server again. Clients reconnect automatically (about every 4
   seconds) and reload the announcement list.

### Step 7 - Test persistence after restarting the Server

1. Post an announcement.
2. Close the Server (Ctrl + C or close the window) and start it again.
3. Connect a Client or open the Admin history - the announcement is still there.
   It is stored in `Server/announcements/announcements.db` and loaded on startup.

### Same-PC check with localhost

To verify everything on a single PC first, leave the default address
`127.0.0.1` and port `8080` unchanged and follow section 6.

---

## 8. Windows Firewall

Windows Defender Firewall may block incoming connections to the Server unless
Java is allowed. Do **one** of the following on the **Server PC**:

### Option A - Allow when prompted

The first time the Server starts, Windows may show a **Windows Security Alert**
("Java(TM) Platform SE binary"). Tick **Private networks** and click
**Allow access**. Do the same for the Admin/Client if prompted.

### Option B - Create an inbound rule manually

1. Open **Start** → search **Windows Defender Firewall with Advanced Security**.
2. Click **Inbound Rules** → **New Rule...**
3. Select **Port** → **Next**.
4. Select **TCP**, **Specific local ports**: `8080` (or your chosen port) → **Next**.
5. Select **Allow the connection** → **Next**.
6. Tick **Private** (and **Domain** if your network uses it) → **Next**.
7. Name it `LAN Announcement Server` → **Finish**.

Also make sure the network profile is set to **Private**:
Settings → Network & Internet → Wi-Fi/Ethernet → your network → **Private network**.

### Option C - Command Prompt (run as Administrator)

```bat
netsh advfirewall firewall add rule name="LAN Announcement Server" dir=in action=allow protocol=TCP localport=8080
```

---

## 9. How It Works (short overview)

### Protocol

Every message is **one line** of UTF-8 text:

```
TYPE|requestId|field1|field2|...
```

Every field value is **Base64-encoded UTF-8**, so spaces, `|`, commas and
multiline messages are transmitted safely. The server parses and validates
every line in `Server/protocol/MessageProtocol.java`.

| Message | Direction | Meaning |
|---------|-----------|---------|
| `LOGIN\|id\|user\|pass` | Admin → Server | Authenticate as admin |
| `POST\|id\|title\|message\|duration` | Admin → Server | Create an announcement |
| `EDIT\|id\|annId\|title\|message\|duration` | Admin → Server | Update an announcement |
| `DELETE\|id\|annId` | Admin → Server | Delete an announcement |
| `LIST\|id` | Admin/Client → Server | Request announcements (Admin: all records; Client: active only) |
| `PING\|id` | any → Server | Health check |
| `DISCONNECT\|id` | any → Server | Graceful close |
| `ACK\|id\|OK\|payload` | Server → requester | Success response, matched by request id |
| `ACK\|id\|ERROR\|message` | Server → requester | Error response |
| `BROADCAST\|-\|action\|payload` | Server → Clients | `CREATED`, `UPDATED` (full record) or `DELETED` (id) |

Announcements are serialized as
`base64(id),base64(title),base64(message),createdAtMillis,base64(duration),expiresAtMillis`
and lists of them are joined with `;`.

### Threading

- **Server:** one thread per connection; broadcasts use a thread-safe list
  (`CopyOnWriteArrayList`) and each write is synchronized on the sender's
  `PrintWriter`. A dead client cannot stop broadcasts to others.
- **Admin:** `SwingWorker` performs every network call; the socket reader thread
  only queues `ACK` lines, matched to requests by numeric request id with a
  10-second timeout. The Send button is disabled while a post is in flight.
- **Client:** a background connection thread reads `LIST` responses and
  `BROADCAST` lines. Updates are handed to Swing through
  `SwingUtilities.invokeLater`. After an unexpected disconnect it waits 4
  seconds before retrying, shown by the connection indicator.
- No blocking socket operation ever runs on the Swing Event Dispatch Thread.

### Files written at runtime

| File | Written by | Content |
|------|-----------|---------|
| `Server/announcements/announcements.db` | Server | Persistent announcements |
| `Admin/admin-config.properties` | Admin | Server IP and port |
| `Client/client-config.properties` | Client (read at startup) | Server IP and port |

All paths are relative to the folder each application is started from (the
`run_*.bat` scripts start each app inside its own folder).

---

## 10. Common Connection Problems and Solutions

| Problem | Likely cause | Solution |
|---------|--------------|----------|
| Client shows **Disconnected from Server** | Server not running, wrong IP/port, or firewall blocking | Start the Server; check `client-config.properties`; allow port 8080 in Windows Firewall; verify both PCs are on the same LAN. |
| Admin login says **"Could not connect"** / **"Connection refused"** | Wrong Server IP/port in Admin Settings | Open **Settings**, enter the Server PC's IPv4 address and port, save, log in again. |
| Works on the Server PC but not from another PC | Admin/Client still use `127.0.0.1` | Replace `127.0.0.1` with the Server PC's LAN IPv4 address from `ipconfig`. |
| `Address already in use` / `BindException` in Server console | Another Server instance (or program) uses the port | Close the other instance, or start on another port: `run_server.bat 8081` and update Admin/Client port to `8081`. |
| `javac` is not recognized | JDK not installed or not on `PATH` | Install JDK 11+ and add its `bin` folder to `PATH`; reopen Command Prompt. |
| `Invalid username or password` | Wrong credentials | Use `admin` / `admin123`. |
| Clients do not update after Server restart | Client still retrying | Wait about 4 seconds - it reconnects automatically. If it does not, check the Server is on the same IP/port. |
| Server works locally, but remote PCs time out | Windows Firewall or network profile is Public | Add the inbound TCP rule (section 8) and set the network profile to Private. |
| Clients on Wi-Fi cannot reach the Server PC | Router "AP isolation" / guest network | Use the same non-guest network or connect both PCs to the same switch/router. |
| Settings saved in Admin but login still fails | New settings only take effect on the login screen | After saving you are returned to login automatically; retry with the new address. |

---

## 11. Notes and Limitations

- Credentials and announcement text travel as Base64 over plain TCP - this is a
  student LAN project and **not encrypted**. Do not use it on untrusted networks.
- The admin account is a single fixed account defined on the Server; there is
  no user management.
- The Admin must be logged in for POST / EDIT / DELETE; unauthenticated
  connections are read-only (LIST / PING).
- Client settings (`client-config.properties`) are edited in a text file; only
  the Admin has a Settings screen.
- If a Client stays connected for a long time, an announcement that expires is
  hidden from the dashboard immediately (checked on every update) and is removed
  from the list on the next refresh, reconnect, or connection start.
- Tested on Windows with OpenJDK 25; requires JDK 11 or newer.
