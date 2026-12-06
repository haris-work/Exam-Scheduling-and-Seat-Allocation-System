package services;

import model.AppData;
import model.AuditEntry;

import java.time.LocalDateTime;

public class AuditService {
    public void record(AppData data, String action, String details) {
        data.auditEntries.add(0, new AuditEntry(LocalDateTime.now(), "EXAM_OFFICER", action, details));
        if (data.auditEntries.size() > 1000) data.auditEntries.remove(data.auditEntries.size() - 1);
    }
}
