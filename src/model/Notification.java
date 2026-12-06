package model;

import java.time.LocalDateTime;

public record Notification(
        LocalDateTime timestamp,
        String recipientType,
        String recipientId,
        String message) {}
