package client;

import client.LoginDialog.RoundedBorder;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

import static client.LoginDialog.*;

/**
 * UserListPanel – Sidebar panel showing online users and chat rooms.
 * Clicking a user opens a PM tab; clicking a room switches to that room.
 */
public class UserListPanel extends JPanel {

    private final DefaultListModel<String> userModel = new DefaultListModel<>();
    private final DefaultListModel<String> roomModel = new DefaultListModel<>();

    private JList<String>  userList;
    private JList<String>  roomList;

    private UserActionListener listener;
    private String myUsername;
    private JPanel joinRoomPanel;
    private JTextField roomNameField;
    private JButton joinBtn;

    // ─── Constructor ─────────────────────────────────────────────────────────────

    public UserListPanel(String myUsername) {
        this.myUsername = myUsername;
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setPreferredSize(new Dimension(200, 0));

        // ── Rooms section ─────────────────────────────────────────────────────────
        JPanel roomsSection = buildSection("💬  Rooms", buildRoomsContent());

        // ── Users section ─────────────────────────────────────────────────────────
        userList = buildStyledList(userModel);
        userList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String selected = userList.getSelectedValue();
                    if (selected != null && !selected.equals(myUsername) && listener != null) {
                        listener.onOpenPM(selected);
                    }
                }
            }
        });
        // Tooltip hint
        userList.setToolTipText("Double-click to open private chat");

        JScrollPane userScroll = styledScroll(userList);
        JPanel usersSection = buildSection("🟢  Online Users", userScroll);

        // ── Join room panel ────────────────────────────────────────────────────────
        joinRoomPanel = buildJoinRoomPanel();

        // Layout
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(roomsSection, BorderLayout.CENTER);
        top.add(joinRoomPanel, BorderLayout.SOUTH);

        add(top, BorderLayout.NORTH);
        add(usersSection, BorderLayout.CENTER);
    }

    // ─── Section builder ─────────────────────────────────────────────────────────

    private JPanel buildSection(String title, Component content) {
        JPanel section = new JPanel(new BorderLayout(0, 4));
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(12, 8, 8, 8));

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(TEXT_MUTED);
        lbl.setBorder(new EmptyBorder(0, 4, 4, 0));
        section.add(lbl, BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);
        return section;
    }

    private Component buildRoomsContent() {
        roomList = buildStyledList(roomModel);
        roomList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    String selected = roomList.getSelectedValue();
                    if (selected != null && listener != null) {
                        // strip the member count "[n]" suffix
                        String roomName = selected.contains("[")
                                ? selected.substring(0, selected.lastIndexOf('[')) : selected;
                        listener.onJoinRoom(roomName.trim());
                    }
                }
            }
        });
        roomList.setToolTipText("Click to switch to room");
        roomList.setVisibleRowCount(4);
        return styledScroll(roomList);
    }

    private JPanel buildJoinRoomPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(0, 8, 10, 8));

        roomNameField = new JTextField();
        roomNameField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        roomNameField.setBackground(BG_FIELD);
        roomNameField.setForeground(TEXT_SECONDARY);
        roomNameField.setCaretColor(ACCENT);
        roomNameField.setBorder(new CompoundBorder(
                new RoundedBorder(BORDER_COLOR, 8, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));
        roomNameField.setPreferredSize(new Dimension(0, 30));

        joinBtn = createIconButton("+", "Join/Create Room");
        joinBtn.addActionListener(e -> {
            String name = roomNameField.getText().trim();
            if (!name.isEmpty() && listener != null) {
                listener.onJoinRoom(name);
                roomNameField.setText("");
            }
        });
        roomNameField.addActionListener(e -> joinBtn.doClick());

        panel.add(roomNameField, BorderLayout.CENTER);
        panel.add(joinBtn,       BorderLayout.EAST);
        return panel;
    }

    // ─── Public update methods (called by GUI from EDT) ───────────────────────────

    public void setUsers(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            userModel.clear();
            for (String u : users) {
                String display = u.equals(myUsername) ? u + " (you)" : u;
                userModel.addElement(display);
            }
        });
    }

    public void setRooms(List<String> rooms) {
        SwingUtilities.invokeLater(() -> {
            roomModel.clear();
            for (String r : rooms) roomModel.addElement(r);
        });
    }

    public void markUserOnline(String username) {
        SwingUtilities.invokeLater(() -> {
            String display = username.equals(myUsername) ? username + " (you)" : username;
            if (!userModel.contains(display)) userModel.addElement(display);
        });
    }

    public void markUserOffline(String username) {
        SwingUtilities.invokeLater(() -> {
            userModel.removeElement(username);
            userModel.removeElement(username + " (you)");
        });
    }

    public void setTeacherMode(boolean isTeacher) {
        SwingUtilities.invokeLater(() -> {
            joinRoomPanel.setVisible(isTeacher); // Always hidden for students, only visible to Teacher
            if (isTeacher) {
                roomNameField.setToolTipText("Create a room for students");
                roomNameField.setText("Create Lesson Room...");
                roomNameField.setForeground(TEXT_MUTED);
                
                // Clear placeholder on focus
                roomNameField.addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent e) {
                        if (roomNameField.getForeground().equals(TEXT_MUTED)) {
                            roomNameField.setText("");
                            roomNameField.setForeground(TEXT_PRIMARY);
                        }
                    }
                });

                joinBtn.setToolTipText("Create Room");
            }
            revalidate();
        });
    }

    public void setListener(UserActionListener l) { this.listener = l; }

    // ─── Helpers ─────────────────────────────────────────────────────────────────

    private <T> JList<T> buildStyledList(DefaultListModel<T> model) {
        JList<T> list = new JList<>(model);
        list.setBackground(BG_PANEL);
        list.setForeground(TEXT_PRIMARY);
        list.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        list.setSelectionBackground(ACCENT);
        list.setSelectionForeground(Color.WHITE);
        list.setFixedCellHeight(30);
        list.setBorder(new EmptyBorder(4, 8, 4, 4));
        list.setCellRenderer(new StyledCellRenderer());
        return list;
    }

    private JScrollPane styledScroll(Component c) {
        JScrollPane sp = new JScrollPane(c,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(new RoundedBorder(BORDER_COLOR, 8, 1));
        sp.getVerticalScrollBar().setUnitIncrement(12);
        sp.getVerticalScrollBar().setUI(new DarkScrollBarUI());
        return sp;
    }

    private JButton createIconButton(String text, String tooltip) {
        JButton btn = new JButton(text) {
            boolean hov = false;
            { addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e){ hov=true; repaint(); }
                public void mouseExited(MouseEvent e) { hov=false; repaint(); }
            }); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hov ? ACCENT_HOVER : ACCENT);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),8,8);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(text, (getWidth()-fm.stringWidth(text))/2,
                        (getHeight()-fm.getHeight())/2 + fm.getAscent());
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(30, 30));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setToolTipText(tooltip);
        return btn;
    }

    // ─── Callback interface ───────────────────────────────────────────────────────

    public interface UserActionListener {
        void onOpenPM(String username);
        void onJoinRoom(String room);
    }

    // ─── Custom cell renderer ─────────────────────────────────────────────────────

    static class StyledCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lbl.setBorder(new EmptyBorder(6, 12, 6, 8));
            
            if (!isSelected) {
                lbl.setBackground(BG_PANEL);
                lbl.setForeground(TEXT_PRIMARY);
            } else {
                lbl.setBackground(ACCENT);
                lbl.setForeground(Color.WHITE);
            }

            String text = value.toString();
            // Prefix Logic
            if (text.startsWith("💬")) {
                lbl.setText(text); // Room
            } else {
                // User with professional dot
                String indicator = isSelected ? "● " : "○ ";
                lbl.setText(indicator + text);
                if (!isSelected) lbl.setForeground(new Color(200, 210, 230));
            }
            return lbl;
        }
    }

    // ─── Custom dark scroll bar ───────────────────────────────────────────────────

    static class DarkScrollBarUI extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor       = new Color(80, 80, 120);
            trackColor       = BG_PANEL;
        }
        @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
        private JButton zeroButton() {
            JButton b = new JButton(); b.setPreferredSize(new Dimension(0,0)); return b;
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(thumbColor);
            g2.fillRoundRect(r.x+2, r.y+2, r.width-4, r.height-4, 8, 8);
            g2.dispose();
        }
    }
}
