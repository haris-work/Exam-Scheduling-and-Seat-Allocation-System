package security;

import model.AppData;
import model.Invigilator;
import model.Student;

/** Demo authentication for the classroom prototype. Replace with managed credentials for production. */
public class AuthenticationService {
    public UserSession authenticate(UserRole role, String username, char[] password, AppData data) {
        String enteredPassword = new String(password);
        String normalizedId = username == null ? "" : username.trim();
        if (role == UserRole.EXAM_OFFICER) {
            if (normalizedId.equalsIgnoreCase("officer") && enteredPassword.equals("Exam@123")) {
                return new UserSession(role, "officer", "Examination Officer");
            }
        } else if (role == UserRole.STUDENT) {
            Student student = data.students.stream().filter(s -> s.id().equalsIgnoreCase(normalizedId)).findFirst().orElse(null);
            if (student != null && enteredPassword.equals("Student@123")) {
                return new UserSession(role, student.id(), student.name());
            }
        } else if (role == UserRole.INVIGILATOR) {
            Invigilator invigilator = data.invigilators.stream()
                    .filter(i -> i.id().equalsIgnoreCase(normalizedId)).findFirst().orElse(null);
            if (invigilator != null && enteredPassword.equals("Duty@123")) {
                return new UserSession(role, invigilator.id(), invigilator.name());
            }
        }
        throw new IllegalArgumentException("Login failed. Check the selected role, username, and demo password.");
    }
}
