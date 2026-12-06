package borrowbox.service;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.repository.TransactionRepository;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages item availability calendars, double-booking prevention, and earliest available dates.
 */
public class AvailabilityService {
    private final TransactionRepository txRepo;

    public AvailabilityService(TransactionRepository txRepo) {
        this.txRepo = txRepo;
    }

    public boolean isOccupiedStatus(Enums.BorrowStatus status) {
        return status == Enums.BorrowStatus.ACCEPTED
                || status == Enums.BorrowStatus.BORROWED
                || status == Enums.BorrowStatus.RETURN_REQUESTED
                || status == Enums.BorrowStatus.OVERDUE;
    }

    public boolean isItemAvailableForRange(Item item, LocalDate start, LocalDate end) {
        if (item == null || start == null || end == null || end.isBefore(start)) {
            return false;
        }
        if (!item.isAvailableOn(start, end)) {
            return false;
        }
        for (BorrowTransaction tx : txRepo.getTransactions()) {
            if (!item.getId().equals(tx.getItemId()) || !isOccupiedStatus(tx.getStatus())) {
                continue;
            }
            LocalDate txStart = tx.getStartDate();
            LocalDate txEnd = tx.getDueDate();
            if (txStart != null && txEnd != null && !end.isBefore(txStart) && !start.isAfter(txEnd)) {
                return false;
            }
        }
        return true;
    }

    public Set<LocalDate> getReservedDates(String itemId) {
        Set<LocalDate> reserved = new HashSet<>();
        for (BorrowTransaction tx : txRepo.getTransactions()) {
            if (itemId.equals(tx.getItemId()) && isOccupiedStatus(tx.getStatus())) {
                LocalDate d = tx.getStartDate();
                LocalDate end = tx.getDueDate();
                if (d != null && end != null) {
                    while (!d.isAfter(end)) {
                        reserved.add(d);
                        d = d.plusDays(1);
                    }
                }
            }
        }
        return reserved;
    }

    public LocalDate getEarliestAvailableDate(Item item) {
        if (item == null || !item.isAvailable()) {
            return null;
        }
        LocalDate candidate = LocalDate.now();
        for (int i = 0; i < 180; i++) {
            if (isItemAvailableForRange(item, candidate, candidate)) {
                return candidate;
            }
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    public List<BorrowTransaction> getActiveOrReservedTransactions(String itemId) {
        return txRepo.getTransactions().stream()
                .filter(tx -> itemId.equals(tx.getItemId()) && isOccupiedStatus(tx.getStatus()))
                .toList();
    }
}
