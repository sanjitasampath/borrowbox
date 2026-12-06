package borrowbox.repository;

import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.util.DateUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Repository managing listed items and student wishlists in persistent CSV storage.
 */
public class ItemRepository {
    private static final String ITEMS_FILE = "items.csv";
    private static final String WISHLISTS_FILE = "wishlists.csv";

    private static final List<String> ITEM_HEADERS = Arrays.asList(
            "id", "name", "category", "description", "condition", "available",
            "ownerId", "ownerName", "ownerDepartment", "maxBorrowDays",
            "dateListed", "borrowCount", "averageRating", "reviewCount",
            "blockedDates", "declaredReplacementValue"
    );

    private static final List<String> WISHLIST_HEADERS = Arrays.asList("studentId", "itemId");

    private final FileStorageManager storage;
    private final Map<String, Item> itemsById = new LinkedHashMap<>();
    private final Map<String, Set<String>> wishlistsByStudent = new LinkedHashMap<>();

    public ItemRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        itemsById.clear();
        wishlistsByStudent.clear();

        for (List<String> row : storage.readCsv(ITEMS_FILE)) {
            if (row.size() < 8) continue;
            Item item = new Item();
            item.setId(FileStorageManager.col(row, 0));
            item.setName(FileStorageManager.col(row, 1));
            item.setCategory(Enums.ItemCategory.fromLabel(FileStorageManager.col(row, 2)));
            item.setDescription(FileStorageManager.col(row, 3));
            item.setCondition(Enums.ItemCondition.fromLabel(FileStorageManager.col(row, 4)));
            item.setAvailable(FileStorageManager.colBool(row, 5, true));
            item.setOwnerId(FileStorageManager.col(row, 6));
            item.setOwnerName(FileStorageManager.col(row, 7));
            item.setOwnerDepartment(FileStorageManager.col(row, 8));
            item.setMaxBorrowDays(FileStorageManager.colInt(row, 9, 7));
            LocalDate listed = DateUtils.parseDate(FileStorageManager.col(row, 10));
            item.setDateListed(listed != null ? listed : LocalDate.now());
            item.setBorrowCount(FileStorageManager.colInt(row, 11, 0));
            item.setAverageRating(FileStorageManager.colDouble(row, 12, 0.0));
            item.setReviewCount(FileStorageManager.colInt(row, 13, 0));

            String blockedStr = FileStorageManager.col(row, 14);
            if (!blockedStr.isBlank()) {
                List<LocalDate> dates = new ArrayList<>();
                for (String token : blockedStr.split(";")) {
                    LocalDate d = DateUtils.parseDate(token);
                    if (d != null) dates.add(d);
                }
                item.setBlockedDates(dates);
            }
            item.setDeclaredReplacementValue(FileStorageManager.colDouble(row, 15, 0.0));

            if (!item.getId().isBlank()) {
                itemsById.put(item.getId(), item);
            }
        }

        for (List<String> row : storage.readCsv(WISHLISTS_FILE)) {
            if (row.size() < 2) continue;
            String studentId = FileStorageManager.col(row, 0);
            String itemId = FileStorageManager.col(row, 1);
            if (!studentId.isBlank() && !itemId.isBlank()) {
                wishlistsByStudent.computeIfAbsent(studentId, k -> new LinkedHashSet<>()).add(itemId);
            }
        }
    }

    public synchronized void saveAll() {
        List<List<String>> itemRows = new ArrayList<>();
        for (Item item : itemsById.values()) {
            StringBuilder blocked = new StringBuilder();
            for (int i = 0; i < item.getBlockedDates().size(); i++) {
                if (i > 0) blocked.append(';');
                blocked.append(DateUtils.toStorageDate(item.getBlockedDates().get(i)));
            }
            itemRows.add(Arrays.asList(
                    item.getId(), item.getName(), item.getCategory().name(), item.getDescription(),
                    item.getCondition().name(), String.valueOf(item.isAvailable()),
                    item.getOwnerId(), item.getOwnerName(), item.getOwnerDepartment(),
                    String.valueOf(item.getMaxBorrowDays()), DateUtils.toStorageDate(item.getDateListed()),
                    String.valueOf(item.getBorrowCount()), String.format("%.2f", item.getAverageRating()),
                    String.valueOf(item.getReviewCount()), blocked.toString(),
                    String.format("%.2f", item.getDeclaredReplacementValue())
            ));
        }
        storage.writeCsv(ITEMS_FILE, ITEM_HEADERS, itemRows);

        List<List<String>> wishRows = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : wishlistsByStudent.entrySet()) {
            for (String itemId : entry.getValue()) {
                wishRows.add(Arrays.asList(entry.getKey(), itemId));
            }
        }
        storage.writeCsv(WISHLISTS_FILE, WISHLIST_HEADERS, wishRows);
    }

    public synchronized void saveItem(Item item) {
        itemsById.put(item.getId(), item);
        saveAll();
    }

    public synchronized void deleteItem(String itemId) {
        itemsById.remove(itemId);
        for (Set<String> set : wishlistsByStudent.values()) {
            set.remove(itemId);
        }
        saveAll();
    }

    public synchronized Optional<Item> findById(String itemId) {
        return Optional.ofNullable(itemsById.get(itemId));
    }

    public synchronized List<Item> findAll() {
        return new ArrayList<>(itemsById.values());
    }

    public synchronized List<Item> findByOwner(String ownerId) {
        List<Item> result = new ArrayList<>();
        for (Item item : itemsById.values()) {
            if (ownerId.equals(item.getOwnerId())) {
                result.add(item);
            }
        }
        return result;
    }

    public synchronized boolean isWishlisted(String studentId, String itemId) {
        Set<String> set = wishlistsByStudent.get(studentId);
        return set != null && set.contains(itemId);
    }

    public synchronized boolean toggleWishlist(String studentId, String itemId) {
        Set<String> set = wishlistsByStudent.computeIfAbsent(studentId, k -> new LinkedHashSet<>());
        boolean added;
        if (set.contains(itemId)) {
            set.remove(itemId);
            added = false;
        } else {
            set.add(itemId);
            added = true;
        }
        saveAll();
        return added;
    }

    public synchronized List<Item> getWishlistItems(String studentId) {
        List<Item> list = new ArrayList<>();
        Set<String> set = wishlistsByStudent.get(studentId);
        if (set == null) return list;
        for (String itemId : set) {
            Item item = itemsById.get(itemId);
            if (item != null) list.add(item);
        }
        return list;
    }
}
