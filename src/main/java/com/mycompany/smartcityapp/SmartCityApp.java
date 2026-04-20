package com.mycompany.smartcityapp;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SmartCityApp extends JFrame {
    static final String DB_URL = "jdbc:mysql://localhost:3306/SmartCityDB";
    static final String USER = "root", PASS = "albin2007";
    private DefaultTableModel model;
    private JTable table;
    private JLabel statusLabel;
    private JLabel recordCountLabel;
    private JPanel sidebarPanel;
    private int selectedRowId = -1;
    private static final Color PRIMARY        = new Color(41, 128, 185);
    private static final Color PRIMARY_DARK   = new Color(30, 90, 130);
    private static final Color ACCENT         = new Color(52, 211, 153);
    private static final Color DANGER         = new Color(239, 68, 68);
    private static final Color WARNING        = new Color(245, 158, 11);
    private static final Color BG_LIGHT       = new Color(249, 250, 251);
    private static final Color TEXT_PRIMARY   = new Color(15, 23, 42);
    private static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    private static final Color CARD_BG        = new Color(255, 255, 255);
    private static final Color BORDER_COLOR   = new Color(226, 232, 240);
    private JLabel totalComplaintsLabel;
    private JLabel resolvedLabel;
    private JLabel pendingLabel;

    public SmartCityApp() {
        setTitle("Smart City Complaint Management System");
        setSize(1600, 900);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        setBackground(BG_LIGHT);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        add(createHeader(), BorderLayout.NORTH);
        JPanel mainContent = new JPanel(new BorderLayout(15, 15));
        mainContent.setBackground(BG_LIGHT);
        mainContent.setBorder(new EmptyBorder(20, 20, 20, 20));
        mainContent.add(createSidebar(), BorderLayout.WEST);
        mainContent.add(createCenterPanel(), BorderLayout.CENTER);
        add(mainContent, BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
        ensureStatusColumnExists(); // ← auto-add status column if missing
        setVisible(true);
        testConnection();
        loadData();
    }

    // ─────────────────────────────────────────────────────────────────
    // AUTO-MIGRATE: adds status column to existing DB if not present
    // ─────────────────────────────────────────────────────────────────
    private void ensureStatusColumnExists() {
        String checkSQL = """
            SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME   = 'complaints'
              AND COLUMN_NAME  = 'status'
            """;
        String alterSQL = """
            ALTER TABLE complaints
            ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'Pending'
            """;
        try (Connection conn = connect();
             Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery(checkSQL);
            if (rs.next() && rs.getInt(1) == 0) {
                st.executeUpdate(alterSQL);
            }
        } catch (Exception e) {
            showNotification("Migration warning: " + e.getMessage(), "Warning");
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // HEADER
    // ─────────────────────────────────────────────────────────────────
    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(15, 15));
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(20, 25, 20, 25));
        JLabel title    = new JLabel("🏙️ SMART CITY DASHBOARD");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        JLabel subtitle = new JLabel("Advanced Complaint Management System");
        subtitle.setForeground(new Color(180, 210, 255));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setBackground(PRIMARY);
        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(5));
        titlePanel.add(subtitle);
        header.add(titlePanel, BorderLayout.WEST);
        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        statsPanel.setBackground(PRIMARY);
        totalComplaintsLabel = createStatLabel("Total Complaints", "0", new Color(100, 220, 255));
        resolvedLabel        = createStatLabel("Resolved",         "0", new Color(100, 255, 180));
        pendingLabel         = createStatLabel("Pending",          "0", new Color(255, 200, 100));
        statsPanel.add(totalComplaintsLabel);
        statsPanel.add(resolvedLabel);
        statsPanel.add(pendingLabel);
        recordCountLabel = new JLabel("Last Updated: --:--");
        recordCountLabel.setForeground(new Color(200, 220, 255));
        recordCountLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(PRIMARY);
        rightPanel.add(statsPanel,       BorderLayout.CENTER);
        rightPanel.add(recordCountLabel, BorderLayout.SOUTH);
        header.add(rightPanel, BorderLayout.EAST);
        return header;
    }

    private JLabel createStatLabel(String title, String value, Color color) {
        JLabel label = new JLabel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0, 0, 0, 20));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(new Color(255, 255, 255, 40));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                super.paintComponent(g);
            }
        };
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(new Color(0, 0, 0, 0));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        titleLabel.setForeground(new Color(200, 220, 255));
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        valueLabel.setForeground(color);
        valueLabel.setName("value"); // used for later text update
        content.add(titleLabel);
        content.add(valueLabel);
        label.setLayout(new BorderLayout());
        label.add(content, BorderLayout.CENTER);
        label.setPreferredSize(new Dimension(150, 80));
        label.putClientProperty("valueLabel", valueLabel); // store ref
        return label;
    }

    /** Update the numeric text inside a stat card created by createStatLabel(). */
    private void setStatValue(JLabel card, String value) {
        Object stored = card.getClientProperty("valueLabel");
        if (stored instanceof JLabel vl) vl.setText(value);
    }

    // ─────────────────────────────────────────────────────────────────
    // SIDEBAR
    // ─────────────────────────────────────────────────────────────────
    private JPanel createSidebar() {
        sidebarPanel = new JPanel();
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBackground(CARD_BG);
        sidebarPanel.setBorder(new RoundedBorder(12, BORDER_COLOR, 1));
        sidebarPanel.setPreferredSize(new Dimension(220, 0));
        JPanel titleSection = new JPanel();
        titleSection.setLayout(new BoxLayout(titleSection, BoxLayout.Y_AXIS));
        titleSection.setBackground(PRIMARY);
        titleSection.setBorder(new EmptyBorder(18, 15, 18, 15));
        JLabel actionTitle = new JLabel("⚙️ ACTIONS");
        actionTitle.setForeground(Color.WHITE);
        actionTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titleSection.add(actionTitle);
        sidebarPanel.add(titleSection);
        sidebarPanel.add(Box.createVerticalStrut(18));
        JButton refreshBtn = createModernButton("🔄 Refresh", PRIMARY,                   PRIMARY_DARK);
        JButton addBtn     = createModernButton("➕ Add",     ACCENT,                    new Color(40, 180, 140));
        JButton updateBtn  = createModernButton("✏️ Update",  WARNING,                   new Color(220, 140, 0));
        JButton deleteBtn  = createModernButton("🗑️ Delete",  DANGER,                    new Color(200, 40, 40));
        JButton searchBtn  = createModernButton("🔍 Search",  PRIMARY,                   PRIMARY_DARK);
        JButton exportBtn  = createModernButton("📊 Export",  PRIMARY,                   PRIMARY_DARK);
        for (JButton btn : new JButton[]{refreshBtn, addBtn, updateBtn, deleteBtn, searchBtn, exportBtn})
            btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebarPanel.add(refreshBtn); sidebarPanel.add(Box.createVerticalStrut(10));
        sidebarPanel.add(addBtn);     sidebarPanel.add(Box.createVerticalStrut(10));
        sidebarPanel.add(updateBtn);  sidebarPanel.add(Box.createVerticalStrut(10));
        sidebarPanel.add(deleteBtn);  sidebarPanel.add(Box.createVerticalStrut(10));
        sidebarPanel.add(searchBtn);  sidebarPanel.add(Box.createVerticalStrut(10));
        sidebarPanel.add(exportBtn);
        sidebarPanel.add(Box.createVerticalGlue());
        refreshBtn.addActionListener(e -> { loadData(); showNotification("Data refreshed!", "Success"); });
        addBtn    .addActionListener(e -> showAddForm());
        updateBtn .addActionListener(e -> showUpdateForm());
        deleteBtn .addActionListener(e -> deleteSelected());
        searchBtn .addActionListener(e -> showAdvancedSearchDialog());
        exportBtn .addActionListener(e -> showNotification("Export feature coming soon!", "Info"));
        return sidebarPanel;
    }

    // ─────────────────────────────────────────────────────────────────
    // CENTER PANEL
    // ─────────────────────────────────────────────────────────────────
    private JPanel createCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setBackground(BG_LIGHT);
        center.add(createFilterBar(),  BorderLayout.NORTH);
        center.add(createTablePanel(), BorderLayout.CENTER);
        return center;
    }

    private JPanel createFilterBar() {
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        filterBar.setBackground(CARD_BG);
        filterBar.setBorder(new RoundedBorder(10, BORDER_COLOR, 1));
        JLabel filterLabel = new JLabel("Quick Filter:");
        filterLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        filterLabel.setForeground(TEXT_PRIMARY);
        JComboBox<String> statusCombo = new JComboBox<>(
                new String[]{"All", "Pending", "Resolved", "In Progress"});
        statusCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusCombo.setPreferredSize(new Dimension(150, 35));
        JComboBox<String> sortCombo = new JComboBox<>(
                new String[]{"Latest First", "Oldest First", "By Name", "By ID"});
        sortCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sortCombo.setPreferredSize(new Dimension(150, 35));

        // ── wire up quick-filter ──────────────────────────────────────
        statusCombo.addActionListener(e -> {
            String selected = (String) statusCombo.getSelectedItem();
            loadDataFiltered("All".equals(selected) ? null : selected,
                             (String) sortCombo.getSelectedItem());
        });
        sortCombo.addActionListener(e -> {
            String selected = (String) statusCombo.getSelectedItem();
            loadDataFiltered("All".equals(selected) ? null : selected,
                             (String) sortCombo.getSelectedItem());
        });

        filterBar.add(filterLabel);
        filterBar.add(statusCombo);
        filterBar.add(new JLabel("Sort By:"));
        filterBar.add(sortCombo);
        return filterBar;
    }

    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(CARD_BG);
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        model = new DefaultTableModel(
            new String[]{"ID","Citizen ID","Name","Address","Phone","Complaint","Date","Status"}, 0
        ) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(40);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setSelectionBackground(new Color(200, 220, 255));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER_COLOR);
        table.setShowGrid(true);
        table.setIntercellSpacing(new Dimension(1, 1));
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(PRIMARY);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(0, 45));
        TableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                comp.setBackground(PRIMARY);
                comp.setForeground(Color.WHITE);
                ((JLabel) comp).setHorizontalAlignment(JLabel.LEFT);
                return comp;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++)
            table.getColumnModel().getColumn(i).setHeaderRenderer(headerRenderer);
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusCellRenderer());
        int[] widths = {50, 80, 100, 140, 100, 200, 100, 90};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) selectedRowId = (int) model.getValueAt(row, 0);
        });
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBackground(CARD_BG);
        scrollPane.getViewport().setBackground(CARD_BG);
        scrollPane.setBorder(new LineBorder(BORDER_COLOR, 1));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    // ─────────────────────────────────────────────────────────────────
    // STATUS CELL RENDERER
    // ─────────────────────────────────────────────────────────────────
    static class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, col);
            String status = value != null ? value.toString() : "";
            label.setText("● " + status);
            label.setFont(new Font("Segoe UI", Font.BOLD, 12));
            if (!isSelected) {
                switch (status) {
                    case "Resolved"    -> label.setForeground(new Color(34, 197, 94));
                    case "In Progress" -> label.setForeground(new Color(245, 158, 11));
                    case "Pending"     -> label.setForeground(new Color(59, 130, 246));
                    default            -> label.setForeground(TEXT_SECONDARY);
                }
            }
            return label;
        }
        private static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    }

    // ─────────────────────────────────────────────────────────────────
    // FOOTER
    // ─────────────────────────────────────────────────────────────────
    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setBackground(BG_LIGHT);
        footer.setBorder(new EmptyBorder(12, 20, 12, 20));
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusPanel.setBackground(BG_LIGHT);
        JLabel statusText = new JLabel("Database Status:");
        statusText.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusText.setForeground(TEXT_SECONDARY);
        statusLabel = new JLabel("● Disconnected");
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        statusLabel.setForeground(DANGER);
        statusPanel.add(statusText);
        statusPanel.add(statusLabel);
        footer.add(statusPanel, BorderLayout.WEST);
        JLabel infoLabel = new JLabel("©️ 2024 Smart City Management | v2.1 Enhanced");
        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        infoLabel.setForeground(TEXT_SECONDARY);
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        infoPanel.setBackground(BG_LIGHT);
        infoPanel.add(infoLabel);
        footer.add(infoPanel, BorderLayout.EAST);
        return footer;
    }

    // ─────────────────────────────────────────────────────────────────
    // MODERN BUTTON
    // ─────────────────────────────────────────────────────────────────
    private JButton createModernButton(String text, Color bgColor, Color hoverColor) {
        JButton button = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isArmed() || getModel().isPressed())       g2.setColor(hoverColor);
                else if (getModel().isRollover())                         g2.setColor(new Color(
                        Math.min(hoverColor.getRed()   + 20, 255),
                        Math.min(hoverColor.getGreen() + 20, 255),
                        Math.min(hoverColor.getBlue()  + 20, 255)));
                else                                                       g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                super.paintComponent(g);
            }
        };
        button.setFont(new Font("Segoe UI", Font.BOLD, 11));
        button.setForeground(Color.WHITE);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(10, 15, 10, 15));
        button.setMaximumSize(new Dimension(200, 45));
        button.setPreferredSize(new Dimension(200, 45));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { button.repaint(); }
            @Override public void mouseExited (MouseEvent e) { button.repaint(); }
        });
        return button;
    }

    // ─────────────────────────────────────────────────────────────────
    // ADD FORM
    // ─────────────────────────────────────────────────────────────────
    private void showAddForm() {
        JDialog dialog = new JDialog(this, "Add New Complaint", true);
        dialog.setSize(550, 500);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(PRIMARY);
        headerPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JLabel dialogTitle = new JLabel("📝 Add New Complaint");
        dialogTitle.setForeground(Color.WHITE);
        dialogTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        headerPanel.add(dialogTitle);
        dialog.add(headerPanel, BorderLayout.NORTH);
        JPanel formPanel = new JPanel(new GridLayout(7, 2, 15, 15));
        formPanel.setBorder(new EmptyBorder(25, 25, 25, 25));
        formPanel.setBackground(Color.WHITE);
        JTextField idF    = createTextField();
        JTextField nameF  = createTextField();
        JTextField addrF  = createTextField();
        JTextField phoneF = createTextField();
        JTextField compF  = createTextField();
        JTextField dateF  = createTextField();
        JComboBox<String> statusCombo = new JComboBox<>(
                new String[]{"Pending", "In Progress", "Resolved"});
        statusCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        formPanel.add(createLabel("Citizen ID:"));      formPanel.add(idF);
        formPanel.add(createLabel("Name:"));            formPanel.add(nameF);
        formPanel.add(createLabel("Address:"));         formPanel.add(addrF);
        formPanel.add(createLabel("Phone:"));           formPanel.add(phoneF);
        formPanel.add(createLabel("Complaint:"));       formPanel.add(compF);
        formPanel.add(createLabel("Date (YYYY-MM-DD):")); formPanel.add(dateF);
        formPanel.add(createLabel("Status:"));          formPanel.add(statusCombo);
        dialog.add(formPanel, BorderLayout.CENTER);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        buttonPanel.setBackground(BG_LIGHT);
        JButton submitBtn = createModernButton("✓ Submit", ACCENT,                    new Color(40, 200, 140));
        JButton cancelBtn = createModernButton("✕ Cancel", new Color(200,200,200), new Color(150,150,150));
        submitBtn.addActionListener(e -> {
            if (validateInputs(idF.getText(), nameF.getText(), phoneF.getText(), dateF.getText())) {
                addData(idF.getText(), nameF.getText(), addrF.getText(),
                        phoneF.getText(), compF.getText(), dateF.getText(),
                        (String) statusCombo.getSelectedItem()); // ← status passed correctly
                loadData();
                dialog.dispose();
                showNotification("Complaint added successfully!", "Success");
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());
        buttonPanel.add(submitBtn);
        buttonPanel.add(cancelBtn);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    // ─────────────────────────────────────────────────────────────────
    // UPDATE FORM
    // ─────────────────────────────────────────────────────────────────
    private void showUpdateForm() {
        if (selectedRowId < 0) { showNotification("Please select a complaint to update!", "Warning"); return; }
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) return;
        JDialog dialog = new JDialog(this, "Update Complaint", true);
        dialog.setSize(550, 500);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(WARNING);
        headerPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JLabel dialogTitle = new JLabel("✏️ Update Complaint");
        dialogTitle.setForeground(Color.WHITE);
        dialogTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        headerPanel.add(dialogTitle);
        dialog.add(headerPanel, BorderLayout.NORTH);
        JPanel formPanel = new JPanel(new GridLayout(7, 2, 15, 15));
        formPanel.setBorder(new EmptyBorder(25, 25, 25, 25));
        formPanel.setBackground(Color.WHITE);
        JTextField idF    = createTextField();
        JTextField nameF  = createTextField();
        JTextField addrF  = createTextField();
        JTextField phoneF = createTextField();
        JTextField compF  = createTextField();
        JTextField dateF  = createTextField();
        idF   .setText((String) model.getValueAt(selectedRow, 1));
        nameF .setText((String) model.getValueAt(selectedRow, 2));
        addrF .setText((String) model.getValueAt(selectedRow, 3));
        phoneF.setText((String) model.getValueAt(selectedRow, 4));
        compF .setText((String) model.getValueAt(selectedRow, 5));
        dateF .setText(model.getValueAt(selectedRow, 6).toString());
        JComboBox<String> statusCombo = new JComboBox<>(
                new String[]{"Pending", "In Progress", "Resolved"});
        statusCombo.setSelectedItem(model.getValueAt(selectedRow, 7).toString()); // ← pre-fill real status
        statusCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        formPanel.add(createLabel("Citizen ID:"));        formPanel.add(idF);
        formPanel.add(createLabel("Name:"));              formPanel.add(nameF);
        formPanel.add(createLabel("Address:"));           formPanel.add(addrF);
        formPanel.add(createLabel("Phone:"));             formPanel.add(phoneF);
        formPanel.add(createLabel("Complaint:"));         formPanel.add(compF);
        formPanel.add(createLabel("Date (YYYY-MM-DD):")); formPanel.add(dateF);
        formPanel.add(createLabel("Status:"));            formPanel.add(statusCombo);
        dialog.add(formPanel, BorderLayout.CENTER);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        buttonPanel.setBackground(BG_LIGHT);
        JButton submitBtn = createModernButton("✓ Update", WARNING,                   new Color(200,140,0));
        JButton cancelBtn = createModernButton("✕ Cancel", new Color(200,200,200), new Color(150,150,150));
        submitBtn.addActionListener(e -> {
            if (validateInputs(idF.getText(), nameF.getText(), phoneF.getText(), dateF.getText())) {
                updateData(selectedRowId, idF.getText(), nameF.getText(), addrF.getText(),
                        phoneF.getText(), compF.getText(), dateF.getText(),
                        (String) statusCombo.getSelectedItem()); // ← status saved correctly
                loadData();
                dialog.dispose();
                showNotification("Complaint updated successfully!", "Success");
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());
        buttonPanel.add(submitBtn);
        buttonPanel.add(cancelBtn);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    // ─────────────────────────────────────────────────────────────────
    // ADVANCED SEARCH DIALOG
    // ─────────────────────────────────────────────────────────────────
    private void showAdvancedSearchDialog() {
        JDialog dialog = new JDialog(this, "Advanced Search", true);
        dialog.setSize(600, 400);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.setResizable(false);
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(PRIMARY);
        headerPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        JLabel dialogTitle = new JLabel("🔍 Advanced Search");
        dialogTitle.setForeground(Color.WHITE);
        dialogTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        headerPanel.add(dialogTitle);
        dialog.add(headerPanel, BorderLayout.NORTH);
        JPanel searchPanel = new JPanel(new GridLayout(5, 2, 15, 15));
        searchPanel.setBorder(new EmptyBorder(25, 25, 25, 25));
        searchPanel.setBackground(Color.WHITE);
        JTextField nameF      = createTextField();
        JTextField citizenIdF = createTextField();
        JTextField phoneF     = createTextField();
        JComboBox<String> statusCombo = new JComboBox<>(
                new String[]{"All", "Pending", "In Progress", "Resolved"});
        statusCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JCheckBox exactMatchCB = new JCheckBox("Exact Match");
        exactMatchCB.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        searchPanel.add(createLabel("Name:"));       searchPanel.add(nameF);
        searchPanel.add(createLabel("Citizen ID:")); searchPanel.add(citizenIdF);
        searchPanel.add(createLabel("Phone:"));      searchPanel.add(phoneF);
        searchPanel.add(createLabel("Status:"));     searchPanel.add(statusCombo);
        searchPanel.add(new JLabel());               searchPanel.add(exactMatchCB);
        dialog.add(searchPanel, BorderLayout.CENTER);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        buttonPanel.setBackground(BG_LIGHT);
        JButton searchBtn = createModernButton("🔍 Search", PRIMARY,                   PRIMARY_DARK);
        JButton clearBtn  = createModernButton("Clear",     new Color(200,200,200), new Color(150,150,150));
        JButton closeBtn  = createModernButton("Close",     new Color(200,200,200), new Color(150,150,150));
        searchBtn.addActionListener(e -> {
            performAdvancedSearch(nameF.getText(), citizenIdF.getText(), phoneF.getText(),
                    (String) statusCombo.getSelectedItem(), exactMatchCB.isSelected());
            dialog.dispose();
        });
        clearBtn.addActionListener(e -> {
            nameF.setText(""); citizenIdF.setText(""); phoneF.setText("");
            statusCombo.setSelectedIndex(0); exactMatchCB.setSelected(false);
        });
        closeBtn.addActionListener(e -> dialog.dispose());
        buttonPanel.add(searchBtn); buttonPanel.add(clearBtn); buttonPanel.add(closeBtn);
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    // ─────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────
    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(TEXT_PRIMARY);
        return label;
    }
    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setBorder(new RoundedBorder(6, BORDER_COLOR, 1));
        field.setMargin(new Insets(8, 10, 8, 10));
        return field;
    }
    private boolean validateInputs(String id, String name, String phone, String date) {
        if (id.isEmpty() || name.isEmpty() || phone.isEmpty() || date.isEmpty()) {
            showNotification("All fields are required!", "Error"); return false;
        }
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            showNotification("Invalid date format! Use YYYY-MM-DD", "Error"); return false;
        }
        if (!phone.matches("\\d{10}")) {
            showNotification("Phone must be 10 digits!", "Error"); return false;
        }
        return true;
    }
    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) { showNotification("Please select a complaint to delete!", "Warning"); return; }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete this complaint?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            deleteData((int) model.getValueAt(row, 0));
            loadData();
            showNotification("Complaint deleted successfully!", "Success");
        }
    }
    private void showNotification(String message, String type) {
        int icon = JOptionPane.INFORMATION_MESSAGE;
        if ("Error"  .equals(type)) icon = JOptionPane.ERROR_MESSAGE;
        if ("Warning".equals(type)) icon = JOptionPane.WARNING_MESSAGE;
        JOptionPane.showMessageDialog(this, message, type, icon);
    }

    // ─────────────────────────────────────────────────────────────────
    // DATABASE OPERATIONS — ALL FIXED
    // ─────────────────────────────────────────────────────────────────
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL, USER, PASS);
    }

    /** Load all rows; reads real status from DB. */
    private void loadData() {
        loadDataFiltered(null, "Latest First");
    }

    /** Load with optional status filter and sort order. */
    private void loadDataFiltered(String statusFilter, String sortOrder) {
        model.setRowCount(0);
        StringBuilder sql = new StringBuilder("SELECT * FROM complaints WHERE 1=1");
        if (statusFilter != null && !statusFilter.isBlank())
            sql.append(" AND status = ?");
        switch (sortOrder == null ? "" : sortOrder) {
            case "Oldest First" -> sql.append(" ORDER BY date ASC");
            case "By Name"      -> sql.append(" ORDER BY name ASC");
            case "By ID"        -> sql.append(" ORDER BY id ASC");
            default             -> sql.append(" ORDER BY date DESC, id DESC"); // Latest First
        }
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int paramIdx = 1;
            if (statusFilter != null && !statusFilter.isBlank())
                ps.setString(paramIdx++, statusFilter);
            ResultSet rs = ps.executeQuery();
            int total = 0, resolved = 0, pending = 0, inProgress = 0;
            while (rs.next()) {
                String status = rs.getString("status");
                if (status == null) status = "Pending";
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("citizen_id"),
                    rs.getString("name"),
                    rs.getString("address"),
                    rs.getString("phone"),
                    rs.getString("complaint"),
                    rs.getDate("date"),
                    status   // ← real value from DB, not hardcoded
                });
                total++;
                switch (status) {
                    case "Resolved"    -> resolved++;
                    case "In Progress" -> inProgress++;
                    default            -> pending++;
                }
            }
            updateStats(total, resolved, pending, inProgress);
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm:ss");
            recordCountLabel.setText("Last Updated: " + LocalDateTime.now().format(fmt));
        } catch (Exception e) {
            showNotification("Error loading data: " + e.getMessage(), "Error");
        }
    }

    /** Update header stat cards with real counts from DB. */
    private void updateStats(int total, int resolved, int pending, int inProgress) {
        setStatValue(totalComplaintsLabel, String.valueOf(total));
        setStatValue(resolvedLabel,        String.valueOf(resolved));
        setStatValue(pendingLabel,         String.valueOf(pending + inProgress));
    }

    /** INSERT — now includes status column. */
    private void addData(String cid, String name, String addr,
                         String phone, String comp, String date, String status) {
        String sql = "INSERT INTO complaints (citizen_id,name,address,phone,complaint,date,status) "
                   + "VALUES (?,?,?,?,?,?,?)";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cid);
            ps.setString(2, name);
            ps.setString(3, addr);
            ps.setString(4, phone);
            ps.setString(5, comp);
            ps.setDate  (6, Date.valueOf(date));
            ps.setString(7, status); // ← status saved
            ps.executeUpdate();
        } catch (Exception e) {
            showNotification("Error adding data: " + e.getMessage(), "Error");
        }
    }

    /** UPDATE — now includes status column. */
    private void updateData(int id, String cid, String name, String addr,
                            String phone, String comp, String date, String status) {
        String sql = "UPDATE complaints SET citizen_id=?,name=?,address=?,phone=?,"
                   + "complaint=?,date=?,status=? WHERE id=?";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cid);
            ps.setString(2, name);
            ps.setString(3, addr);
            ps.setString(4, phone);
            ps.setString(5, comp);
            ps.setDate  (6, Date.valueOf(date));
            ps.setString(7, status); // ← status updated
            ps.setInt   (8, id);
            ps.executeUpdate();
        } catch (Exception e) {
            showNotification("Error updating data: " + e.getMessage(), "Error");
        }
    }

    private void deleteData(int id) {
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM complaints WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            showNotification("Error deleting: " + e.getMessage(), "Error");
        }
    }

    /** Advanced search — parameterized (no SQL injection), reads real status. */
    private void performAdvancedSearch(String name, String citizenId,
                                       String phone, String status, boolean exactMatch) {
        model.setRowCount(0);
        StringBuilder sql = new StringBuilder("SELECT * FROM complaints WHERE 1=1");
        if (!name.isBlank())
            sql.append(exactMatch ? " AND name = ?" : " AND name LIKE ?");
        if (!citizenId.isBlank()) sql.append(" AND citizen_id LIKE ?");
        if (!phone.isBlank())     sql.append(" AND phone LIKE ?");
        if (!"All".equals(status)) sql.append(" AND status = ?");
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (!name.isBlank())      ps.setString(idx++, exactMatch ? name : "%" + name + "%");
            if (!citizenId.isBlank()) ps.setString(idx++, "%" + citizenId + "%");
            if (!phone.isBlank())     ps.setString(idx++, "%" + phone + "%");
            if (!"All".equals(status)) ps.setString(idx++, status);
            ResultSet rs = ps.executeQuery();
            int count = 0;
            while (rs.next()) {
                String dbStatus = rs.getString("status");
                if (dbStatus == null) dbStatus = "Pending";
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("citizen_id"),
                    rs.getString("name"),
                    rs.getString("address"),
                    rs.getString("phone"),
                    rs.getString("complaint"),
                    rs.getDate("date"),
                    dbStatus  // ← real status, not hardcoded
                });
                count++;
            }
            if (count == 0) showNotification("No complaints found!", "Info");
            else            showNotification("Found " + count + " complaints!", "Info");
        } catch (Exception e) {
            showNotification("Search error: " + e.getMessage(), "Error");
        }
    }

    private void testConnection() {
        try (var conn = connect()) {
            statusLabel.setText("● Connected");
            statusLabel.setForeground(ACCENT);
        } catch (Exception e) {
            statusLabel.setText("● Disconnected");
            statusLabel.setForeground(DANGER);
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // ROUNDED BORDER
    // ─────────────────────────────────────────────────────────────────
    static class RoundedBorder extends AbstractBorder {
        private final int radius, thickness;
        private final Color color;
        public RoundedBorder(int radius, Color color, int thickness) {
            this.radius = radius; this.color = color; this.thickness = thickness;
        }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            g2.drawRoundRect(x, y, w - 1, h - 1, radius, radius);
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(8, 8, 8, 8); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SmartCityApp::new);
    }
}