package borrowbox.model;

import java.time.LocalDateTime;

/**
 * Represents an unlocked achievement badge earned by a student.
 */
public class Achievement {
    private String id;
    private String studentId;
    private Enums.AchievementType type;
    private LocalDateTime unlockedAt;

    public Achievement() {
        this.unlockedAt = LocalDateTime.now();
    }

    public Achievement(String id, String studentId, Enums.AchievementType type) {
        this.id = id;
        this.studentId = studentId;
        this.type = type;
        this.unlockedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public Enums.AchievementType getType() { return type; }
    public void setType(Enums.AchievementType type) { this.type = type; }

    public LocalDateTime getUnlockedAt() { return unlockedAt; }
    public void setUnlockedAt(LocalDateTime unlockedAt) { this.unlockedAt = unlockedAt; }
}
