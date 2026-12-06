package tests;

import model.*;
import storage.DataStore;
import services.*;
import security.AuthenticationService;
import security.UserRole;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

/** Dependency-free smoke tests. Run with scripts/test.sh. */
public class PlannerSmokeTest {
    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory("exam-planner-test-");
        DataStore store = new DataStore(temp.resolve("data"));
        AppData data = store.load();
        AuditService audit = new AuditService();
        NotificationService notifications = new NotificationService();
        ExamService exams = new ExamService(data, store, audit, notifications);
        PlanningService planner = new PlanningService(data, store, audit, notifications);

        String result = planner.generatePlan(LocalDate.now().plusDays(30).toString(), "10", "09:00,13:00");
        check(result.contains("Plan generated successfully"), "Plan generation should succeed.");
        check(data.exams.size() == 5, "Five seeded exams should be scheduled.");
        check(data.seatAllocations.size() == data.exams.stream().mapToInt(e -> (int) data.students.stream().filter(s -> s.courseCodes().contains(e.courseCode())).count()).sum(), "Every enrolled student in a scheduled course should receive a seat.");
        check(!data.exams.get(0).published(), "Newly generated schedule must remain unpublished.");
        verifyNoStudentClashes(data);
        verifySeatCapacity(data);
        verifyNoResourceOverlap(data);
        exams.publishSchedule();
        check(data.exams.stream().allMatch(Exam::published), "Publish action should publish all exams.");

        LocalDate future = LocalDate.now().plusDays(80);
        Exam removed = data.exams.stream().filter(e -> e.courseCode().equals("MA201")).findFirst().orElseThrow();
        exams.delete(removed.id());
        Exam created = exams.create("MA201", future.toString(), "17:00", "90");
        check(data.exams.stream().anyMatch(e -> e.id().equals(created.id())), "Create should add an exam.");
        Exam updated = exams.update(created.id(), "MA201", future.plusDays(1).toString(), "18:00", "100");
        check(updated.examDate().equals(future.plusDays(1)), "Update should modify an exam.");
        exams.delete(updated.id());
        check(data.exams.stream().noneMatch(e -> e.id().equals(updated.id())), "Delete should remove an exam.");

        boolean invalidDateRejected = false;
        try {
            exams.create("MA201", "2026-02-45", "09:00", "120");
        } catch (IllegalArgumentException expected) {
            invalidDateRejected = true;
        }
        check(invalidDateRejected, "Impossible dates must be rejected.");

        Path seatsCsv = new CsvReportService().exportSeating(data, temp.resolve("exports"));
        check(Files.exists(seatsCsv), "Seating CSV should be exportable.");
        check(!data.auditEntries.isEmpty(), "Audit log should record operations.");
        check(!data.notifications.isEmpty(), "Schedule changes should create in-app notifications.");

        AuthenticationService authentication = new AuthenticationService();
        check(authentication.authenticate(UserRole.EXAM_OFFICER, "officer", "Exam@123".toCharArray(), data).role() == UserRole.EXAM_OFFICER,
                "Officer demo login should work.");
        check(authentication.authenticate(UserRole.STUDENT, "S1001", "Student@123".toCharArray(), data).userId().equals("S1001"),
                "Student demo login should work.");
        check(authentication.authenticate(UserRole.INVIGILATOR, "I-01", "Duty@123".toCharArray(), data).userId().equals("I-01"),
                "Invigilator demo login should work.");

        Path clashTemp = Files.createTempDirectory("exam-planner-clash-test-");
        DataStore clashStore = new DataStore(clashTemp.resolve("data"));
        AppData clashData = clashStore.load();
        ExamService clashService = new ExamService(clashData, clashStore, new AuditService(), new NotificationService());
        for (Exam exam : java.util.List.copyOf(clashData.exams)) clashService.delete(exam.id());
        LocalDate clashDate = LocalDate.now().plusDays(100);
        clashService.create("CS301", clashDate.toString(), "09:00", "120");
        boolean manualClashRejected = false;
        try {
            clashService.create("CS302", clashDate.toString(), "09:00", "120");
        } catch (IllegalArgumentException expected) {
            manualClashRejected = true;
        }
        check(manualClashRejected, "Manual creation must reject a shared-student time clash.");
        System.out.println("PASS: schedule generation, student clash checks, seat capacity, resource availability, publish, CRUD, validation, exports, audit, notifications, and role logins.");
    }

    private static void verifyNoStudentClashes(AppData data) {
        for (Student student : data.students) {
            for (int i = 0; i < data.exams.size(); i++) {
                Exam a = data.exams.get(i);
                if (!student.courseCodes().contains(a.courseCode())) continue;
                for (int j = i + 1; j < data.exams.size(); j++) {
                    Exam b = data.exams.get(j);
                    if (!student.courseCodes().contains(b.courseCode())) continue;
                    if (!a.examDate().equals(b.examDate())) continue;
                    LocalTime aEnd = a.startTime().plusMinutes(a.durationMinutes());
                    LocalTime bEnd = b.startTime().plusMinutes(b.durationMinutes());
                    check(!(a.startTime().isBefore(bEnd) && b.startTime().isBefore(aEnd)),
                            "A student must not have overlapping examinations.");
                }
            }
        }
    }

    private static void verifySeatCapacity(AppData data) {
        for (Exam exam : data.exams) {
            Set<String> students = new HashSet<>();
            for (SeatAllocation a : data.seatAllocations) {
                if (!a.examId().equals(exam.id())) continue;
                check(students.add(a.studentId()), "A student should have only one seat per exam.");
                Hall hall = data.halls.stream().filter(h -> h.id().equals(a.hallId())).findFirst().orElseThrow();
                check(a.seatNumber() >= 1 && a.seatNumber() <= hall.capacity(), "Seat number must be within hall capacity.");
            }
            long expected = data.students.stream().filter(s -> s.courseCodes().contains(exam.courseCode())).count();
            check(students.size() == expected, "All enrolled students should receive a seat.");
        }
    }

    private static void verifyNoResourceOverlap(AppData data) {
        for (int i = 0; i < data.invigilatorDuties.size(); i++) {
            InvigilatorDuty a = data.invigilatorDuties.get(i);
            Exam examA = data.exams.stream().filter(e -> e.id().equals(a.examId())).findFirst().orElseThrow();
            for (int j = i + 1; j < data.invigilatorDuties.size(); j++) {
                InvigilatorDuty b = data.invigilatorDuties.get(j);
                Exam examB = data.exams.stream().filter(e -> e.id().equals(b.examId())).findFirst().orElseThrow();
                if (!a.examDate().equals(b.examDate())) continue;
                if (!overlap(a.startTime(), examA.durationMinutes(), b.startTime(), examB.durationMinutes())) continue;
                check(!a.hallId().equals(b.hallId()), "A hall cannot host overlapping exams.");
                check(!a.invigilatorId().equals(b.invigilatorId()), "An invigilator cannot cover overlapping duties.");
            }
        }
    }

    private static boolean overlap(LocalTime a, int aDuration, LocalTime b, int bDuration) {
        return a.isBefore(b.plusMinutes(bDuration)) && b.isBefore(a.plusMinutes(aDuration));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
