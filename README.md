# 💬 EduSync — Offline Socket Chat Application

A complete **real-time offline chat application** built entirely with **Java**, using **TCP Sockets** for networking, **multithreading** for concurrent client handling, and **Java Swing** for the graphical user interface.

Demonstrates strong use of Core Java: OOP, Networking, Multithreading, File I/O, Swing GUI, and Data Structures.

---

## 📸 Features

### Core Features
| Feature | Description |
|---|---|
| 🔌 **Client-Server Architecture** | Central server manages all connections; clients connect via TCP sockets |
| 👥 **Multi-User Support** | Multithreaded server handles 50+ simultaneous clients |
| 🌐 **Broadcast Messaging** | Messages sent to all connected users in real-time |
| 🔒 **Private Messaging (PM)** | Direct 1-on-1 messaging between specific users |
| 💬 **Chat Rooms** | Create/join/leave rooms — messages scoped to room members |
| 📋 **Online User List** | Live-updated sidebar of active users |
| 🔐 **Username Validation** | Unique usernames with character validation |
| 🔌 **Graceful Disconnect** | Proper logout notifications and cleanup |

### Advanced Features
| Feature | Description |
|---|---|
| 📎 **File Sharing** | Send files up to 10 MB via Base64 encoding |
| ⌨️ **Typing Indicators** | Real-time "user is typing..." notifications |
| 🕐 **Timestamps** | Every message includes server-side timestamps |
| 📝 **Chat History** | Persistent file-based chat logs (per-user, per-day) |
| 😊 **Emoji Picker** | Built-in emoji panel with 30 popular emojis |
| 🔔 **Notifications** | Unread message badges on tabs + taskbar flash |
| 🎨 **Dark Theme GUI** | Modern dark purple theme with gradient headers |
| 📊 **Server Logging** | Colour-coded console + daily rotating log files |

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         CHAT SERVER                             │
│  ┌──────────┐  ┌───────────────┐  ┌──────────────────────────┐  │
│  │ ServerSocket │  │ Thread Pool   │  │ Active Clients Map      │  │
│  │ (port 5000)  │  │ (50 threads)  │  │ ConcurrentHashMap       │  │
│  └──────┬───────┘  └───────┬───────┘  └────────────┬───────────┘  │
│         │                  │                       │              │
│         ▼                  ▼                       ▼              │
│  ┌──────────────────────────────────────────────────────────────┐ │
│  │              ClientHandler (per client thread)               │ │
│  │   - Reads protocol commands                                  │ │
│  │   - Dispatches to broadcast / PM / room / file methods       │ │
│  │   - Writes chat history to log files                         │ │
│  └──────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
                    │ TCP Socket │
┌─────────────────────────────────────────────────────────────────┐
│                       CHAT CLIENT (Swing GUI)                   │
│  ┌──────────────┐  ┌───────────────┐  ┌─────────────────────┐   │
│  │  LoginDialog  │  │  ChatClient    │  │ ChatClientGUI       │   │
│  │  (connect)    │  │  (networking)  │  │ (main window)       │   │
│  └──────────────┘  └───────────────┘  ├─────────────────────┤   │
│                                        │ UserListPanel       │   │
│                                        │ ChatPanel (tabs)    │   │
│                                        │ ChatHistoryManager  │   │
│                                        └─────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
```

---

## 📁 Project Structure

```
java offline chatbot/
├── src/
│   ├── common/                        # Shared protocol & models
│   │   ├── MessageProtocol.java       # Wire protocol (pipe-delimited)
│   │   └── ChatMessage.java           # Message data model
│   ├── server/                        # Server-side
│   │   ├── ChatServer.java            # Main server (accepts connections)
│   │   ├── ClientHandler.java         # Per-client thread (command handler)
│   │   └── ServerLogger.java          # ANSI-coloured console + file logger
│   └── client/                        # Client-side
│       ├── ChatClient.java            # Networking layer (socket I/O)
│       ├── ChatClientGUI.java         # Main window (tabs, header, status)
│       ├── LoginDialog.java           # Modern dark login dialog
│       ├── ChatPanel.java             # Message bubbles + input area
│       ├── UserListPanel.java         # Sidebar (rooms + online users)
│       └── ChatHistoryManager.java    # Local chat log persistence
├── build.bat                          # Compile all sources
├── run_server.bat                     # Launch the server
├── run_client.bat                     # Launch a client
└── README.md                          # This file
```

---

## 🚀 How to Run (Locally)

### Prerequisites
- **Java JDK 17+** installed and `java`/`javac` on PATH

### 🚀 Quick Start (Windows)
Simply double-click the **`run_app.bat`** file! 

This automated launcher will:
1. Build the project automatically if it hasn't been compiled yet.
2. Check if the server is running on port 5000, and start it if needed.
3. Launch the Chat Client GUI.

To open additional clients for testing, simply double-click `run_app.bat` again.

### 🛠️ Manual Execution
**1. Build:** Run `build.bat`
**2. Server:** Run `run_server.bat`
**3. Client:** Run `run_client.bat` (Use `localhost` and port `5000`)

---

## 🌍 How to Deploy (Multiplayer over Internet)

To let other people connect to your chat app from different computers over the internet, you need to deploy the Server and distribute the Client.

### 1. Deploying the Server (Backend)
The server must be hosted on a machine that is always online with a public IP address (like an AWS EC2 instance, DigitalOcean Droplet, or local machine with Port Forwarding).
- Upload the compiled `out/classes` folder to your server.
- Run the server using: `java -cp out/classes server.ChatServer`
- **Important:** Make sure to open **Port 5000** in your cloud provider's firewall settings so external computers can connect.

### 2. Distributing the Client (Frontend GUI)
You don't need to share the source code with your users. 
- Package the client classes into a `.jar` file (Java Archive). 
- You can also use a tool like **Launch4j** to convert the `.jar` into a standard Windows `.exe` file.
- Users only need the JRE (Java Runtime Environment) installed to run the client.

### 3. How Users Connect
When users open your Client app, they should type the **Public IP Address** of your cloud server (e.g., `198.51.100.23`) instead of `localhost`, using port `5000`.

### 💬 Chat Controls!
- **Broadcast:** Type in the General tab and press Enter
- **Private Message:** Double-click a user in the sidebar
- **Chat Rooms:** Click a room or create a new one using the "+" input
- **Send Files:** Click 📎 to attach and send a file
- **Emojis:** Click 😊 to open the emoji picker

---

## 🔧 Core Java Concepts Demonstrated

| Concept | Where Used |
|---|---|
| **OOP (Classes, Inheritance, Polymorphism)** | All classes; `ChatPanel.Mode` enum; `ChatMessage.Type` enum |
| **Networking (TCP Sockets)** | `ChatServer`, `ChatClient`, `ClientHandler` |
| **Multithreading** | `ExecutorService` thread pool; `ClientHandler` implements `Runnable` |
| **Concurrency** | `ConcurrentHashMap` for thread-safe client/room maps |
| **File I/O** | `ServerLogger`, `ChatHistoryManager`, file transfer save |
| **Swing GUI** | `ChatClientGUI`, `LoginDialog`, `ChatPanel`, `UserListPanel` |
| **Data Structures** | `HashMap`, `ArrayList`, `ConcurrentHashMap`, `Set` |
| **Design Patterns** | Observer (callbacks), Strategy (message handlers), Factory (panels) |
| **Exception Handling** | Network errors, file I/O, input validation |
| **Event-Driven Programming** | Swing listeners, `ActionListener`, `MouseAdapter` |

---

## 📡 Message Protocol

All messages use a **pipe-delimited** text protocol over TCP:

```
Client → Server:
  LOGIN|username
  MSG|message
  PM|target|message
  ROOM_MSG|room|message
  JOIN_ROOM|room
  TYPING|target|1
  FILE|target|filename|size|base64data
  LOGOUT

Server → Client:
  MSG|sender|message|timestamp
  PM|sender|target|message|timestamp
  JOIN|username|timestamp
  LEAVE|username|timestamp
  USERLIST|user1,user2,...
  ROOMLIST|room1[n],room2[n],...
  ERROR|message
  SUCCESS|message
```

---

## 👤 Author

**Vanshika** 

---

## 📄 License

This project is for academic and educational purposes.
