package borrowbox.model;

import java.time.LocalDate;

/**
 * Contract for campus resources that can be borrowed for a bounded period.
 */
public interface Borrowable {
    boolean isCurrentlyAvailable();
    boolean isAvailableOn(LocalDate startDate, LocalDate endDate);
    int getMaxBorrowDays();
    String getOwnerId();
}
