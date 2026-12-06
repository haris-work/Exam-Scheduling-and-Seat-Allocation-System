package storage;

import model.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Handles only local file persistence. Fields are Base64 encoded so delimiters in names remain safe. */
public class DataStore {
    private final Path directory;

    public DataStore(Path directory) {
        this.directory = directory;
    }

    public AppData load() throws IOException {
        Files.createDirectories(directory);
        seedResourcesIfMissing();
        AppData data = new AppData();

        for (List<String> r : readRecords("students.db")) {
            if (r.size() >= 4) {
                List<String> courseCodes = r.get(3).isBlank()
                        ? List.of() : List.of(r.get(3).split(","));
                data.students.add(new Student(r.get(0), r.get(1), r.get(2), courseCodes));
            }
        }
        for (List<String> r : readRecords("courses.db")) {
            if (r.size() >= 2) data.courses.add(new Course(r.get(0), r.get(1)));
        }
        for (List<String> r : readRecords("halls.db")) {
            if (r.size() >= 3) data.halls.add(new Hall(r.get(0), r.get(1), Integer.parseInt(r.get(2))));
        }
        for (List<String> r : readRecords("invigilators.db")) {
            if (r.size() >= 3) data.invigilators.add(new Invigilator(r.get(0), r.get(1), r.get(2)));
        }
        for (List<String> r : readRecords("exams.db")) {
            if (r.size() >= 6) {
                data.exams.add(new Exam(r.get(0), r.get(1), LocalDate.parse(r.get(2)),
                        LocalTime.parse(r.get(3)), Integer.parseInt(r.get(4)), Boolean.parseBoolean(r.get(5))));
            }
        }
        for (List<String> r : readRecords("seats.db")) {
            if (r.size() >= 4) data.seatAllocations.add(new SeatAllocation(
                    r.get(0), r.get(1), r.get(2), Integer.parseInt(r.get(3))));
        }
        for (List<String> r : readRecords("duties.db")) {
            if (r.size() >= 5) data.invigilatorDuties.add(new InvigilatorDuty(
                    r.get(0), r.get(1), r.get(2), LocalDate.parse(r.get(3)), LocalTime.parse(r.get(4))));
        }
        for (List<String> r : readRecords("audit.db")) {
            if (r.size() >= 4) data.auditEntries.add(new AuditEntry(
                    LocalDateTime.parse(r.get(0)), r.get(1), r.get(2), r.get(3)));
        }
        for (List<String> r : readRecords("notifications.db")) {
            if (r.size() >= 4) data.notifications.add(new Notification(
                    LocalDateTime.parse(r.get(0)), r.get(1), r.get(2), r.get(3)));
        }
        return data;
    }

    public void save(AppData data) throws IOException {
        Files.createDirectories(directory);
        writeRecords("students.db", data.students.stream().map(s -> List.of(
                s.id(), s.name(), s.email(), String.join(",", s.courseCodes()))).toList());
        writeRecords("courses.db", data.courses.stream().map(c -> List.of(c.code(), c.name())).toList());
        writeRecords("halls.db", data.halls.stream().map(h -> List.of(
                h.id(), h.name(), Integer.toString(h.capacity()))).toList());
        writeRecords("invigilators.db", data.invigilators.stream().map(i -> List.of(
                i.id(), i.name(), i.email())).toList());
        writeRecords("exams.db", data.exams.stream().map(e -> List.of(
                e.id(), e.courseCode(), e.examDate().toString(), e.startTime().toString(),
                Integer.toString(e.durationMinutes()), Boolean.toString(e.published()))).toList());
        writeRecords("seats.db", data.seatAllocations.stream().map(a -> List.of(
                a.examId(), a.studentId(), a.hallId(), Integer.toString(a.seatNumber()))).toList());
        writeRecords("duties.db", data.invigilatorDuties.stream().map(d -> List.of(
                d.examId(), d.hallId(), d.invigilatorId(), d.examDate().toString(), d.startTime().toString())).toList());
        writeRecords("audit.db", data.auditEntries.stream().map(a -> List.of(
                a.timestamp().toString(), a.actor(), a.action(), a.details())).toList());
        writeRecords("notifications.db", data.notifications.stream().map(n -> List.of(
                n.timestamp().toString(), n.recipientType(), n.recipientId(), n.message())).toList());
    }

    private void seedResourcesIfMissing() throws IOException {
        if (Files.exists(directory.resolve("courses.db"))) return;

        AppData seed = new AppData();
        seed.courses.addAll(List.of(
                new Course("CS301", "Data Structures"),
                new Course("CS302", "Database Systems"),
                new Course("SE303", "Software Engineering"),
                new Course("CS304", "Computer Networks"),
                new Course("MA201", "Discrete Mathematics"),
                new Course("CS305", "Operating Systems"),
                new Course("SE304", "Human Computer Interaction")));

        seed.students.addAll(List.of(
                new Student("S1001", "Ayesha Khan", "ayesha@example.edu", List.of("CS301", "CS304", "MA201", "CS305")),
                new Student("S1002", "Bilal Ahmed", "bilal@example.edu", List.of("CS301", "CS302", "MA201", "CS305")),
                new Student("S1003", "Hina Shah", "hina@example.edu", List.of("CS301", "CS302", "CS305")),
                new Student("S1004", "Usman Ali", "usman@example.edu", List.of("CS301", "CS302", "SE304")),
                new Student("S1005", "Zara Malik", "zara@example.edu", List.of("CS301", "CS302", "SE303")),
                new Student("S1006", "Hamza Iqbal", "hamza@example.edu", List.of("CS301", "CS302", "SE303")),
                new Student("S1007", "Mariam Noor", "mariam@example.edu", List.of("CS301", "CS304", "SE304")),
                new Student("S1008", "Daniyal Raza", "daniyal@example.edu", List.of("CS301", "CS302", "CS304")),
                new Student("S1009", "Fatima Tariq", "fatima@example.edu", List.of("CS302", "SE303", "CS305")),
                new Student("S1010", "Saad Khan", "saad@example.edu", List.of("CS302", "SE303", "SE304")),
                new Student("S1011", "Noor Ahmed", "noor@example.edu", List.of("CS302", "SE303", "MA201")),
                new Student("S1012", "Ali Rauf", "ali@example.edu", List.of("CS302", "SE303")),
                new Student("S1013", "Iqra Amin", "iqra@example.edu", List.of("SE303", "CS304", "CS305")),
                new Student("S1014", "Omar Farooq", "omar@example.edu", List.of("SE303", "CS304", "SE304")),
                new Student("S1015", "Laiba Javed", "laiba@example.edu", List.of("CS304", "MA201", "CS305")),
                new Student("S1016", "Rehan Aslam", "rehan@example.edu", List.of("CS304", "SE304")),
                new Student("S1017", "Anum Yousaf", "anum@example.edu", List.of("MA201")),
                new Student("S1018", "Taha Siddiqui", "taha@example.edu", List.of("MA201"))));

        seed.halls.addAll(List.of(
                new Hall("H-01", "Main Hall", 12),
                new Hall("H-02", "Lab Block Hall", 10),
                new Hall("H-03", "Seminar Hall", 8)));
        seed.invigilators.addAll(List.of(
                new Invigilator("I-01", "Dr. Sara", "sara@example.edu"),
                new Invigilator("I-02", "Mr. Imran", "imran@example.edu"),
                new Invigilator("I-03", "Ms. Nida", "nida@example.edu"),
                new Invigilator("I-04", "Mr. Kamran", "kamran@example.edu"),
                new Invigilator("I-05", "Ms. Areeba", "areeba@example.edu"),
                new Invigilator("I-06", "Mr. Faisal", "faisal@example.edu")));

        LocalDate firstDay = LocalDate.now().plusDays(14);
        seed.exams.addAll(List.of(
                new Exam("EX-001", "CS301", firstDay, LocalTime.of(9, 0), 120, false),
                new Exam("EX-002", "CS302", firstDay, LocalTime.of(13, 0), 120, false),
                new Exam("EX-003", "SE303", firstDay.plusDays(1), LocalTime.of(9, 0), 120, false),
                new Exam("EX-004", "CS304", firstDay.plusDays(1), LocalTime.of(13, 0), 120, false),
                new Exam("EX-005", "MA201", firstDay.plusDays(2), LocalTime.of(9, 0), 120, false)));
        save(seed);
    }

    private List<List<String>> readRecords(String fileName) throws IOException {
        Path file = directory.resolve(fileName);
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(file)) return rows;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] columns = line.split("\\|", -1);
            List<String> decoded = new ArrayList<>();
            for (String column : columns) decoded.add(decode(column));
            rows.add(decoded);
        }
        return rows;
    }

    private void writeRecords(String fileName, List<List<String>> rows) throws IOException {
        List<String> lines = new ArrayList<>();
        for (List<String> row : rows) {
            lines.add(row.stream().map(DataStore::encode).reduce((a, b) -> a + "|" + b).orElse(""));
        }
        Path target = directory.resolve(fileName);
        Path temp = directory.resolve(fileName + ".tmp");
        Files.write(temp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        if (value.isEmpty()) return "";
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
