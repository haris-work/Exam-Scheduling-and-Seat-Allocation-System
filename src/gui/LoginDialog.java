package gui;

import model.AppData;
import security.AuthenticationService;
import security.UserRole;
import security.UserSession;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Responsive sign-in window for the three demonstration user roles. */
public class LoginDialog extends JDialog {
    private final JComboBox<UserRole> roleCombo = new JComboBox<>(UserRole.values());
    private final JTextField usernameField = new JTextField("officer", 18);
    private final JPasswordField passwordField = new JPasswordField("Exam@123", 18);
    private final JLabel messageLabel = new JLabel(" ");
    private final AppData data;
    private UserSession session;

    public LoginDialog(Frame owner, AppData data) {
        super(owner, "Sign in - Exam Planner", true);
        this.data = data;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiTheme.APP_BG);

        // Compact hero keeps the form and Sign In button visible on shorter displays.
        JPanel hero = UiTheme.banner(new BorderLayout());
        hero.setBorder(new EmptyBorder(12, 20, 12, 20));
        JPanel heroText = UiTheme.transparentPanel(new GridLayout(3, 1, 0, 2));
        JLabel eyebrow = new JLabel("FAST NATIONAL UNIVERSITY  /  EXAMINATION OFFICE");
        eyebrow.setFont(new Font("Segoe UI", Font.BOLD, 10));
        eyebrow.setForeground(new Color(185, 204, 232));
        JLabel title = new JLabel("Welcome back");
        title.setFont(new Font("Segoe UI", Font.BOLD, 23));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Sign in to manage examination schedules and allocations.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(218, 228, 243));
        heroText.add(eyebrow);
        heroText.add(title);
        heroText.add(subtitle);
        hero.add(heroText, BorderLayout.CENTER);
        root.add(hero, BorderLayout.NORTH);

        JPanel formCard = UiTheme.card(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 8, 5, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        formCard.add(fieldLabel("Account type"), c);
        c.gridx = 1; c.weightx = 1;
        UiTheme.styleComboBox(roleCombo);
        roleCombo.setMaximumRowCount(3);
        roleCombo.setPreferredSize(new Dimension(280, 34));
        roleCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBorder(new EmptyBorder(5, 8, 5, 8));
                return this;
            }
        });
        formCard.add(roleCombo, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        formCard.add(fieldLabel("User ID"), c);
        c.gridx = 1; c.weightx = 1;
        UiTheme.styleTextField(usernameField);
        usernameField.setPreferredSize(new Dimension(280, 34));
        formCard.add(usernameField, c);

        c.gridx = 0; c.gridy = 2; c.weightx = 0;
        formCard.add(fieldLabel("Password"), c);
        c.gridx = 1; c.weightx = 1;
        UiTheme.styleTextField(passwordField);
        passwordField.setPreferredSize(new Dimension(280, 34));
        formCard.add(passwordField, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        c.insets = new Insets(3, 8, 2, 8);
        messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        messageLabel.setForeground(UiTheme.RED);
        formCard.add(messageLabel, c);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(14, 20, 8, 20));
        body.add(formCard, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);

        JLabel hint = new JLabel("DEMO APPLICATION  •  Examination Officer  •  Student  •  Invigilator");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        hint.setForeground(UiTheme.MUTED);

        JButton exit = UiTheme.quietButton("Exit");
        JButton login = UiTheme.primaryButton("Sign In  →");
        exit.addActionListener(e -> dispose());
        login.addActionListener(e -> signIn());
        JPanel actions = UiTheme.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(exit);
        actions.add(login);

        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(7, 20, 12, 20));
        footer.add(hint, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        roleCombo.addActionListener(e -> updateDemoFields());
        updateDemoFields();

        setContentPane(root);
        getRootPane().setDefaultButton(login);

        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(620, Math.max(480, usable.width - 32));
        int height = Math.min(430, Math.max(340, usable.height - 32));
        setSize(width, height);
        setMinimumSize(new Dimension(Math.min(480, width), Math.min(340, height)));
        setResizable(true);
        setLocationRelativeTo(owner);
    }

    public UserSession getSession() { return session; }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    private void signIn() {
        try {
            UserRole role = (UserRole) roleCombo.getSelectedItem();
            session = new AuthenticationService().authenticate(role, usernameField.getText(), passwordField.getPassword(), data);
            dispose();
        } catch (IllegalArgumentException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    private void updateDemoFields() {
        UserRole role = (UserRole) roleCombo.getSelectedItem();
        if (role == UserRole.EXAM_OFFICER) {
            usernameField.setText("officer");
            passwordField.setText("Exam@123");
        } else if (role == UserRole.STUDENT) {
            usernameField.setText(data.students.isEmpty() ? "S1001" : data.students.get(0).id());
            passwordField.setText("Student@123");
        } else if (role == UserRole.INVIGILATOR) {
            usernameField.setText(data.invigilators.isEmpty() ? "I-01" : data.invigilators.get(0).id());
            passwordField.setText("Duty@123");
        }
    }
}
