package gui;

import model.*;
import storage.DataStore;
import services.CsvReportService;
import services.ExamService;
import services.PlanningService;
import security.UserRole;
import security.UserSession;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MainFrame extends JFrame {
    private final AppData data;
    private final DataStore store;
    private final ExamService examService;
    private final PlanningService planningService;
    private final CsvReportService reportService;
    private final UserSession session;
    private final JLabel statusLabel = new JLabel("Ready");
    private final JLabel examCountLabel = new JLabel("0");
    private final JLabel studentCountLabel = new JLabel("0");
    private final JLabel hallCountLabel = new JLabel("0");
    private final JLabel seatCountLabel = new JLabel("0");

    private final DefaultTableModel examModel = tableModel("ID", "Course", "Course Name", "Date", "Start", "Duration (min)");
    private final DefaultTableModel seatingModel = tableModel("Exam", "Course", "Date", "Time", "Student ID", "Student Name", "Hall", "Seat");
    private final DefaultTableModel dutyModel = tableModel("Exam", "Course", "Date", "Time", "Hall", "Invigilator ID", "Invigilator Name");
    private final DefaultTableModel portalModel = tableModel("Course", "Date", "Time", "Duration", "Hall", "Seat Number");
    private final DefaultTableModel studentModel = tableModel("Student ID", "Name", "Email", "Enrolled Courses");
    private final DefaultTableModel courseModel = tableModel("Course Code", "Course Name");
    private final DefaultTableModel hallModel = tableModel("Hall ID", "Hall Name", "Capacity");
    private final DefaultTableModel invigilatorModel = tableModel("Invigilator ID", "Name", "Email");
    private final DefaultTableModel auditModel = tableModel("Timestamp", "Actor", "Action", "Details");
    private final DefaultTableModel notificationModel = tableModel("Timestamp", "Recipient Type", "Recipient ID", "Message");
    private final DefaultTableModel myDutyModel = tableModel("Date", "Time", "Course", "Duration", "Hall");

    private final JComboBox<Course> courseCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(12);
    private final JTextField timeField = new JTextField("09:00", 8);
    private final JTextField durationField = new JTextField("120", 6);
    private final JTextField startDateField = new JTextField(LocalDate.now().plusDays(10).toString(), 12);
    private final JTextField daysField = new JTextField("10", 4);
    private final JTextField slotsField = new JTextField("09:00,13:00", 18);
    private final JComboBox<Student> studentCombo = new JComboBox<>();
    private String selectedExamId;

    public MainFrame(AppData data, DataStore store, ExamService examService,
                     PlanningService planningService, CsvReportService reportService, UserSession session) {
        this.data = data;
        this.store = store;
        this.examService = examService;
        this.planningService = planningService;
        this.reportService = reportService;
        this.session = session;

        setTitle("Exam Scheduling and Seat Allocation System");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        Rectangle usableBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int initialWidth = Math.min(1450, Math.max(720, usableBounds.width - 40));
        int initialHeight = Math.min(850, Math.max(480, usableBounds.height - 40));
        setMinimumSize(new Dimension(Math.min(900, initialWidth), Math.min(540, initialHeight)));
        setSize(initialWidth, initialHeight);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 9));
        root.setBackground(UiTheme.APP_BG);
        root.setBorder(new EmptyBorder(11, 14, 8, 14));
        root.add(buildHeader(), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        if (session.role() == UserRole.EXAM_OFFICER) {
            tabs.addTab("Exam Records (CRUD)", makeTabScrollable(buildExamPanel()));
            tabs.addTab("Plan & Reports", makeTabScrollable(buildPlanPanel()));
            tabs.addTab("Student Portal", makeTabScrollable(buildStudentPortal()));
            tabs.addTab("Resources", makeTabScrollable(buildResourcesPanel()));
            tabs.addTab("Audit & Notifications", makeTabScrollable(buildAuditPanel()));
        } else if (session.role() == UserRole.STUDENT) {
            tabs.addTab("My Examination Schedule", makeTabScrollable(buildStudentPortal()));
        } else {
            tabs.addTab("My Invigilator Duties", makeTabScrollable(buildInvigilatorPortal()));
        }
        UiTheme.styleTabs(tabs);
        root.add(tabs, BorderLayout.CENTER);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(UiTheme.MUTED);
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.EDGE),
                new EmptyBorder(8, 3, 2, 3)));
        root.add(statusLabel, BorderLayout.SOUTH);
        setContentPane(root);
        refreshAll();
    }

    /** Adds whole-page scrolling for short screens while table panes retain their own row scrolling. */
    private JScrollPane makeTabScrollable(JComponent content) {
        ScrollableTabContent view = new ScrollableTabContent(content);
        JScrollPane scroll = new JScrollPane(view,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setWheelScrollingEnabled(true);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        scroll.getViewport().setBackground(UiTheme.APP_BG);
        installPageWheelForwarding(view, scroll);
        return scroll;
    }

    /** Routes the wheel to an inner table first, then to the complete page at a table edge. */
    private void installPageWheelForwarding(Component component, JScrollPane pageScroll) {
        component.addMouseWheelListener(event -> {
            int rotation = event.getWheelRotation();
            if (rotation == 0) return;
            JScrollPane nested = findScrollableNestedPane(component, pageScroll, rotation);
            JScrollBar target = nested == null ? pageScroll.getVerticalScrollBar() : nested.getVerticalScrollBar();
            int units = event.getUnitsToScroll();
            if (units == 0) units = rotation * event.getScrollAmount();
            int next = target.getValue() + units * target.getUnitIncrement(rotation);
            int maximum = target.getMaximum() - target.getVisibleAmount();
            target.setValue(Math.max(target.getMinimum(), Math.min(maximum, next)));
            event.consume();
        });
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) installPageWheelForwarding(child, pageScroll);
        }
    }

    private JScrollPane findScrollableNestedPane(Component component, JScrollPane pageScroll, int rotation) {
        Component current = component;
        while (current != null && current != pageScroll) {
            if (current instanceof JScrollPane nested) {
                JScrollBar bar = nested.getVerticalScrollBar();
                int maximum = bar.getMaximum() - bar.getVisibleAmount();
                boolean canMove = rotation < 0 ? bar.getValue() > bar.getMinimum() : bar.getValue() < maximum;
                if (bar.isVisible() && canMove) return nested;
            }
            current = current.getParent();
        }
        return null;
    }

    private static final class ScrollableTabContent extends JPanel implements Scrollable {
        private ScrollableTabContent(JComponent content) {
            super(new BorderLayout());
            setOpaque(false);
            add(content, BorderLayout.CENTER);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle rect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle rect, int orientation, int direction) {
            return Math.max(24, (orientation == SwingConstants.VERTICAL ? rect.height : rect.width) - 24);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private JComponent buildHeader() {
        JPanel wrapper = UiTheme.transparentPanel(new BorderLayout(0, 12));
        JPanel banner = UiTheme.banner(new BorderLayout(18, 0));

        JPanel titleBlock = UiTheme.transparentPanel(new GridLayout(2, 1, 0, 4));
        JLabel eyebrow = new JLabel("FAST NUCES - Exam Management");
        eyebrow.setFont(new Font("Segoe UI", Font.BOLD, 10));
        eyebrow.setForeground(new Color(179, 201, 235));
        JLabel title = new JLabel("Exam Scheduling & Seat Allocation");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        titleBlock.add(eyebrow);
        titleBlock.add(title);

        JPanel accountBlock = UiTheme.transparentPanel(new GridLayout(2, 1, 0, 4));
        accountBlock.setPreferredSize(new Dimension(240, 54));
        JLabel accountName = new JLabel(session.displayName(), SwingConstants.RIGHT);
        accountName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        accountName.setForeground(Color.WHITE);
        JLabel accountRole = new JLabel(session.role().name().replace('_', ' '), SwingConstants.RIGHT);
        accountRole.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        accountRole.setForeground(new Color(190, 208, 235));
        accountBlock.add(accountName);
        accountBlock.add(accountRole);
        banner.add(titleBlock, BorderLayout.CENTER);
        banner.add(accountBlock, BorderLayout.EAST);
        wrapper.add(banner, BorderLayout.NORTH);

        if (session.role() == UserRole.EXAM_OFFICER) {
            JPanel metrics = UiTheme.transparentPanel(new GridLayout(1, 4, 12, 0));
            metrics.setPreferredSize(new Dimension(0, 112));
            metrics.setMinimumSize(new Dimension(0, 108));
            metrics.add(metricCard("EXAM RECORDS", examCountLabel, "Courses with scheduled exams"));
            metrics.add(metricCard("REGISTERED STUDENTS", studentCountLabel, "Student enrolment records"));
            metrics.add(metricCard("AVAILABLE HALLS", hallCountLabel, "Examination venues"));
            metrics.add(metricCard("SEAT ALLOCATIONS", seatCountLabel, "Seats assigned in current plan"));
            wrapper.add(metrics, BorderLayout.CENTER);
        } else {
            JLabel welcome = new JLabel(session.role() == UserRole.STUDENT
                    ? "Your published examination information is shown below."
                    : "Your assigned invigilation duties are shown below.");
            welcome.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            welcome.setForeground(UiTheme.MUTED);
            wrapper.add(welcome, BorderLayout.CENTER);
        }
        return wrapper;
    }

    private JComponent metricCard(String caption, JLabel value, String hint) {
        // Use a vertical layout with explicit row heights so multi-digit values
        // remain fully visible on Windows and high-DPI displays.
        JPanel card = UiTheme.card(new BorderLayout());
        JPanel content = UiTheme.transparentPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;

        JLabel label = new JLabel(caption);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(UiTheme.MUTED);
        label.setPreferredSize(new Dimension(180, 16));
        constraints.gridy = 0;
        constraints.weighty = 0;
        constraints.ipady = 0;
        content.add(label, constraints);

        value.setFont(new Font("Segoe UI", Font.BOLD, 27));
        value.setForeground(UiTheme.NAVY);
        value.setHorizontalAlignment(SwingConstants.LEFT);
        value.setVerticalAlignment(SwingConstants.CENTER);
        value.setPreferredSize(new Dimension(180, 42));
        constraints.gridy = 1;
        constraints.insets = new Insets(2, 0, 0, 0);
        content.add(value, constraints);

        JLabel description = new JLabel(hint);
        description.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        description.setForeground(UiTheme.MUTED);
        description.setPreferredSize(new Dimension(180, 16));
        constraints.gridy = 2;
        constraints.insets = new Insets(0, 0, 0, 0);
        content.add(description, constraints);

        card.add(content, BorderLayout.CENTER);
        card.setMinimumSize(new Dimension(150, 108));
        return card;
    }

    private JComponent buildExamPanel() {
        JPanel panel = UiTheme.transparentPanel(new BorderLayout(12, 12));
        JPanel form = UiTheme.transparentPanel(new GridLayout(1, 4, 12, 0));
        form.add(fieldGroup("Course", courseCombo));
        form.add(fieldGroup("Exam date (yyyy-MM-dd)", dateField));
        form.add(fieldGroup("Start time (HH:mm)", timeField));
        form.add(fieldGroup("Duration (30-360 minutes)", durationField));

        JPanel buttons = UiTheme.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 2));
        JButton add = UiTheme.primaryButton("+  Add Exam");
        JButton update = UiTheme.secondaryButton("Update Selected");
        JButton delete = UiTheme.dangerButton("Delete Selected");
        JButton clear = UiTheme.quietButton("Clear Form");
        add.addActionListener(e -> createExam());
        update.addActionListener(e -> updateExam());
        delete.addActionListener(e -> deleteExam());
        clear.addActionListener(e -> clearForm());
        buttons.add(add); buttons.add(update); buttons.add(delete); buttons.add(clear);

        JPanel formCard = UiTheme.card(new BorderLayout(0, 9));
        formCard.add(UiTheme.sectionTitle("Exam record details", "Create a new examination or select a row below to edit an existing record."), BorderLayout.NORTH);
        formCard.add(form, BorderLayout.CENTER);
        formCard.add(buttons, BorderLayout.SOUTH);

        JTable table = new JTable(examModel);
        configureTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) populateFormFromSelection(table.convertRowIndexToModel(table.getSelectedRow()));
        });
        JScrollPane scroll = tableScrollPane(table, 300);
        JPanel tableCard = UiTheme.card(new BorderLayout(0, 8));
        tableCard.add(UiTheme.sectionTitle("Exam records", "Select a record to load its details into the form."), BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);

        JLabel note = new JLabel("Note: Adding or editing an exam invalidates the existing plan. Generate the plan again before publishing.");
        note.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        note.setForeground(UiTheme.MUTED);
        JPanel center = UiTheme.transparentPanel(new BorderLayout(0, 8));
        center.add(tableCard, BorderLayout.CENTER);
        center.add(note, BorderLayout.SOUTH);
        panel.add(formCard, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildPlanPanel() {
        JPanel panel = UiTheme.transparentPanel(new BorderLayout(12, 12));
        JPanel controls = UiTheme.transparentPanel(new GridLayout(1, 3, 12, 0));
        controls.add(fieldGroup("Start date (yyyy-MM-dd)", startDateField));
        controls.add(fieldGroup("Planning window (days)", daysField));
        controls.add(fieldGroup("Time slots (comma separated)", slotsField));

        JPanel buttons = UiTheme.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 2));
        JButton generate = UiTheme.primaryButton("Generate Full Plan");
        JButton publish = UiTheme.successButton("Publish Schedule");
        JButton exportSeats = UiTheme.secondaryButton("Export Seating CSV");
        JButton exportDuties = UiTheme.secondaryButton("Export Duty Roster CSV");
        generate.addActionListener(e -> generatePlan());
        publish.addActionListener(e -> publishPlan());
        exportSeats.addActionListener(e -> exportSeating());
        exportDuties.addActionListener(e -> exportDuties());
        buttons.add(generate); buttons.add(publish); buttons.add(exportSeats); buttons.add(exportDuties);

        JPanel controlCard = UiTheme.card(new BorderLayout(0, 8));
        controlCard.add(UiTheme.sectionTitle("Automatic plan generation", "Choose a planning window and available time slots, then generate the full examination plan."), BorderLayout.NORTH);
        controlCard.add(controls, BorderLayout.CENTER);
        controlCard.add(buttons, BorderLayout.SOUTH);

        JTabbedPane reportTabs = new JTabbedPane();
        JTable seatingTable = new JTable(seatingModel);
        JTable dutiesTable = new JTable(dutyModel);
        configureTable(seatingTable); configureTable(dutiesTable);
        reportTabs.addTab("Hall-wise Seating", tableScrollPane(seatingTable, 280));
        reportTabs.addTab("Invigilator Duty Roster", tableScrollPane(dutiesTable, 280));
        reportTabs.setMinimumSize(new Dimension(420, 220));
        UiTheme.styleTabs(reportTabs);
        JPanel resultsCard = UiTheme.card(new BorderLayout(0, 8));
        resultsCard.add(UiTheme.sectionTitle("Generated plan", "Review seat allocations and invigilator assignments before publishing."), BorderLayout.NORTH);
        resultsCard.add(reportTabs, BorderLayout.CENTER);

        JLabel note = new JLabel("Checks include student clashes, hall capacities, hall availability, and invigilator availability.");
        note.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        note.setForeground(UiTheme.MUTED);
        JPanel center = UiTheme.transparentPanel(new BorderLayout(0, 8));
        center.add(resultsCard, BorderLayout.CENTER);
        center.add(note, BorderLayout.SOUTH);
        panel.add(controlCard, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildStudentPortal() {
        JPanel panel = UiTheme.transparentPanel(new BorderLayout(12, 12));
        JPanel top = UiTheme.card(new FlowLayout(FlowLayout.LEFT, 12, 5));
        studentCombo.setPreferredSize(new Dimension(290, 36));
        studentCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Student student) setText(student.id() + "  -  " + student.name());
                return this;
            }
        });
        JButton view = UiTheme.primaryButton(session.role() == UserRole.STUDENT ? "Load My Published Exams" : "View Published Exams");
        view.addActionListener(e -> loadStudentSchedule());
        if (session.role() == UserRole.STUDENT) {
            JLabel signedIn = new JLabel("Signed in as  " + session.userId() + "  ·  " + session.displayName());
            signedIn.setFont(new Font("Segoe UI", Font.BOLD, 12));
            signedIn.setForeground(UiTheme.TEXT);
            top.add(signedIn);
        } else {
            JLabel studentLabel = new JLabel("Student account");
            studentLabel.setForeground(UiTheme.MUTED);
            top.add(studentLabel);
            top.add(studentCombo);
        }
        top.add(view);
        JTable table = new JTable(portalModel);
        configureTable(table);
        JScrollPane scroll = tableScrollPane(table, 280);
        JPanel tableCard = UiTheme.card(new BorderLayout(0, 8));
        tableCard.add(UiTheme.sectionTitle("Published examination schedule", "Only approved examination details are visible in this portal."), BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);
        panel.add(top, BorderLayout.NORTH);
        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildInvigilatorPortal() {
        JPanel panel = UiTheme.transparentPanel(new BorderLayout(12, 12));
        JLabel heading = new JLabel("Signed in as  " + session.userId() + "  ·  " + session.displayName());
        heading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        heading.setForeground(UiTheme.TEXT);
        JPanel accountCard = UiTheme.card(new BorderLayout());
        accountCard.add(heading, BorderLayout.CENTER);
        JTable table = new JTable(myDutyModel);
        configureTable(table);
        JPanel tableCard = UiTheme.card(new BorderLayout(0, 8));
        tableCard.add(UiTheme.sectionTitle("My invigilator duties", "Examination sessions assigned to your account."), BorderLayout.NORTH);
        tableCard.add(tableScrollPane(table, 280), BorderLayout.CENTER);
        panel.add(accountCard, BorderLayout.NORTH);
        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildResourcesPanel() {
        JTabbedPane tabs = new JTabbedPane();
        JTable students = new JTable(studentModel);
        JTable courses = new JTable(courseModel);
        JTable halls = new JTable(hallModel);
        JTable invigilators = new JTable(invigilatorModel);
        configureTable(students); configureTable(courses); configureTable(halls); configureTable(invigilators);
        tabs.addTab("Students / Enrolments", tableScrollPane(students, 320));
        tabs.addTab("Courses", tableScrollPane(courses, 320));
        tabs.addTab("Halls", tableScrollPane(halls, 320));
        tabs.addTab("Invigilators", tableScrollPane(invigilators, 320));
        tabs.setMinimumSize(new Dimension(420, 240));
        UiTheme.styleTabs(tabs);
        JPanel card = UiTheme.card(new BorderLayout(0, 8));
        card.add(UiTheme.sectionTitle("University resources", "Reference data used by the examination planning process."), BorderLayout.NORTH);
        card.add(tabs, BorderLayout.CENTER);
        JPanel panel = UiTheme.transparentPanel(new BorderLayout());
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildAuditPanel() {
        JTabbedPane tabs = new JTabbedPane();
        JTable audit = new JTable(auditModel);
        JTable notifications = new JTable(notificationModel);
        configureTable(audit); configureTable(notifications);
        tabs.addTab("Audit Log", tableScrollPane(audit, 320));
        tabs.addTab("In-app Notifications", tableScrollPane(notifications, 320));
        tabs.setMinimumSize(new Dimension(420, 240));
        UiTheme.styleTabs(tabs);
        JPanel card = UiTheme.card(new BorderLayout(0, 8));
        card.add(UiTheme.sectionTitle("Activity and communication", "Review schedule changes and locally recorded notifications."), BorderLayout.NORTH);
        card.add(tabs, BorderLayout.CENTER);
        JPanel panel = UiTheme.transparentPanel(new BorderLayout());
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    /** Creates a table viewport with a useful visible area and independent row scrolling. */
    private JScrollPane tableScrollPane(JTable table, int preferredHeight) {
        table.setPreferredScrollableViewportSize(new Dimension(900, preferredHeight));
        JScrollPane scroll = new JScrollPane(table,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.EDGE));
        scroll.setMinimumSize(new Dimension(360, 150));
        scroll.setPreferredSize(new Dimension(900, preferredHeight));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);
        return scroll;
    }

    /** A compact label-above-control field used by the forms. */
    private JPanel fieldGroup(String labelText, JComponent field) {
        JPanel group = UiTheme.transparentPanel(new BorderLayout(0, 5));
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(UiTheme.MUTED);
        if (field instanceof JTextField textField) UiTheme.styleTextField(textField);
        if (field instanceof JComboBox<?> comboBox) UiTheme.styleComboBox(comboBox);
        group.add(label, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        return group;
    }

    private void createExam() {
        try {
            Course course = (Course) courseCombo.getSelectedItem();
            if (course == null) throw new IllegalArgumentException("No course is available.");
            Exam exam = examService.create(course.code(), dateField.getText(), timeField.getText(), durationField.getText());
            clearForm();
            refreshAll();
            showMessage("Created exam " + exam.id() + " for " + exam.courseCode() + ".");
        } catch (Exception ex) { showError(ex); }
    }

    private void updateExam() {
        try {
            if (selectedExamId == null) throw new IllegalArgumentException("Select an exam record from the table first.");
            Course course = (Course) courseCombo.getSelectedItem();
            if (course == null) throw new IllegalArgumentException("Select a course.");
            Exam exam = examService.update(selectedExamId, course.code(), dateField.getText(),
                    timeField.getText(), durationField.getText());
            clearForm();
            refreshAll();
            showMessage("Updated exam " + exam.id() + ".");
        } catch (Exception ex) { showError(ex); }
    }

    private void deleteExam() {
        try {
            if (selectedExamId == null) throw new IllegalArgumentException("Select an exam record from the table first.");
            int answer = JOptionPane.showConfirmDialog(this, "Delete exam " + selectedExamId + "?",
                    "Confirm deletion", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
            examService.delete(selectedExamId);
            clearForm();
            refreshAll();
            showMessage("Exam record deleted. The seating plan and duty roster must be generated again.");
        } catch (Exception ex) { showError(ex); }
    }

    private void populateFormFromSelection(int row) {
        selectedExamId = String.valueOf(examModel.getValueAt(row, 0));
        String courseCode = String.valueOf(examModel.getValueAt(row, 1));
        for (int i = 0; i < courseCombo.getItemCount(); i++) {
            if (courseCombo.getItemAt(i).code().equals(courseCode)) courseCombo.setSelectedIndex(i);
        }
        dateField.setText(String.valueOf(examModel.getValueAt(row, 3)));
        timeField.setText(String.valueOf(examModel.getValueAt(row, 4)));
        durationField.setText(String.valueOf(examModel.getValueAt(row, 5)));
    }

    private void clearForm() {
        selectedExamId = null;
        if (courseCombo.getItemCount() > 0) courseCombo.setSelectedIndex(0);
        dateField.setText("");
        timeField.setText("09:00");
        durationField.setText("120");
    }

    private void generatePlan() {
        try {
            String result = planningService.generatePlan(startDateField.getText(), daysField.getText(), slotsField.getText());
            refreshAll();
            showMessage(result);
        } catch (Exception ex) { showError(ex); }
    }

    private void publishPlan() {
        try {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Publish the current schedule? Students will be able to view their exam details.",
                    "Confirm publication", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
            examService.publishSchedule();
            refreshAll();
            showMessage("Schedule published. Student portal access is now enabled for these exams.");
        } catch (Exception ex) { showError(ex); }
    }

    private void exportSeating() {
        try {
            Path file = reportService.exportSeating(data, Path.of("exports"));
            showMessage("Seating report exported to: " + file.toAbsolutePath());
        } catch (Exception ex) { showError(ex); }
    }

    private void exportDuties() {
        try {
            Path file = reportService.exportDuties(data, Path.of("exports"));
            showMessage("Invigilator roster exported to: " + file.toAbsolutePath());
        } catch (Exception ex) { showError(ex); }
    }

    private void loadStudentSchedule() {
        Student student;
        if (session.role() == UserRole.STUDENT) {
            student = data.students.stream().filter(s -> s.id().equals(session.userId())).findFirst().orElse(null);
        } else {
            student = (Student) studentCombo.getSelectedItem();
        }
        if (student == null) { showMessage("Student account was not found."); return; }
        clear(portalModel);
        Map<String, Exam> exams = data.exams.stream().collect(Collectors.toMap(Exam::id, e -> e));
        Map<String, Hall> halls = data.halls.stream().collect(Collectors.toMap(Hall::id, h -> h));
        Map<String, Course> courses = data.courses.stream().collect(Collectors.toMap(Course::code, c -> c));
        for (SeatAllocation allocation : data.seatAllocations) {
            if (!allocation.studentId().equals(student.id())) continue;
            Exam exam = exams.get(allocation.examId());
            if (exam == null || !exam.published()) continue;
            Hall hall = halls.get(allocation.hallId());
            Course course = courses.get(exam.courseCode());
            portalModel.addRow(new Object[]{course == null ? exam.courseCode() : course.name(), exam.examDate(),
                    exam.startTime(), exam.durationMinutes() + " minutes", hall == null ? allocation.hallId() : hall.name(),
                    allocation.seatNumber()});
        }
        if (portalModel.getRowCount() == 0) showMessage("No published examination details are available for " + student.id() + ".");
        else showMessage("Loaded " + portalModel.getRowCount() + " published examination(s) for " + student.id() + ".");
    }

    private void refreshAll() {
        refreshExamRecords();
        refreshPlanTables();
        refreshResources();
        refreshAuditAndNotifications();
        refreshStudentSelector();
        refreshMyDuties();
        refreshDashboard();
    }

    private void refreshDashboard() {
        examCountLabel.setText(String.valueOf(data.exams.size()));
        studentCountLabel.setText(String.valueOf(data.students.size()));
        hallCountLabel.setText(String.valueOf(data.halls.size()));
        seatCountLabel.setText(String.valueOf(data.seatAllocations.size()));
    }

    private void refreshExamRecords() {
        clear(examModel);
        Map<String, Course> courses = data.courses.stream().collect(Collectors.toMap(Course::code, c -> c));
        for (Exam exam : data.exams) {
            Course course = courses.get(exam.courseCode());
            examModel.addRow(new Object[]{exam.id(), exam.courseCode(), course == null ? "" : course.name(),
                    exam.examDate(), exam.startTime(), exam.durationMinutes()});
        }
        courseCombo.removeAllItems();
        data.courses.forEach(courseCombo::addItem);
    }

    private void refreshPlanTables() {
        clear(seatingModel);
        clear(dutyModel);
        Map<String, Exam> exams = data.exams.stream().collect(Collectors.toMap(Exam::id, e -> e));
        Map<String, Student> students = data.students.stream().collect(Collectors.toMap(Student::id, s -> s));
        Map<String, Hall> halls = data.halls.stream().collect(Collectors.toMap(Hall::id, h -> h));
        Map<String, Invigilator> invigilators = data.invigilators.stream().collect(Collectors.toMap(Invigilator::id, i -> i));
        for (SeatAllocation allocation : data.seatAllocations) {
            Exam exam = exams.get(allocation.examId());
            Student student = students.get(allocation.studentId());
            Hall hall = halls.get(allocation.hallId());
            if (exam == null || student == null || hall == null) continue;
            seatingModel.addRow(new Object[]{exam.id(), exam.courseCode(), exam.examDate(), exam.startTime(),
                    student.id(), student.name(), hall.name(), allocation.seatNumber()});
        }
        for (InvigilatorDuty duty : data.invigilatorDuties) {
            Exam exam = exams.get(duty.examId());
            Hall hall = halls.get(duty.hallId());
            Invigilator invigilator = invigilators.get(duty.invigilatorId());
            if (exam == null || hall == null || invigilator == null) continue;
            dutyModel.addRow(new Object[]{exam.id(), exam.courseCode(), duty.examDate(), duty.startTime(),
                    hall.name(), invigilator.id(), invigilator.name()});
        }
    }

    private void refreshStudentSelector() {
        Student previous = (Student) studentCombo.getSelectedItem();
        studentCombo.removeAllItems();
        data.students.forEach(studentCombo::addItem);
        if (previous != null) {
            for (int i = 0; i < studentCombo.getItemCount(); i++) {
                if (studentCombo.getItemAt(i).id().equals(previous.id())) studentCombo.setSelectedIndex(i);
            }
        }
    }

    private void refreshMyDuties() {
        clear(myDutyModel);
        Map<String, Exam> exams = data.exams.stream().collect(Collectors.toMap(Exam::id, e -> e));
        Map<String, Hall> halls = data.halls.stream().collect(Collectors.toMap(Hall::id, h -> h));
        for (InvigilatorDuty duty : data.invigilatorDuties) {
            if (!duty.invigilatorId().equals(session.userId())) continue;
            Exam exam = exams.get(duty.examId());
            Hall hall = halls.get(duty.hallId());
            if (exam == null || hall == null) continue;
            myDutyModel.addRow(new Object[]{duty.examDate(), duty.startTime(), exam.courseCode(),
                    exam.durationMinutes() + " minutes", hall.name()});
        }
    }

    private void refreshResources() {
        clear(studentModel); clear(courseModel); clear(hallModel); clear(invigilatorModel);
        for (Student s : data.students) studentModel.addRow(new Object[]{s.id(), s.name(), s.email(), String.join(", ", s.courseCodes())});
        for (Course c : data.courses) courseModel.addRow(new Object[]{c.code(), c.name()});
        for (Hall h : data.halls) hallModel.addRow(new Object[]{h.id(), h.name(), h.capacity()});
        for (Invigilator i : data.invigilators) invigilatorModel.addRow(new Object[]{i.id(), i.name(), i.email()});
    }

    private void refreshAuditAndNotifications() {
        clear(auditModel); clear(notificationModel);
        for (AuditEntry a : data.auditEntries) auditModel.addRow(new Object[]{a.timestamp(), a.actor(), a.action(), a.details()});
        for (Notification n : data.notifications) notificationModel.addRow(new Object[]{n.timestamp(), n.recipientType(), n.recipientId(), n.message()});
    }

    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private static void clear(DefaultTableModel model) {
        model.setRowCount(0);
    }

    private static void configureTable(JTable table) {
        UiTheme.styleTable(table);
    }

    private void showMessage(String message) {
        statusLabel.setText(message);
    }

    private void showError(Exception ex) {
        String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        statusLabel.setText("Error: " + message);
        JOptionPane.showMessageDialog(this, message, "Unable to complete operation", JOptionPane.WARNING_MESSAGE);
    }
}
