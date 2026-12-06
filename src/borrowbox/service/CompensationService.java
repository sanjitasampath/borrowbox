package borrowbox.service;

import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.repository.FineRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Authoritative Java service calculating lost-item compensation, category minimums, and late-return fines.
 */
public class CompensationService {
    private final FineRepository fineRepo;

    public CompensationService(FineRepository fineRepo) {
        this.fineRepo = fineRepo;
    }

    public double getCategoryMinimum(Enums.ItemCategory category) {
        return fineRepo.getCategoryMinimum(category);
    }

    public Map<Enums.ItemCategory, Double> getAllCategoryMinimums() {
        return fineRepo.getAllCategoryMinimums();
    }

    public void updateCategoryMinimum(Enums.ItemCategory category, double amount) {
        if (amount < 0) throw new IllegalArgumentException("Minimum compensation cannot be negative.");
        fineRepo.setCategoryMinimum(category, amount);
    }

    public double getDailyLateFee() {
        return fineRepo.getDailyLateFee();
    }

    public double getMaxLateFee() {
        return fineRepo.getMaxLateFee();
    }

    public void updateLateFeePolicy(double dailyFee, double maxFee) {
        if (dailyFee < 0 || maxFee < 0) {
            throw new IllegalArgumentException("Late fees cannot be negative.");
        }
        if (maxFee > 0 && maxFee < dailyFee) {
            throw new IllegalArgumentException("Maximum late fee cannot be less than the daily late fee.");
        }
        fineRepo.setDailyLateFee(dailyFee);
        fineRepo.setMaxLateFee(maxFee);
    }

    /**
     * Lost-item compensation = Maximum of Category Minimum Compensation and Declared Replacement Value.
     */
    public double calculateLostItemCompensation(Item item) {
        if (item == null) return 100.0;
        double catMin = getCategoryMinimum(item.getCategory());
        double declared = item.getDeclaredReplacementValue();
        return Math.max(catMin, declared);
    }

    public String explainLostItemCompensation(Item item) {
        double catMin = getCategoryMinimum(item.getCategory());
        double declared = item.getDeclaredReplacementValue();
        double total = Math.max(catMin, declared);
        return String.format("Max(Category Min ₹%.2f [%s], Declared Value ₹%.2f) = ₹%.2f",
                catMin, item.getCategory().getLabel(), declared, total);
    }

    public long calculateOverdueDays(LocalDate dueDate, LocalDate returnOrCurrentDate, boolean ownerAgreedExtension) {
        if (dueDate == null || returnOrCurrentDate == null) return 0;
        if (!returnOrCurrentDate.isAfter(dueDate)) return 0;
        return ChronoUnit.DAYS.between(dueDate, returnOrCurrentDate);
    }

    public double calculateLateReturnFine(long overdueDays) {
        if (overdueDays <= 0) return 0.0;
        double raw = overdueDays * getDailyLateFee();
        double cap = getMaxLateFee();
        return cap > 0 ? Math.min(raw, cap) : raw;
    }

    public String explainLateReturnFine(long overdueDays) {
        double fee = calculateLateReturnFine(overdueDays);
        return String.format("%d overdue day(s) × ₹%.2f/day (capped at ₹%.2f) = ₹%.2f",
                overdueDays, getDailyLateFee(), getMaxLateFee(), fee);
    }
}
