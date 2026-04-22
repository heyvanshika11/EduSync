package server;

import common.MessageProtocol;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ServerLogger - Thread-safe logger that writes events to both
 * the console and a daily rotating server log file.
 */
public class ServerLogger {

    private static final String LOG_DIR   = "logs/server/";
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter LOG_FMT  = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ANSI colour codes for console output
    private static final String ANSI_RESET  = "\u001B[0m";
    private static final String ANSI_RED    = "\u001B[31m";
    private static final String ANSI_GREEN  = "\u001B[32m";
    private static final String ANSI_YELLOW = "\u001B[33m";
    private static final String ANSI_CYAN   = "\u001B[36m";
    private static final String ANSI_PURPLE = "\u001B[35m";

    private PrintWriter fileWriter;
    private String currentLogDate;
    private final Object lock = new Object();

    public ServerLogger() {
        ensureLogDir();
        openLogFile();
    }

    private void ensureLogDir() {
        File dir = new File(LOG_DIR);
        if (!dir.exists()) dir.mkdirs();
    }

    private void openLogFile() {
        currentLogDate = LocalDateTime.now().format(FILE_FMT);
        String path = LOG_DIR + "server_" + currentLogDate + ".log";
        try {
            fileWriter = new PrintWriter(new FileWriter(path, true), true);
        } catch (IOException e) {
            System.err.println("WARNING: Could not open log file: " + e.getMessage());
        }
    }

    /**
     * Log a message with a given level tag.
     * @param level  INFO | JOIN | LEAVE | MSG | PM | ROOM | ERROR | FILE
     * @param text   The log message
     */
    public synchronized void log(String level, String text) {
        String today = LocalDateTime.now().format(FILE_FMT);
        // Rotate log file at midnight
        if (!today.equals(currentLogDate)) {
            if (fileWriter != null) fileWriter.close();
            openLogFile();
        }

        String timestamp = LocalDateTime.now().format(LOG_FMT);
        String line = String.format("[%s] [%-6s] %s", timestamp, level, text);

        // Colour the console line
        String coloured = colour(level) + line + ANSI_RESET;
        System.out.println(coloured);

        // Write plain text to file
        if (fileWriter != null) fileWriter.println(line);
    }

    private String colour(String level) {
        return switch (level) {
            case "ERROR"  -> ANSI_RED;
            case "JOIN"   -> ANSI_GREEN;
            case "LEAVE"  -> ANSI_YELLOW;
            case "MSG"    -> ANSI_CYAN;
            case "PM"     -> ANSI_PURPLE;
            case "ROOM"   -> ANSI_CYAN;
            default       -> "";
        };
    }

    public void close() {
        if (fileWriter != null) fileWriter.close();
    }
}
