package borrowbox.controller;

import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.model.Student;
import borrowbox.repository.ItemRepository;
import borrowbox.service.AchievementService;
import borrowbox.service.AvailabilityService;
import borrowbox.util.ValidationUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coordinates item creation, editing, deletion, search, filtering, and availability blocking.
 */
public class ItemController {
    private final ItemRepository itemRepo;
    private final AchievementService achievementService;
    private final AvailabilityService availabilityService;

    public ItemController(ItemRepository itemRepo, AchievementService achievementService,
                          AvailabilityService availabilityService) {
        this.itemRepo = itemRepo;
        this.achievementService = achievementService;
        this.availabilityService = availabilityService;
    }

    public Item addItem(Student owner, String name, Enums.ItemCategory category, String description,
                        Enums.ItemCondition condition, int maxBorrowDays, boolean available) {
        return addItem(owner, name, category, description, condition, maxBorrowDays, available, 0.0);
    }

    public Item addItem(Student owner, String name, Enums.ItemCategory category, String description,
                        Enums.ItemCondition condition, int maxBorrowDays, boolean available,
                        double declaredReplacementValue) {
        validateItemFields(name, description, maxBorrowDays);
        if (declaredReplacementValue < 0) {
            throw new IllegalArgumentException("Declared replacement value cannot be negative.");
        }
        Item item = new Item(
                "ITM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                name.trim(),
                category,
                description.trim(),
                condition,
                available,
                owner.getId(),
                owner.getFullName(),
                owner.getDepartment(),
                maxBorrowDays
        );
        item.setDeclaredReplacementValue(declaredReplacementValue);
        itemRepo.saveItem(item);
        achievementService.evaluateAndUnlock(owner);
        return item;
    }

    public void updateItem(Item item, String name, Enums.ItemCategory category, String description,
                           Enums.ItemCondition condition, int maxBorrowDays, boolean available) {
        updateItem(item, name, category, description, condition, maxBorrowDays, available,
                item.getDeclaredReplacementValue());
    }

    public void updateItem(Item item, String name, Enums.ItemCategory category, String description,
                           Enums.ItemCondition condition, int maxBorrowDays, boolean available,
                           double declaredReplacementValue) {
        validateItemFields(name, description, maxBorrowDays);
        if (declaredReplacementValue < 0) {
            throw new IllegalArgumentException("Declared replacement value cannot be negative.");
        }
        item.setName(name.trim());
        item.setCategory(category);
        item.setDescription(description.trim());
        item.setCondition(condition);
        item.setMaxBorrowDays(maxBorrowDays);
        item.setAvailable(available);
        item.setDeclaredReplacementValue(declaredReplacementValue);
        itemRepo.saveItem(item);
    }

    public void toggleAvailability(Item item) {
        item.setAvailable(!item.isAvailable());
        itemRepo.saveItem(item);
    }

    public void deleteItem(Item item) {
        if (!availabilityService.getActiveOrReservedTransactions(item.getId()).isEmpty()) {
            throw new IllegalStateException("Cannot delete an item that has active or reserved borrowings.");
        }
        itemRepo.deleteItem(item.getId());
    }

    public void toggleBlockedDate(Item item, LocalDate date) {
        if (date == null) return;
        List<LocalDate> dates = new ArrayList<>(item.getBlockedDates());
        if (dates.contains(date)) {
            dates.remove(date);
        } else {
            dates.add(date);
        }
        item.setBlockedDates(dates);
        itemRepo.saveItem(item);
    }

    public List<Item> searchAndFilter(String query, Enums.ItemCategory category,
                                      String availabilityFilter, String departmentFilter,
                                      String sortBy) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<Item> filtered = itemRepo.findAll().stream()
                .filter(item -> q.isEmpty()
                        || item.getName().toLowerCase().contains(q)
                        || item.getDescription().toLowerCase().contains(q)
                        || item.getOwnerName().toLowerCase().contains(q)
                        || item.getOwnerDepartment().toLowerCase().contains(q))
                .filter(item -> category == null || item.getCategory() == category)
                .filter(item -> {
                    if ("Available Only".equalsIgnoreCase(availabilityFilter)) {
                        return item.isCurrentlyAvailable();
                    }
                    if ("Unavailable Only".equalsIgnoreCase(availabilityFilter)) {
                        return !item.isCurrentlyAvailable();
                    }
                    return true;
                })
                .filter(item -> departmentFilter == null
                        || "All Departments".equalsIgnoreCase(departmentFilter)
                        || departmentFilter.equalsIgnoreCase(item.getOwnerDepartment()))
                .collect(Collectors.toList());

        if ("Most Popular".equalsIgnoreCase(sortBy)) {
            filtered.sort(Comparator.comparingInt(Item::getBorrowCount).reversed()
                    .thenComparing(Item::getAverageRating, Comparator.reverseOrder()));
        } else if ("Highest Rated".equalsIgnoreCase(sortBy)) {
            filtered.sort(Comparator.comparingDouble(Item::getAverageRating).reversed()
                    .thenComparingInt(Item::getBorrowCount).reversed());
        } else {
            filtered.sort(Comparator.comparing(Item::getDateListed).reversed());
        }
        return filtered;
    }

    public List<Item> getItemsByOwner(String ownerId) {
        return itemRepo.findByOwner(ownerId);
    }

    private void validateItemFields(String name, String description, int maxBorrowDays) {
        if (ValidationUtils.isBlank(name) || name.trim().length() < 2) {
            throw new IllegalArgumentException("Item name must be at least 2 characters.");
        }
        if (ValidationUtils.isBlank(description) || description.trim().length() < 8) {
            throw new IllegalArgumentException("Please provide a short description (at least 8 characters).");
        }
        if (maxBorrowDays < 1 || maxBorrowDays > 60) {
            throw new IllegalArgumentException("Maximum borrowing duration must be between 1 and 60 days.");
        }
    }
}
