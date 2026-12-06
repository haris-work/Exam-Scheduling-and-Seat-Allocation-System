package services;

import model.*;
import storage.DataStore;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/** Creates a complete clash-free timetable, hall seating plan, and invigilator roster. */
public class PlanningService {
    private final AppData data;
    private final DataStore store;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final HallSelectionStrategy hallSelectionStrategy;

    public PlanningService(AppData data, DataStore store, AuditService auditService,
                           NotificationService notificationService) {
        this(data, store, auditService, notificationService, new LargestFirstHallSelectionStrategy());
    }

    public PlanningService(AppData data, DataStore store, AuditService auditService,
                           NotificationService notificationService, HallSelectionStrategy hallSelectionStrategy) {
        this.data = data;
        this.store = store;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.hallSelectionStrategy = hallSelectionStrategy;
    }

    public String generatePlan(String startDateText, String daysText, String slotText) throws IOException {
        LocalDate startDate;
        int days;
        try {
            startDate = LocalDate.parse(startDateText.trim());
            if (startDate.isBefore(LocalDate.now())) throw new IllegalArgumentException("Start date cannot be in the past.");
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter the start date as yyyy-MM-dd.");
        }
        try {
            days = Integer.parseInt(daysText.trim());
            if (days < 1 || days > 90) throw new IllegalArgumentException("The planning window must be from 1 to 90 days.");
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Number of days must be a whole number from 1 to 90.");
        }
        List<LocalTime> slots = parseSlots(slotText);
        if (data.exams.isEmpty()) throw new IllegalStateException("There are no exam records to schedule.");
        if (data.halls.isEmpty() || data.invigilators.isEmpty()) {
            throw new IllegalStateException("At least one hall and one invigilator are required.");
        }

        List<Exam> oldExams = new ArrayList<>(data.exams);
        List<InvigilatorDuty> oldDuties = new ArrayList<>(data.invigilatorDuties);
        Map<String, List<Student>> studentsByCourse = data.students.stream()
                .flatMap(s -> s.courseCodes().stream().map(code -> Map.entry(code, s)))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        List<Exam> orderedExams = new ArrayList<>(data.exams);
        orderedExams.sort(Comparator
                .comparingInt((Exam e) -> studentsByCourse.getOrDefault(e.courseCode(), List.of()).size())
                .reversed().thenComparing(Exam::courseCode));

        List<Exam> plannedExams = new ArrayList<>();
        List<SeatAllocation> plannedSeats = new ArrayList<>();
        List<InvigilatorDuty> plannedDuties = new ArrayList<>();
        List<Hall> orderedHalls = data.halls.stream()
                .sorted(Comparator.comparingInt(Hall::capacity).reversed()).toList();
        List<Invigilator> orderedInvigilators = data.invigilators.stream()
                .sorted(Comparator.comparing(Invigilator::id)).toList();

        for (Exam original : orderedExams) {
            List<Student> enrolled = studentsByCourse.getOrDefault(original.courseCode(), List.of()).stream()
                    .sorted(Comparator.comparing(Student::id)).toList();
            if (enrolled.isEmpty()) {
                throw new IllegalStateException("No students are enrolled in " + original.courseCode() + ".");
            }
            if (data.halls.stream().mapToInt(Hall::capacity).sum() < enrolled.size()) {
                throw new IllegalStateException("Total hall capacity is not enough for " + original.courseCode() + ".");
            }

            boolean assigned = false;
            String lastReason = "No available time slot.";
            outer:
            for (int day = 0; day < days; day++) {
                LocalDate date = startDate.plusDays(day);
                for (LocalTime slot : slots) {
                    if (slot.plusMinutes(original.durationMinutes()).isBefore(slot)) {
                        lastReason = "An exam duration cannot cross midnight.";
                        continue;
                    }
                    if (hasStudentConflict(enrolled, date, slot, original.durationMinutes(), plannedExams, studentsByCourse)) {
                        lastReason = "Enrolled students have another exam at that time.";
                        continue;
                    }

                    List<Hall> availableHalls = orderedHalls.stream()
                            .filter(h -> isHallFree(h.id(), date, slot, original.durationMinutes(), plannedDuties, plannedExams))
                            .toList();
                    List<Invigilator> availableInvigilators = orderedInvigilators.stream()
                            .filter(i -> isInvigilatorFree(i.id(), date, slot, original.durationMinutes(), plannedDuties, plannedExams))
                            .toList();

                    List<Hall> selectedHalls = hallSelectionStrategy.selectHalls(availableHalls, enrolled.size());
                    if (selectedHalls.isEmpty()) {
                        lastReason = "Available hall capacity is insufficient in that time slot.";
                        continue;
                    }
                    if (availableInvigilators.size() < selectedHalls.size()) {
                        lastReason = "Not enough free invigilators for the required halls.";
                        continue;
                    }

                    Exam scheduled = original.withSchedule(date, slot, false);
                    plannedExams.add(scheduled);
                    int studentIndex = 0;
                    for (int h = 0; h < selectedHalls.size(); h++) {
                        Hall hall = selectedHalls.get(h);
                        Invigilator invigilator = availableInvigilators.get(h);
                        plannedDuties.add(new InvigilatorDuty(original.id(), hall.id(), invigilator.id(), date, slot));
                        int studentsInHall = Math.min(hall.capacity(), enrolled.size() - studentIndex);
                        for (int seat = 1; seat <= studentsInHall; seat++) {
                            plannedSeats.add(new SeatAllocation(original.id(), enrolled.get(studentIndex).id(), hall.id(), seat));
                            studentIndex++;
                        }
                    }
                    assigned = true;
                    break outer;
                }
            }
            if (!assigned) {
                throw new IllegalStateException("Could not schedule " + original.courseCode() + ". " + lastReason
                        + " Try a longer date range, more time slots, or more resources.");
            }
        }

        Map<String, Exam> newById = plannedExams.stream().collect(Collectors.toMap(Exam::id, e -> e));
        data.exams.clear();
        for (Exam old : oldExams) data.exams.add(newById.get(old.id()));
        data.seatAllocations.clear();
        data.seatAllocations.addAll(plannedSeats);
        data.invigilatorDuties.clear();
        data.invigilatorDuties.addAll(plannedDuties);
        notificationService.notifyScheduleChanges(data, oldExams, data.exams, oldDuties,
                data.invigilatorDuties, "The examination plan has changed. Please review the updated date, time, hall, or duty.");
        auditService.record(data, "GENERATE_PLAN", data.exams.size() + " exams, " + plannedSeats.size()
                + " seats, " + plannedDuties.size() + " invigilator duties");
        store.save(data);
        return "Plan generated successfully: " + data.exams.size() + " exams, " + plannedSeats.size()
                + " student seats, " + plannedDuties.size() + " invigilator duties. The plan is still unpublished.";
    }

    private static List<LocalTime> parseSlots(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Enter at least one time slot, e.g. 09:00,13:00.");
        LinkedHashSet<LocalTime> slots = new LinkedHashSet<>();
        for (String part : value.split(",")) {
            try {
                slots.add(LocalTime.parse(part.trim()));
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Invalid time slot '" + part.trim() + "'. Use HH:mm format.");
            }
        }
        if (slots.isEmpty()) throw new IllegalArgumentException("Enter at least one valid time slot.");
        return slots.stream().sorted().toList();
    }

    private boolean hasStudentConflict(List<Student> enrolled, LocalDate date, LocalTime time,
                                       int duration, List<Exam> plannedExams, Map<String, List<Student>> studentsByCourse) {
        Set<String> studentIds = enrolled.stream().map(Student::id).collect(Collectors.toSet());
        for (Exam planned : plannedExams) {
            if (!planned.examDate().equals(date) || !overlap(time, duration, planned.startTime(), planned.durationMinutes())) continue;
            boolean shared = studentsByCourse.getOrDefault(planned.courseCode(), List.of()).stream()
                    .anyMatch(s -> studentIds.contains(s.id()));
            if (shared) return true;
        }
        return false;
    }

    private static boolean isHallFree(String hallId, LocalDate date, LocalTime time, int duration,
                                      List<InvigilatorDuty> duties, List<Exam> exams) {
        for (InvigilatorDuty duty : duties) {
            if (!duty.hallId().equals(hallId) || !duty.examDate().equals(date)) continue;
            Exam associated = exams.stream().filter(e -> e.id().equals(duty.examId())).findFirst().orElse(null);
            if (associated != null && overlap(time, duration, duty.startTime(), associated.durationMinutes())) return false;
        }
        return true;
    }

    private static boolean isInvigilatorFree(String invigilatorId, LocalDate date, LocalTime time, int duration,
                                             List<InvigilatorDuty> duties, List<Exam> exams) {
        for (InvigilatorDuty duty : duties) {
            if (!duty.invigilatorId().equals(invigilatorId) || !duty.examDate().equals(date)) continue;
            Exam associated = exams.stream().filter(e -> e.id().equals(duty.examId())).findFirst().orElse(null);
            if (associated != null && overlap(time, duration, duty.startTime(), associated.durationMinutes())) return false;
        }
        return true;
    }

    private static boolean overlap(LocalTime aStart, int aDuration, LocalTime bStart, int bDuration) {
        LocalTime aEnd = aStart.plusMinutes(aDuration);
        LocalTime bEnd = bStart.plusMinutes(bDuration);
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }
}
