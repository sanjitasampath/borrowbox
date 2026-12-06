package borrowbox.repository;

import borrowbox.model.CaseAuditLog;
import borrowbox.util.DateUtils;

import java.util.*;

/**
 * Persistent append-only audit log repository for BorrowBox Cases.
 */
public class CaseAuditRepository {
    private static final String AUDIT_FILE = "case_audit_logs.csv";
    private final FileStorageManager storage;
    private final List<CaseAuditLog> logs = new ArrayList<>();

    public CaseAuditRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        logs.clear();
        for (List<String> r : storage.readCsv(AUDIT_FILE)) {
            if (r.size() < 7) continue;
            CaseAuditLog log = new CaseAuditLog();
            log.setLogId(FileStorageManager.col(r, 0));
            log.setCaseId(FileStorageManager.col(r, 1));
            log.setActorId(FileStorageManager.col(r, 2));
            log.setActorName(FileStorageManager.col(r, 3));
            log.setAction(FileStorageManager.col(r, 4));
            log.setDetails(FileStorageManager.col(r, 5));
            log.setTimestamp(DateUtils.parseDateTime(FileStorageManager.col(r, 6)));
            logs.add(log);
        }
    }

    public synchronized void saveAll() {
        List<List<String>> rows = new ArrayList<>();
        for (CaseAuditLog log : logs) {
            rows.add(Arrays.asList(
                    log.getLogId(), log.getCaseId(), log.getActorId(), log.getActorName(),
                    log.getAction(), log.getDetails(), DateUtils.toStorageDateTime(log.getTimestamp())
            ));
        }
        storage.writeCsv(AUDIT_FILE, Arrays.asList(
                "logId", "caseId", "actorId", "actorName", "action", "details", "timestamp"
        ), rows);
    }

    public synchronized void addLog(CaseAuditLog log) {
        logs.add(log);
        saveAll();
    }

    public synchronized List<CaseAuditLog> findForCase(String caseId) {
        return logs.stream().filter(l -> caseId.equals(l.getCaseId())).toList();
    }
}
