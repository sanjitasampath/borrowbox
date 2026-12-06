package borrowbox.service;

import borrowbox.model.Achievement;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.repository.ItemRepository;
import borrowbox.repository.TransactionRepository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Automatically evaluates and unlocks gamification badges for students.
 */
public class AchievementService {
    private final TransactionRepository txRepo;
    private final ItemRepository itemRepo;
    private final NotificationService notificationService;

    public AchievementService(TransactionRepository txRepo, ItemRepository itemRepo,
                              NotificationService notificationService) {
        this.txRepo = txRepo;
        this.itemRepo = itemRepo;
        this.notificationService = notificationService;
    }

    public synchronized List<Achievement> evaluateAndUnlock(Student student) {
        if (student == null) return Collections.emptyList();

        Set<Enums.AchievementType> existing = txRepo.getAchievements().stream()
                .filter(a -> student.getId().equals(a.getStudentId()))
                .map(Achievement::getType)
                .collect(Collectors.toSet());

        List<Achievement> newlyUnlocked = new ArrayList<>();
        int completedCount = student.getTotalReturnedOnTime() + student.getTotalLateReturns();
        int listedCount = itemRepo.findByOwner(student.getId()).size();

        checkAndUnlock(student, existing, newlyUnlocked, Enums.AchievementType.FIRST_BORROW,
                completedCount >= 1);
        checkAndUnlock(student, existing, newlyUnlocked, Enums.AchievementType.RESPONSIBLE_BORROWER,
                student.getTotalReturnedOnTime() >= 5);
        checkAndUnlock(student, existing, newlyUnlocked, Enums.AchievementType.PERFECT_RECORD,
                student.getTotalReturnedOnTime() >= 3 && student.getTotalLateReturns() == 0 && student.getTotalFailedReturns() == 0);
        checkAndUnlock(student, existing, newlyUnlocked, Enums.AchievementType.SUPER_LENDER,
                student.getTotalLent() >= 5);
        checkAndUnlock(student, existing, newlyUnlocked, Enums.AchievementType.COMMUNITY_CONTRIBUTOR,
                listedCount >= 5);
        checkAndUnlock(student, existing, newlyUnlocked, Enums.AchievementType.TRUSTED_MEMBER,
                student.getTrustScore() >= 95);

        return newlyUnlocked;
    }

    private void checkAndUnlock(Student student, Set<Enums.AchievementType> existing,
                                List<Achievement> newlyUnlocked, Enums.AchievementType type, boolean condition) {
        if (condition && !existing.contains(type)) {
            Achievement achievement = new Achievement(
                    "ACH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                    student.getId(), type
            );
            txRepo.addAchievement(achievement);
            newlyUnlocked.add(achievement);
            notificationService.send(student, Enums.NotificationType.ACHIEVEMENT_UNLOCKED,
                    "Badge Unlocked: " + type.getTitle(),
                    type.getDescription(), achievement.getId());
        }
    }

    public List<Achievement> getEarnedAchievements(String studentId) {
        return txRepo.getAchievements().stream()
                .filter(a -> studentId.equals(a.getStudentId()))
                .collect(Collectors.toList());
    }

    public Map<Enums.AchievementType, Achievement> getEarnedMap(String studentId) {
        Map<Enums.AchievementType, Achievement> map = new EnumMap<>(Enums.AchievementType.class);
        for (Achievement a : getEarnedAchievements(studentId)) {
            map.put(a.getType(), a);
        }
        return map;
    }
}
