package services;

import model.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Stores in-application messages for affected students and invigilators. */
public class NotificationService {
    public void notifyScheduleChanges(
            AppData data,
            List<Exam> oldExams,
            List<Exam> newExams,
            List<InvigilatorDuty> oldDuties,
            List<InvigilatorDuty> newDuties,
            String reason) {

        Map<String, Exam> oldById = oldExams.stream().collect(Collectors.toMap(Exam::id, Function.identity()));
        Map<String, Exam> newById = newExams.stream().collect(Collectors.toMap(Exam::id, Function.identity()));
        Set<String> changedIds = new HashSet<>();
        for (Exam oldExam : oldExams) {
            Exam replacement = newById.get(oldExam.id());
            if (replacement == null || !sameSchedule(oldExam, replacement)) changedIds.add(oldExam.id());
        }
        for (Exam newExam : newExams) {
            if (!oldById.containsKey(newExam.id())) changedIds.add(newExam.id());
        }
        Set<String> dutyExamIds = new HashSet<>();
        oldDuties.forEach(d -> dutyExamIds.add(d.examId()));
        newDuties.forEach(d -> dutyExamIds.add(d.examId()));
        for (String examId : dutyExamIds) {
            List<String> before = oldDuties.stream().filter(d -> d.examId().equals(examId))
                    .map(d -> d.hallId() + ":" + d.invigilatorId() + ":" + d.examDate() + ":" + d.startTime())
                    .sorted().toList();
            List<String> after = newDuties.stream().filter(d -> d.examId().equals(examId))
                    .map(d -> d.hallId() + ":" + d.invigilatorId() + ":" + d.examDate() + ":" + d.startTime())
                    .sorted().toList();
            if (!before.equals(after)) changedIds.add(examId);
        }
        if (changedIds.isEmpty()) return;

        Set<String> studentIds = new HashSet<>();
        Set<String> invigilatorIds = new HashSet<>();
        for (String examId : changedIds) {
            Exam oldExam = oldById.get(examId);
            Exam newExam = newById.get(examId);
            if (oldExam != null) addStudentsForCourse(data, oldExam.courseCode(), studentIds);
            if (newExam != null) addStudentsForCourse(data, newExam.courseCode(), studentIds);
        }
        oldDuties.stream().filter(d -> changedIds.contains(d.examId()))
                .forEach(d -> invigilatorIds.add(d.invigilatorId()));
        newDuties.stream().filter(d -> changedIds.contains(d.examId()))
                .forEach(d -> invigilatorIds.add(d.invigilatorId()));

        LocalDateTime now = LocalDateTime.now();
        for (String studentId : studentIds) {
            data.notifications.add(0, new Notification(now, "STUDENT", studentId, reason));
        }
        for (String invigilatorId : invigilatorIds) {
            data.notifications.add(0, new Notification(now, "INVIGILATOR", invigilatorId, reason));
        }
        trim(data.notifications);
    }

    public void notifyPublication(AppData data) {
        LocalDateTime now = LocalDateTime.now();
        for (Exam exam : data.exams) {
            String message = "Published: " + exam.courseCode() + " on " + exam.examDate() + " at " + exam.startTime();
            addStudentNotifications(data, exam.courseCode(), now, message);
        }
        for (InvigilatorDuty duty : data.invigilatorDuties) {
            data.notifications.add(0, new Notification(now, "INVIGILATOR", duty.invigilatorId(),
                    "Published duty roster for " + duty.examDate() + " at " + duty.startTime()));
        }
        trim(data.notifications);
    }

    private static void addStudentsForCourse(AppData data, String courseCode, Set<String> target) {
        data.students.stream().filter(s -> s.courseCodes().contains(courseCode)).forEach(s -> target.add(s.id()));
    }

    private static void addStudentNotifications(AppData data, String courseCode, LocalDateTime time, String message) {
        data.students.stream().filter(s -> s.courseCodes().contains(courseCode))
                .forEach(s -> data.notifications.add(0, new Notification(time, "STUDENT", s.id(), message)));
    }

    private static boolean sameSchedule(Exam a, Exam b) {
        return a.courseCode().equals(b.courseCode())
                && a.examDate().equals(b.examDate())
                && a.startTime().equals(b.startTime())
                && a.durationMinutes() == b.durationMinutes();
    }

    private static void trim(List<Notification> notifications) {
        while (notifications.size() > 1500) notifications.remove(notifications.size() - 1);
    }
}
