package borrowbox.controller;

import borrowbox.model.*;
import borrowbox.repository.CaseRepository;
import borrowbox.repository.FineRepository;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.StudentRepository;
import borrowbox.repository.TransactionRepository;
import borrowbox.service.NotificationService;
import borrowbox.service.ReturnManagementService;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates administrative oversight, moderation, account status management, and campus analytics.
 */
public class AdminController {
    private final StudentRepository studentRepo;
    private final ItemRepository itemRepo;
    private final TransactionRepository txRepo;
    private final ReturnManagementService returnService;
    private final NotificationService notificationService;
    private FineRepository fineRepo;
    private CaseRepository caseRepo;

    public AdminController(StudentRepository studentRepo, ItemRepository itemRepo,
                           TransactionRepository txRepo, ReturnManagementService returnService,
                           NotificationService notificationService) {
        this.studentRepo = studentRepo;
        this.itemRepo = itemRepo;
        this.txRepo = txRepo;
        this.returnService = returnService;
        this.notificationService = notificationService;
    }

    public void setExpansionRepositories(FineRepository fineRepo, CaseRepository caseRepo) {
        this.fineRepo = fineRepo;
        this.caseRepo = caseRepo;
    }

    public Map<String, Integer> getSystemStatistics() {
        returnService.refreshOverdueStatuses();
        Map<String, Integer> stats = new LinkedHashMap<>();
        stats.put("students", studentRepo.findAllStudents().size());
        stats.put("items", itemRepo.findAll().size());
        int activeBorrowings = 0;
        int overdueCount = 0;
        int completedCount = 0;
        for (BorrowTransaction tx : txRepo.getTransactions()) {
            if (tx.getStatus() == Enums.BorrowStatus.BORROWED
                    || tx.getStatus() == Enums.BorrowStatus.RETURN_REQUESTED
                    || tx.getStatus() == Enums.BorrowStatus.ACCEPTED) {
                activeBorrowings++;
            } else if (tx.getStatus() == Enums.BorrowStatus.OVERDUE) {
                activeBorrowings++;
                overdueCount++;
            } else if (tx.getStatus() == Enums.BorrowStatus.RETURNED) {
                completedCount++;
            }
        }
        int pendingRequests = (int) txRepo.getRequests().stream()
                .filter(r -> r.getStatus() == Enums.BorrowStatus.PENDING)
                .count();
        stats.put("activeBorrowings", activeBorrowings);
        stats.put("pendingRequests", pendingRequests);
        stats.put("overdue", overdueCount);
        stats.put("completed", completedCount);
        return stats;
    }

    public List<Student> searchStudents(String query) {
        return studentRepo.searchStudents(query);
    }

    public void toggleStudentStatus(Student student) {
        if (student.getStatus() == Enums.AccountStatus.ACTIVE) {
            student.setStatus(Enums.AccountStatus.SUSPENDED);
        } else {
            student.setStatus(Enums.AccountStatus.ACTIVE);
        }
        studentRepo.saveStudent(student);
    }

    public List<Item> getAllItems() {
        return itemRepo.findAll();
    }

    public List<Item> getMostPopularItems(int limit) {
        return itemRepo.findAll().stream()
                .sorted(Comparator.comparingInt(Item::getBorrowCount).reversed())
                .limit(limit)
                .toList();
    }

    public void removeListing(Item item, String reason) {
        itemRepo.deleteItem(item.getId());
        notificationService.sendToUserId(item.getOwnerId(), Enums.NotificationType.SYSTEM,
                "Listing Removed by Admin",
                "Your listing \"" + item.getName() + "\" was removed. Reason: " + (reason == null ? "Policy violation" : reason),
                item.getId());
    }

    public List<BorrowTransaction> getAllTransactions() {
        returnService.refreshOverdueStatuses();
        return txRepo.getTransactions();
    }

    public boolean markTransactionFailedReturn(String transactionId) {
        return returnService.markFailedReturn(transactionId);
    }

    public List<DamageReport> getAllDamageReports() {
        return txRepo.getDamageReports();
    }

    public void updateDamageReportStatus(DamageReport report, Enums.DamageStatus status, String note) {
        report.setStatus(status);
        report.setResolutionNote(note == null ? "" : note.trim());
        txRepo.saveDamageReports();
    }

    public List<LostFoundReport> getAllLostFoundReports() {
        return txRepo.getLostFoundReports();
    }

    public void setMaxSimultaneousBorrowings(int limit) {
        txRepo.setMaxSimultaneousBorrowings(limit);
    }

    public int getMaxSimultaneousBorrowings() {
        return txRepo.getMaxSimultaneousBorrowings();
    }

    public String generateTransactionSummaryReport() {
        Map<String, Integer> stats = getSystemStatistics();
        StringBuilder sb = new StringBuilder();
        sb.append("BORROWBOX CAMPUS TRANSACTION SUMMARY\n");
        sb.append("=====================================\n");
        sb.append("Registered Students  : ").append(stats.get("students")).append("\n");
        sb.append("Total Listed Items   : ").append(stats.get("items")).append("\n");
        sb.append("Active Borrowings    : ").append(stats.get("activeBorrowings")).append("\n");
        sb.append("Pending Requests     : ").append(stats.get("pendingRequests")).append("\n");
        sb.append("Overdue Transactions : ").append(stats.get("overdue")).append("\n");
        sb.append("Completed Returns    : ").append(stats.get("completed")).append("\n");
        sb.append("Open Damage Reports  : ").append(txRepo.getDamageReports().stream()
                .filter(d -> d.getStatus() != Enums.DamageStatus.RESOLVED).count()).append("\n");
        sb.append("Lost & Found Open    : ").append(txRepo.getLostFoundReports().stream()
                .filter(l -> l.getStatus() == Enums.LostFoundStatus.OPEN).count()).append("\n");
        if (fineRepo != null) {
            sb.append("Issued Fines         : ").append(fineRepo.getAllFines().size()).append("\n");
        }
        if (caseRepo != null) {
            long totalCases = caseRepo.getAllCases().size();
            long unresolvedCases = caseRepo.getAllCases().stream().filter(c -> c.getStatus().isUnresolved()).count();
            sb.append("BorrowBox Cases      : ").append(totalCases).append(" (")
              .append(unresolvedCases).append(" unresolved)\n");
        }
        sb.append("\nTop Popular Items:\n");
        for (Item item : getMostPopularItems(5)) {
            sb.append(" - ").append(item.getName())
                    .append(" (").append(item.getCategory().getLabel()).append(")")
                    .append(" — ").append(item.getBorrowCount()).append(" borrows\n");
        }
        return sb.toString();
    }
}
