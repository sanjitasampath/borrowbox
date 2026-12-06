package borrowbox.service;

import borrowbox.model.BorrowTransaction;
import borrowbox.model.Enums;
import borrowbox.model.Item;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.TransactionRepository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Rule-based recommendation engine combining student borrowing history, item popularity, and ratings.
 */
public class RecommendationService {
    private final ItemRepository itemRepo;
    private final TransactionRepository txRepo;

    public RecommendationService(ItemRepository itemRepo, TransactionRepository txRepo) {
        this.itemRepo = itemRepo;
        this.txRepo = txRepo;
    }

    public List<Item> getRecommendedForStudent(String studentId, String department, int limit) {
        Map<Enums.ItemCategory, Integer> preferredCategories = new EnumMap<>(Enums.ItemCategory.class);
        Set<String> previouslyBorrowedIds = new HashSet<>();

        for (BorrowTransaction tx : txRepo.getTransactions()) {
            if (studentId.equals(tx.getBorrowerId())) {
                previouslyBorrowedIds.add(tx.getItemId());
                itemRepo.findById(tx.getItemId()).ifPresent(item ->
                        preferredCategories.merge(item.getCategory(), 1, Integer::sum));
            }
        }

        List<Item> candidates = itemRepo.findAll().stream()
                .filter(i -> !studentId.equals(i.getOwnerId()) && i.isAvailable())
                .collect(Collectors.toList());

        candidates.sort((a, b) -> {
            double scoreA = scoreItem(a, preferredCategories, previouslyBorrowedIds, department);
            double scoreB = scoreItem(b, preferredCategories, previouslyBorrowedIds, department);
            return Double.compare(scoreB, scoreA);
        });

        return candidates.stream().limit(limit).collect(Collectors.toList());
    }

    private double scoreItem(Item item, Map<Enums.ItemCategory, Integer> prefCats,
                             Set<String> borrowedIds, String department) {
        double score = item.getBorrowCount() * 3.0 + item.getAverageRating() * 2.0;
        if (prefCats.containsKey(item.getCategory())) {
            score += prefCats.get(item.getCategory()) * 8.0;
        }
        if (department != null && department.equalsIgnoreCase(item.getOwnerDepartment())) {
            score += 4.0;
        }
        if (!borrowedIds.contains(item.getId())) {
            score += 2.0;
        }
        return score;
    }

    public List<Item> getPopularItems(int limit) {
        return itemRepo.findAll().stream()
                .sorted(Comparator.comparingInt(Item::getBorrowCount).reversed()
                        .thenComparing(Item::getAverageRating, Comparator.reverseOrder()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public List<Item> getRecentlyAddedItems(int limit) {
        return itemRepo.findAll().stream()
                .sorted(Comparator.comparing(Item::getDateListed).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}
