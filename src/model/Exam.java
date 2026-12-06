package model;

import java.time.LocalDate;
import java.time.LocalTime;

public record Exam(
        String id,
        String courseCode,
        LocalDate examDate,
        LocalTime startTime,
        int durationMinutes,
        boolean published) {

    public Exam withSchedule(LocalDate date, LocalTime time, boolean isPublished) {
        return new Exam(id, courseCode, date, time, durationMinutes, isPublished);
    }

    public Exam withPublished(boolean value) {
        return new Exam(id, courseCode, examDate, startTime, durationMinutes, value);
    }
}
