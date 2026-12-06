package model;

import java.time.LocalDate;
import java.time.LocalTime;

public record InvigilatorDuty(
        String examId,
        String hallId,
        String invigilatorId,
        LocalDate examDate,
        LocalTime startTime) {}
