package model;

import java.time.LocalDateTime;

public record AuditEntry(LocalDateTime timestamp, String actor, String action, String details) {}
