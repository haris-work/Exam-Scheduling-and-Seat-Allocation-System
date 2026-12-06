package model;

import java.util.ArrayList;
import java.util.List;

public class AppData {
    public final List<Student> students = new ArrayList<>();
    public final List<Course> courses = new ArrayList<>();
    public final List<Hall> halls = new ArrayList<>();
    public final List<Invigilator> invigilators = new ArrayList<>();
    public final List<Exam> exams = new ArrayList<>();
    public final List<SeatAllocation> seatAllocations = new ArrayList<>();
    public final List<InvigilatorDuty> invigilatorDuties = new ArrayList<>();
    public final List<AuditEntry> auditEntries = new ArrayList<>();
    public final List<Notification> notifications = new ArrayList<>();
}
