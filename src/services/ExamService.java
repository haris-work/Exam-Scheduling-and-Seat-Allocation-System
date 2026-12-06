package services;

import model.*;
import storage.DataStore;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Business operations for the main CRUD entity: Exam. */
public class ExamService {
    private final AppData data;
    private final DataStore store;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ExamService(AppData data, DataStore store, AuditService auditService,
                       NotificationService notificationService) {
        this.data = data;
        this.store = store;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    public Exam create(String courseCode, String dateText, String timeText, String durationText) throws IOException {
        LocalDate date = parseDate(dateText);
        LocalTime time = parseTime(timeText);
        int duration = parseDuration(durationText);
        ensureExamEndsOnSameDay(time, duration);
        requireCourse(courseCode);
        if (data.exams.stream().anyMatch(e -> e.courseCode().equals(courseCode))) {
            throw new IllegalArgumentException("An exam record already exists for " + courseCode + ".");
        }
        validateNoStudentClash(null, courseCode, date, time, duration);

        List<Exam> oldExams = new ArrayList<>(data.exams);
        List<InvigilatorDuty> oldDuties = new ArrayList<>(data.invigilatorDuties);
        Exam exam = new Exam(nextExamId(), courseCode, date, time, duration, false);
        data.exams.add(exam);
        invalidateGeneratedPlan();
        notificationService.notifyScheduleChanges(data, oldExams, data.exams, oldDuties,
                data.invigilatorDuties, "A schedule change was made. Please check the updated examination plan.");
        auditService.record(data, "CREATE_EXAM", exam.id() + " / " + courseCode);
        store.save(data);
        return exam;
    }

    public Exam update(String id, String courseCode, String dateText, String timeText,
                       String durationText) throws IOException {
        LocalDate date = parseDate(dateText);
        LocalTime time = parseTime(timeText);
        int duration = parseDuration(durationText);
        ensureExamEndsOnSameDay(time, duration);
        requireCourse(courseCode);
        if (data.exams.stream().anyMatch(e -> !e.id().equals(id) && e.courseCode().equals(courseCode))) {
            throw new IllegalArgumentException("Another exam record already uses " + courseCode + ".");
        }
        validateNoStudentClash(id, courseCode, date, time, duration);
        int index = findExamIndex(id);
        Exam current = data.exams.get(index);
        List<Exam> oldExams = new ArrayList<>(data.exams);
        List<InvigilatorDuty> oldDuties = new ArrayList<>(data.invigilatorDuties);
        data.exams.set(index, new Exam(id, courseCode, date, time, duration, false));
        invalidateGeneratedPlan();
        notificationService.notifyScheduleChanges(data, oldExams, data.exams, oldDuties,
                data.invigilatorDuties, "An examination schedule was updated. Please review the new date and time.");
        auditService.record(data, "UPDATE_EXAM", id + " / " + current.courseCode() + " -> " + courseCode);
        store.save(data);
        return data.exams.get(index);
    }

    public void delete(String id) throws IOException {
        int index = findExamIndex(id);
        List<Exam> oldExams = new ArrayList<>(data.exams);
        List<InvigilatorDuty> oldDuties = new ArrayList<>(data.invigilatorDuties);
        Exam removed = data.exams.remove(index);
        invalidateGeneratedPlan();
        notificationService.notifyScheduleChanges(data, oldExams, data.exams, oldDuties,
                data.invigilatorDuties, "An examination record was removed. Please check the revised plan.");
        auditService.record(data, "DELETE_EXAM", removed.id() + " / " + removed.courseCode());
        store.save(data);
    }

    public void publishSchedule() throws IOException {
        if (data.exams.isEmpty()) throw new IllegalStateException("Add at least one examination before publishing.");
        if (data.seatAllocations.isEmpty() || data.invigilatorDuties.isEmpty()) {
            throw new IllegalStateException("Generate a complete plan before publishing the schedule.");
        }
        for (int i = 0; i < data.exams.size(); i++) data.exams.set(i, data.exams.get(i).withPublished(true));
        auditService.record(data, "PUBLISH_SCHEDULE", data.exams.size() + " examination records published");
        notificationService.notifyPublication(data);
        store.save(data);
    }

    private void invalidateGeneratedPlan() {
        data.seatAllocations.clear();
        data.invigilatorDuties.clear();
        for (int i = 0; i < data.exams.size(); i++) data.exams.set(i, data.exams.get(i).withPublished(false));
    }

    private void validateNoStudentClash(String excludedExamId, String courseCode,
                                        LocalDate date, LocalTime time, int duration) {
        List<String> newStudents = data.students.stream()
                .filter(s -> s.courseCodes().contains(courseCode)).map(Student::id).toList();
        for (Exam existing : data.exams) {
            if (excludedExamId != null && existing.id().equals(excludedExamId)) continue;
            if (!existing.examDate().equals(date)) continue;
            if (!timesOverlap(time, duration, existing.startTime(), existing.durationMinutes())) continue;
            boolean sharedStudent = data.students.stream().anyMatch(s -> newStudents.contains(s.id())
                    && s.courseCodes().contains(existing.courseCode()));
            if (sharedStudent) {
                throw new IllegalArgumentException("Student clash: " + courseCode + " overlaps with "
                        + existing.courseCode() + " for at least one enrolled student.");
            }
        }
    }

    private static boolean timesOverlap(LocalTime aStart, int aDuration, LocalTime bStart, int bDuration) {
        LocalTime aEnd = aStart.plusMinutes(aDuration);
        LocalTime bEnd = bStart.plusMinutes(bDuration);
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    private void requireCourse(String courseCode) {
        boolean exists = data.courses.stream().anyMatch(c -> c.code().equals(courseCode));
        if (!exists) throw new IllegalArgumentException("Select a valid course.");
    }

    private int findExamIndex(String id) {
        for (int i = 0; i < data.exams.size(); i++) if (data.exams.get(i).id().equals(id)) return i;
        throw new IllegalArgumentException("The selected exam record no longer exists.");
    }

    private String nextExamId() {
        int max = data.exams.stream().map(Exam::id).filter(id -> id.startsWith("EX-"))
                .map(id -> id.substring(3)).filter(s -> s.matches("\\d+"))
                .mapToInt(Integer::parseInt).max().orElse(0);
        return String.format("EX-%03d", max + 1);
    }


    private static void ensureExamEndsOnSameDay(LocalTime time, int duration) {
        if (time.plusMinutes(duration).isBefore(time)) {
            throw new IllegalArgumentException("An exam cannot continue past midnight. Choose an earlier start time.");
        }
    }

    private static LocalDate parseDate(String value) {
        try {
            LocalDate date = LocalDate.parse(value.trim());
            if (date.isBefore(LocalDate.now())) throw new IllegalArgumentException("Exam date cannot be in the past.");
            return date;
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter a valid date in yyyy-MM-dd format, for example 2026-12-15.");
        }
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter a valid 24-hour time in HH:mm format, for example 09:00.");
        }
    }

    private static int parseDuration(String value) {
        try {
            int duration = Integer.parseInt(value.trim());
            if (duration < 30 || duration > 360) throw new IllegalArgumentException("Duration must be between 30 and 360 minutes.");
            return duration;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Duration must be a whole number of minutes.");
        }
    }
}
