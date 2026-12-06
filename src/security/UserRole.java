package security;

public enum UserRole {
    EXAM_OFFICER("Examination Officer"),
    STUDENT("Student"),
    INVIGILATOR("Invigilator");

    private final String label;
    UserRole(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
