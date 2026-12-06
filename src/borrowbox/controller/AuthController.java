package borrowbox.controller;

import borrowbox.model.Admin;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.model.User;
import borrowbox.repository.StudentRepository;
import borrowbox.service.ReturnManagementService;
import borrowbox.util.PasswordUtils;
import borrowbox.util.ValidationUtils;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Coordinates user registration, login authentication, session state, and password updates.
 */
public class AuthController {
    private final StudentRepository studentRepo;
    private final ReturnManagementService returnService;
    private User currentUser;
    private List<String> pendingLoginReminders = Collections.emptyList();

    public AuthController(StudentRepository studentRepo, ReturnManagementService returnService) {
        this.studentRepo = studentRepo;
        this.returnService = returnService;
    }

    public User login(String identifierOrEmail, String plainPassword) {
        if (ValidationUtils.isBlank(identifierOrEmail) || ValidationUtils.isBlank(plainPassword)) {
            throw new IllegalArgumentException("Please enter both USN/Email and password.");
        }
        User user = studentRepo.findByLoginIdentifier(identifierOrEmail.trim())
                .orElseThrow(() -> new IllegalArgumentException("No account found with that USN or college email."));

        if (!PasswordUtils.verifyPassword(plainPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Incorrect password. Please try again.");
        }
        if (user.getStatus() == Enums.AccountStatus.SUSPENDED) {
            throw new IllegalStateException("This account is currently suspended. Contact the campus administrator.");
        }
        this.currentUser = user;
        if (user instanceof Student student) {
            this.pendingLoginReminders = returnService.evaluateLoginReminders(student.getId());
        } else {
            returnService.refreshOverdueStatuses();
            this.pendingLoginReminders = Collections.emptyList();
        }
        return user;
    }

    public Student registerStudent(String fullName, String usn, String email,
                                   String password, String confirmPassword,
                                   String department, int semester, String phone) {
        if (ValidationUtils.isBlank(fullName) || fullName.trim().length() < 2) {
            throw new IllegalArgumentException("Full name must be at least 2 characters.");
        }
        if (!ValidationUtils.isValidUsn(usn)) {
            throw new IllegalArgumentException("USN must be 4-20 alphanumeric characters (e.g., 1MS23CS045).");
        }
        if (!ValidationUtils.isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid college email address.");
        }
        if (!ValidationUtils.isStrongPassword(password)) {
            throw new IllegalArgumentException("Password must be at least 6 characters and contain letters and digits.");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password and confirmation do not match.");
        }
        if (ValidationUtils.isBlank(department)) {
            throw new IllegalArgumentException("Please select or enter a department.");
        }
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8.");
        }
        if (!ValidationUtils.isValidPhone(phone)) {
            throw new IllegalArgumentException("Please enter a valid 8-15 digit phone number.");
        }

        String cleanUsn = usn.trim().toUpperCase();
        String cleanEmail = email.trim().toLowerCase();
        if (studentRepo.existsUsnOrEmail(cleanUsn, cleanEmail)) {
            throw new IllegalArgumentException("An account with this USN or college email already exists.");
        }

        Student student = new Student(
                "STU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                fullName.trim(),
                cleanUsn,
                cleanEmail,
                PasswordUtils.hashPassword(password),
                department.trim(),
                semester,
                phone.trim()
        );
        studentRepo.saveStudent(student);
        return student;
    }

    public void updateProfile(User user, String fullName, String department, int semester,
                              String phone, boolean dueRemindersEnabled) {
        if (ValidationUtils.isBlank(fullName)) {
            throw new IllegalArgumentException("Full name cannot be empty.");
        }
        if (!ValidationUtils.isValidPhone(phone)) {
            throw new IllegalArgumentException("Please enter a valid phone number.");
        }
        user.setFullName(fullName.trim());
        user.setDepartment(department.trim());
        user.setPhoneNumber(phone.trim());
        if (user instanceof Student student) {
            if (semester < 1 || semester > 8) {
                throw new IllegalArgumentException("Semester must be between 1 and 8.");
            }
            student.setSemester(semester);
            student.setDueRemindersEnabled(dueRemindersEnabled);
            studentRepo.saveStudent(student);
        } else if (user instanceof Admin admin) {
            studentRepo.saveAdmin(admin);
        }
    }

    public void changePassword(User user, String currentPassword, String newPassword, String confirmPassword) {
        if (!PasswordUtils.verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (!ValidationUtils.isStrongPassword(newPassword)) {
            throw new IllegalArgumentException("New password must be at least 6 characters with letters and digits.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("New passwords do not match.");
        }
        user.setPasswordHash(PasswordUtils.hashPassword(newPassword));
        if (user instanceof Student student) {
            studentRepo.saveStudent(student);
        } else if (user instanceof Admin admin) {
            studentRepo.saveAdmin(admin);
        }
    }

    public void logout() {
        this.currentUser = null;
        this.pendingLoginReminders = Collections.emptyList();
    }

    public User getCurrentUser() { return currentUser; }

    public Student getCurrentStudent() {
        return currentUser instanceof Student s ? s : null;
    }

    public Admin getCurrentAdmin() {
        return currentUser instanceof Admin a ? a : null;
    }

    public List<String> consumeLoginReminders() {
        List<String> copy = List.copyOf(pendingLoginReminders);
        pendingLoginReminders = Collections.emptyList();
        return copy;
    }
}
