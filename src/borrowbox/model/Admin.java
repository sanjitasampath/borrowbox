package borrowbox.model;

/**
 * Represents a campus administrator with moderation and analytics privileges.
 */
public class Admin extends User {
    private String designation;

    public Admin() {
        super();
        setRole(Enums.UserRole.ADMIN);
        this.designation = "Campus Coordinator";
    }

    public Admin(String id, String fullName, String adminCode, String email,
                 String passwordHash, String department, String phoneNumber, String designation) {
        super(id, fullName, adminCode, email, passwordHash, department, phoneNumber, Enums.UserRole.ADMIN);
        this.designation = designation == null || designation.isBlank() ? "Campus Coordinator" : designation;
    }

    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }

    @Override
    public String getDashboardTitle() {
        return "BorrowBox Administration Console";
    }

    @Override
    public boolean canBorrowItems() {
        return false;
    }

    @Override
    public boolean canManageSystem() {
        return isActive();
    }

    @Override
    public String getRoleSummary() {
        return designation + " • " + getDepartment();
    }
}
