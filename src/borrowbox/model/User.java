package borrowbox.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base class representing any authenticated BorrowBox user.
 */
public abstract class User implements Notifiable {
    private String id;
    private String fullName;
    private String identifier; // USN for Students, Admin ID for Admins
    private String email;
    private String passwordHash;
    private String department;
    private String phoneNumber;
    private Enums.UserRole role;
    private Enums.AccountStatus status;
    private LocalDateTime createdAt;

    protected User() {
        this.status = Enums.AccountStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
    }

    protected User(String id, String fullName, String identifier, String email,
                   String passwordHash, String department, String phoneNumber,
                   Enums.UserRole role) {
        this.id = id;
        this.fullName = fullName;
        this.identifier = identifier;
        this.email = email;
        this.passwordHash = passwordHash;
        this.department = department;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.status = Enums.AccountStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
    }

    public abstract String getDashboardTitle();
    public abstract boolean canBorrowItems();
    public abstract boolean canManageSystem();
    public abstract String getRoleSummary();

    public boolean isActive() {
        return status == Enums.AccountStatus.ACTIVE;
    }

    @Override
    public String getRecipientId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return fullName;
    }

    @Override
    public boolean canReceiveNotification(Enums.NotificationType type) {
        return isActive();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public Enums.UserRole getRole() { return role; }
    public void setRole(Enums.UserRole role) { this.role = role; }

    public Enums.AccountStatus getStatus() { return status; }
    public void setStatus(Enums.AccountStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
