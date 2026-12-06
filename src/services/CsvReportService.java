package services;

import model.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Exports printable CSV reports from the generated seating and duty data. */
public class CsvReportService {
    public Path exportSeating(AppData data, Path outputDirectory) throws IOException {
        Files.createDirectories(outputDirectory);
        Map<String, Exam> exams = data.exams.stream().collect(Collectors.toMap(Exam::id, e -> e));
        Map<String, Course> courses = data.courses.stream().collect(Collectors.toMap(Course::code, c -> c));
        Map<String, Student> students = data.students.stream().collect(Collectors.toMap(Student::id, s -> s));
        Map<String, Hall> halls = data.halls.stream().collect(Collectors.toMap(Hall::id, h -> h));
        List<String> lines = new java.util.ArrayList<>();
        lines.add("Exam ID,Course,Date,Time,Student ID,Student Name,Hall,Seat Number");
        for (SeatAllocation a : data.seatAllocations) {
            Exam e = exams.get(a.examId());
            Student s = students.get(a.studentId());
            Hall h = halls.get(a.hallId());
            if (e == null || s == null || h == null) continue;
            Course c = courses.get(e.courseCode());
            lines.add(csv(e.id()) + "," + csv(c == null ? e.courseCode() : c.name()) + ","
                    + e.examDate() + "," + e.startTime() + "," + csv(s.id()) + "," + csv(s.name()) + ","
                    + csv(h.name()) + "," + a.seatNumber());
        }
        Path file = outputDirectory.resolve("hall-wise-seating-list.csv");
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }

    public Path exportDuties(AppData data, Path outputDirectory) throws IOException {
        Files.createDirectories(outputDirectory);
        Map<String, Exam> exams = data.exams.stream().collect(Collectors.toMap(Exam::id, e -> e));
        Map<String, Invigilator> invigilators = data.invigilators.stream().collect(Collectors.toMap(Invigilator::id, i -> i));
        Map<String, Hall> halls = data.halls.stream().collect(Collectors.toMap(Hall::id, h -> h));
        List<String> lines = new java.util.ArrayList<>();
        lines.add("Exam ID,Course Code,Date,Time,Hall,Invigilator ID,Invigilator Name");
        for (InvigilatorDuty d : data.invigilatorDuties) {
            Exam e = exams.get(d.examId());
            Hall h = halls.get(d.hallId());
            Invigilator i = invigilators.get(d.invigilatorId());
            if (e == null || h == null || i == null) continue;
            lines.add(csv(e.id()) + "," + csv(e.courseCode()) + "," + d.examDate() + "," + d.startTime()
                    + "," + csv(h.name()) + "," + csv(i.id()) + "," + csv(i.name()));
        }
        Path file = outputDirectory.resolve("invigilator-duty-roster.csv");
        Files.write(file, lines, StandardCharsets.UTF_8);
        return file;
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
