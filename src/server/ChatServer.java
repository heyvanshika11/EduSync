package server;

import common.MessageProtocol;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * ChatServer - Main server class that manages all client connections.
 * Uses multithreading to handle multiple clients simultaneously.
 */
public class ChatServer {

    public static final int PORT = 5000;
    private static final int MAX_CLIENTS = 50;

    // Thread-safe map of username -> ClientHandler
    private static final ConcurrentHashMap<String, ClientHandler> activeClients = new ConcurrentHashMap<>();

    // Chat rooms: roomName -> set of usernames
    private static final ConcurrentHashMap<String, Set<String>> chatRooms = new ConcurrentHashMap<>();

    // Thread pool for client handlers
    private static final ExecutorService threadPool = Executors.newFixedThreadPool(MAX_CLIENTS);

    private static ServerLogger logger;
    private static volatile boolean running = true;

    public static void main(String[] args) {
        logger = new ServerLogger();
        logger.log("INFO", "ChatServer starting on port " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            serverSocket.setReuseAddress(true);
            logger.log("INFO", "Server is ONLINE and listening for connections...");

            // Shutdown hook for graceful termination
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                running = false;
                logger.log("INFO", "Server shutting down gracefully...");
                broadcastToAll("SERVER", "⚠ Server is shutting down. Goodbye!", null);
                threadPool.shutdown();
            }));

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    clientSocket.setKeepAlive(true);
                    logger.log("INFO", "New connection from: " + clientSocket.getInetAddress().getHostAddress());
                    ClientHandler handler = new ClientHandler(clientSocket, logger);
                    threadPool.execute(handler);
                } catch (IOException e) {
                    if (running) {
                        logger.log("ERROR", "Error accepting client connection: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            logger.log("ERROR", "Server failed to start: " + e.getMessage());
            System.exit(1);
        }
    }

    // ─── Static helper methods accessible by ClientHandlers ────────────────────

    public static boolean registerClient(String username, ClientHandler handler) {
        if (activeClients.containsKey(username)) return false;
        activeClients.put(username, handler);
        logger.log("JOIN", username + " joined the chat.");
        return true;
    }

    public static void removeClient(String username) {
        activeClients.remove(username);
        // Remove from all rooms
        chatRooms.values().forEach(members -> members.remove(username));
        logger.log("LEAVE", username + " left the chat.");
    }

    public static void broadcastToAll(String sender, String message, String excludeUser) {
        String formatted = MessageProtocol.formatBroadcast(sender, message);
        activeClients.forEach((username, handler) -> {
            if (!username.equals(excludeUser)) {
                handler.sendMessage(formatted);
            }
        });
        if (!sender.equals("SERVER")) {
            logger.log("MSG", "[" + sender + " -> ALL]: " + message);
        }
    }

    public static void broadcastToRoom(String sender, String room, String message) {
        Set<String> members = chatRooms.getOrDefault(room, new HashSet<>());
        String formatted = MessageProtocol.formatRoomMessage(sender, room, message);
        members.forEach(username -> {
            ClientHandler h = activeClients.get(username);
            if (h != null) h.sendMessage(formatted);
        });
        logger.log("ROOM", "[" + sender + " -> " + room + "]: " + message);
    }

    public static boolean sendPrivateMessage(String sender, String target, String message) {
        ClientHandler targetHandler = activeClients.get(target);
        ClientHandler senderHandler = activeClients.get(sender);
        if (targetHandler == null) return false;
        String formatted = MessageProtocol.formatPrivate(sender, target, message);
        targetHandler.sendMessage(formatted);
        if (senderHandler != null) senderHandler.sendMessage(formatted);
        logger.log("PM", "[" + sender + " -> " + target + "]: " + message);
        return true;
    }

    public static void sendTypingIndicator(String sender, String target, boolean isTyping) {
        ClientHandler targetHandler = activeClients.get(target);
        if (targetHandler != null) {
            String indicator = MessageProtocol.formatTyping(sender, target, isTyping);
            targetHandler.sendMessage(indicator);
        }
    }

    public static String getUserList() {
        return String.join(",", activeClients.keySet());
    }

    public static ConcurrentHashMap<String, ClientHandler> getActiveClients() {
        return activeClients;
    }

    public static ConcurrentHashMap<String, Set<String>> getChatRooms() {
        return chatRooms;
    }

    public static boolean joinRoom(String username, String roomName) {
        if (!chatRooms.containsKey(roomName)) {
            chatRooms.put(roomName, ConcurrentHashMap.newKeySet());
        }
        chatRooms.get(roomName).add(username);
        return true;
    }

    public static boolean leaveRoom(String username, String roomName) {
        Set<String> members = chatRooms.get(roomName);
        if (members != null) {
            members.remove(username);
            return true;
        }
        return false;
    }

    public static String getRoomList() {
        StringBuilder sb = new StringBuilder();
        chatRooms.forEach((name, members) -> sb.append(name).append("[").append(members.size()).append("]").append(","));
        if (sb.length() > 0) sb.setLength(sb.length() - 1);
        return sb.toString();
    }

    public static ServerLogger getLogger() {
        return logger;
    }
}
