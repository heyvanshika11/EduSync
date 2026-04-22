# 💬 EduSync — Offline Socket Chat Application

A complete **real-time offline chat application** built entirely with **Java**, using **TCP Sockets** for networking, **multithreading** for concurrent client handling, and **Java Swing** for the graphical user interface.

> **Final Year Project** — Demonstrates strong use of Core Java: OOP, Networking, Multithreading, File I/O, Swing GUI, and Data Structures.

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

## 🚀 How to Run

### Prerequisites
- **Java JDK 17+** installed and `java`/`javac` on PATH

### Step 1: Build
```bash
build.bat
```
Or manually:
```bash
mkdir -p out/classes
javac -d out/classes src/common/*.java
javac -d out/classes -cp out/classes src/server/*.java
javac -d out/classes -cp out/classes src/client/*.java
```

### Step 2: Start the Server
```bash
run_server.bat
```
The server will start listening on **port 5000**.

### Step 3: Start Client(s)
Open one or more terminals and run:
```bash
run_client.bat
```
- Enter server host (`localhost` for same machine), port (`5000`), and a unique username.
- The GUI will open with the General chat room.

### Step 4: Chat!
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

**Vansh** — Final Year Project

---

## 📄 License

This project is for academic and educational purposes.
