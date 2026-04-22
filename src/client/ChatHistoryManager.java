package client;

import common.ChatMessage;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static client.LoginDialog.*;

/**
 * ChatHistoryManager – Persists chat messages to local log files and
 * provides a method to load previous session history for display.
 */
public class ChatHistoryManager {

    private static final String HIST_DIR = "logs/client/";
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private PrintWriter writer;
    private final String username;

    public ChatHistoryManager(String username) {
        this.username = username;
        ensureDir();
        openFile();
    }

    private void ensureDir() {
        File dir = new File(HIST_DIR);
        if (!dir.exists()) dir.mkdirs();
    }

    private void openFile() {
        String date = LocalDate.now().format(FILE_FMT);
        String path = HIST_DIR + username + "_" + date + ".log";
        try {
            writer = new PrintWriter(new FileWriter(path, true), true);
        } catch (IOException e) {
            System.err.println("Cannot open history file: " + e.getMessage());
        }
    }

    public synchronized void save(ChatMessage msg) {
        if (writer != null) writer.println(msg.toLogLine());
    }

    /**
     * Load today's chat history lines from the log file.
     */
    public List<String> loadToday() {
        List<String> lines = new ArrayList<>();
        String date = LocalDate.now().format(FILE_FMT);
        String path = HIST_DIR + username + "_" + date + ".log";
        File f = new File(path);
        if (!f.exists()) return lines;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) lines.add(line);
        } catch (IOException e) {
            System.err.println("Cannot read history: " + e.getMessage());
        }
        return lines;
    }

    public void close() {
        if (writer != null) writer.close();
    }
}
