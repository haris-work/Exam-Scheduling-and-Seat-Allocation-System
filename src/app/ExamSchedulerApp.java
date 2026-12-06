package app;

import model.AppData;
import storage.DataStore;
import services.*;
import security.UserSession;
import gui.LoginDialog;
import gui.MainFrame;
import gui.UiTheme;

import javax.swing.SwingUtilities;
import java.nio.file.Path;

public class ExamSchedulerApp {
    public static void main(String[] args) {
        try {
            UiTheme.install();
            Path dataDirectory = Path.of(System.getProperty("examplanner.dataDir", "data"));
            DataStore store = new DataStore(dataDirectory);
            AppData data = store.load();
            AuditService auditService = new AuditService();
            NotificationService notificationService = new NotificationService();
            ExamService examService = new ExamService(data, store, auditService, notificationService);
            PlanningService planningService = new PlanningService(data, store, auditService, notificationService);
            CsvReportService reportService = new CsvReportService();

            SwingUtilities.invokeLater(() -> {
                LoginDialog loginDialog = new LoginDialog(null, data);
                loginDialog.setVisible(true);
                UserSession session = loginDialog.getSession();
                if (session != null) {
                    new MainFrame(data, store, examService, planningService, reportService, session).setVisible(true);
                }
            });
        } catch (Exception ex) {
            ex.printStackTrace();
            javax.swing.JOptionPane.showMessageDialog(null,
                    "The application could not start: " + ex.getMessage(),
                    "Exam Planner - Startup Error", javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }
}
