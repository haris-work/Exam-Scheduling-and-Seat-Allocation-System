package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;

/** Shared colors and Swing component styling for the desktop interface. */
public final class UiTheme {
    public static final Color NAVY = new Color(21, 43, 83);
    public static final Color NAVY_LIGHT = new Color(34, 63, 112);
    public static final Color BLUE = new Color(45, 105, 210);
    public static final Color BLUE_HOVER = new Color(36, 87, 178);
    public static final Color GREEN = new Color(22, 132, 94);
    public static final Color RED = new Color(190, 63, 72);
    public static final Color APP_BG = new Color(242, 245, 250);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEXT = new Color(31, 42, 58);
    public static final Color MUTED = new Color(105, 118, 137);
    public static final Color EDGE = new Color(224, 230, 239);
    public static final Color TABLE_ALT = new Color(247, 249, 252);

    private UiTheme() { }

    public static void install() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {
            // Keep the platform look and feel if Nimbus is unavailable.
        }
        UIManager.put("control", APP_BG);
        UIManager.put("info", SURFACE);
        UIManager.put("nimbusBase", NAVY);
        UIManager.put("nimbusBlueGrey", new Color(190, 201, 217));
        UIManager.put("nimbusLightBackground", SURFACE);
        UIManager.put("nimbusSelectionBackground", new Color(218, 231, 252));
        UIManager.put("text", TEXT);
        UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("TabbedPane.contentAreaColor", SURFACE);
        UIManager.put("TabbedPane.background", APP_BG);
        UIManager.put("TabbedPane.foreground", TEXT);
        UIManager.put("Table.gridColor", EDGE);
        UIManager.put("Table.selectionBackground", new Color(218, 231, 252));
        UIManager.put("Table.selectionForeground", NAVY);
        UIManager.put("TableHeader.background", NAVY);
        UIManager.put("TableHeader.foreground", Color.WHITE);
    }

    public static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(EDGE, 1, true), new EmptyBorder(11, 14, 11, 14)));
        return panel;
    }

    public static JPanel banner(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(NAVY);
        panel.setBorder(new EmptyBorder(14, 20, 14, 20));
        return panel;
    }

    public static JPanel transparentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static JLabel sectionTitle(String title, String subtitle) {
        JLabel label = new JLabel("<html><div style='font-size:15px;font-weight:700;color:#1f2a3a;'>"
                + escape(title) + "</div><div style='font-size:11px;color:#697689;margin-top:3px;'>"
                + escape(subtitle) + "</div></html>");
        label.setBorder(new EmptyBorder(0, 0, 4, 0));
        return label;
    }

    public static JButton primaryButton(String text) {
        return new StyledButton(text, BLUE, BLUE_HOVER, Color.WHITE);
    }

    public static JButton successButton(String text) {
        return new StyledButton(text, GREEN, new Color(17, 109, 77), Color.WHITE);
    }

    public static JButton dangerButton(String text) {
        return new StyledButton(text, RED, new Color(157, 48, 57), Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return new StyledButton(text, new Color(235, 240, 248), new Color(222, 231, 243), NAVY);
    }

    public static JButton quietButton(String text) {
        return new StyledButton(text, new Color(248, 250, 253), new Color(237, 242, 248), MUTED);
    }

    public static void styleTextField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setCaretColor(BLUE);
        field.setSelectionColor(new Color(205, 222, 250));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(EDGE, 1, true), new EmptyBorder(6, 9, 6, 9)));
        field.setPreferredSize(new Dimension(Math.max(130, field.getPreferredSize().width), 32));
    }

    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE);
        combo.setBorder(new LineBorder(EDGE, 1, true));
        combo.setPreferredSize(new Dimension(Math.max(150, combo.getPreferredSize().width), 32));
    }

    public static void styleTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(TEXT);
        table.setBackground(SURFACE);
        table.setSelectionBackground(new Color(218, 231, 252));
        table.setSelectionForeground(NAVY);
        table.setGridColor(EDGE);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBorder(null);

        DefaultTableCellRenderer bodyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                if (!selected) setBackground(row % 2 == 0 ? SURFACE : TABLE_ALT);
                setForeground(selected ? NAVY : TEXT);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        };
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(bodyRenderer);
        }

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setBorder(new EmptyBorder(0, 0, 0, 0));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                label.setOpaque(true);
                label.setBackground(NAVY);
                label.setForeground(Color.WHITE);
                label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                label.setBorder(new EmptyBorder(0, 10, 0, 8));
                return label;
            }
        });
    }

    public static void styleTabs(JTabbedPane tabs) {
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabs.setForeground(TEXT);
        tabs.setBackground(APP_BG);
        tabs.setOpaque(false);
        tabs.setBorder(new EmptyBorder(0, 0, 0, 0));
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(0, 3, 0, 3);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                tabAreaInsets = new Insets(0, 0, 8, 0);
                contentBorderInsets = new Insets(0, 0, 0, 0);
            }

            @Override
            protected void paintTabBackground(Graphics graphics, int placement, int index,
                                              int x, int y, int width, int height, boolean selected) { }

            @Override
            protected void paintTabBorder(Graphics graphics, int placement, int index,
                                          int x, int y, int width, int height, boolean selected) { }

            @Override
            protected void paintText(Graphics graphics, int placement, Font font, FontMetrics metrics,
                                     int index, String title, Rectangle textRect, boolean selected) { }

            @Override
            protected void paintContentBorder(Graphics graphics, int placement, int selectedIndex) { }
        });

        for (int i = 0; i < tabs.getTabCount(); i++) {
            JPanel tab = new JPanel(new BorderLayout());
            tab.setOpaque(true);
            tab.setBorder(new EmptyBorder(7, 12, 7, 12));
            JLabel label = new JLabel(tabs.getTitleAt(i));
            label.setFont(new Font("Segoe UI", Font.BOLD, 11));
            tab.add(label, BorderLayout.CENTER);
            tabs.setTabComponentAt(i, tab);
        }
        Runnable updateSelection = () -> {
            for (int i = 0; i < tabs.getTabCount(); i++) {
                Component component = tabs.getTabComponentAt(i);
                if (component instanceof JPanel tab && tab.getComponentCount() > 0
                        && tab.getComponent(0) instanceof JLabel label) {
                    boolean selected = i == tabs.getSelectedIndex();
                    tab.setBackground(selected ? BLUE : new Color(231, 236, 244));
                    label.setForeground(selected ? Color.WHITE : MUTED);
                }
            }
        };
        tabs.addChangeListener(event -> updateSelection.run());
        updateSelection.run();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class StyledButton extends JButton {
        private final Color base;
        private final Color hover;

        private StyledButton(String text, Color base, Color hover, Color foreground) {
            super(text);
            this.base = base;
            this.hover = hover;
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setForeground(foreground);
            setBackground(base);
            setBorder(new EmptyBorder(7, 14, 7, 14));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setRolloverEnabled(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getModel().isPressed() ? hover.darker()
                    : getModel().isRollover() ? hover : base;
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 11, 11);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
