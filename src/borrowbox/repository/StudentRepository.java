package borrowbox.repository;

import borrowbox.model.Admin;
import borrowbox.model.Enums;
import borrowbox.model.Student;
import borrowbox.model.User;
import borrowbox.model.UserNotFoundException;
import borrowbox.util.DateUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repository managing persistent Student and Admin accounts.
 */
public class StudentRepository {
    private static final String STUDENTS_FILE = "students.csv";
    private static final String ADMINS_FILE = "admins.csv";

    private static final List<String> STUDENT_HEADERS = Arrays.asList(
            "id", "fullName", "usn", "email", "passwordHash", "department",
            "semester", "phoneNumber", "status", "trustScore",
            "totalBorrowed", "totalReturnedOnTime", "totalLateReturns",
            "totalFailedReturns", "totalLent", "averageRating", "reviewCount",
            "dueRemindersEnabled", "createdAt",
            "unresolvedCaseCount", "borrowingEligibility", "adminBorrowingRestricted", "adminRestrictionReason"
    );

    private static final List<String> ADMIN_HEADERS = Arrays.asList(
            "id", "fullName", "adminCode", "email", "passwordHash",
            "department", "phoneNumber", "designation", "status", "createdAt"
    );

    private final FileStorageManager storage;
    private final Map<String, Student> studentsById = new LinkedHashMap<>();
    private final Map<String, Admin> adminsById = new LinkedHashMap<>();

    public StudentRepository(FileStorageManager storage) {
        this.storage = storage;
        reload();
    }

    public synchronized void reload() {
        studentsById.clear();
        adminsById.clear();

        for (List<String> row : storage.readCsv(STUDENTS_FILE)) {
            if (row.size() < 5) continue;
            Student s = new Student();
            s.setId(FileStorageManager.col(row, 0));
            s.setFullName(FileStorageManager.col(row, 1));
            s.setUsn(FileStorageManager.col(row, 2));
            s.setEmail(FileStorageManager.col(row, 3));
            s.setPasswordHash(FileStorageManager.col(row, 4));
            s.setDepartment(FileStorageManager.col(row, 5));
            s.setSemester(FileStorageManager.colInt(row, 6, 3));
            s.setPhoneNumber(FileStorageManager.col(row, 7));
            String st = FileStorageManager.col(row, 8);
            s.setStatus("SUSPENDED".equalsIgnoreCase(st) ? Enums.AccountStatus.SUSPENDED : Enums.AccountStatus.ACTIVE);
            s.setTrustScore(FileStorageManager.colInt(row, 9, Student.DEFAULT_TRUST_SCORE));
            s.setTotalBorrowed(FileStorageManager.colInt(row, 10, 0));
            s.setTotalReturnedOnTime(FileStorageManager.colInt(row, 11, 0));
            s.setTotalLateReturns(FileStorageManager.colInt(row, 12, 0));
            s.setTotalFailedReturns(FileStorageManager.colInt(row, 13, 0));
            s.setTotalLent(FileStorageManager.colInt(row, 14, 0));
            s.setAverageRating(FileStorageManager.colDouble(row, 15, 0.0));
            s.setReviewCount(FileStorageManager.colInt(row, 16, 0));
            s.setDueRemindersEnabled(FileStorageManager.colBool(row, 17, true));
            s.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(row, 18)));
            s.setUnresolvedCaseCount(FileStorageManager.colInt(row, 19, 0));
            s.setBorrowingEligibility(Enums.BorrowingEligibility.fromText(FileStorageManager.col(row, 20)));
            s.setAdminBorrowingRestricted(FileStorageManager.colBool(row, 21, false));
            s.setAdminRestrictionReason(FileStorageManager.col(row, 22));
            if (!s.getId().isBlank()) {
                studentsById.put(s.getId(), s);
            }
        }

        for (List<String> row : storage.readCsv(ADMINS_FILE)) {
            if (row.size() < 5) continue;
            Admin a = new Admin();
            a.setId(FileStorageManager.col(row, 0));
            a.setFullName(FileStorageManager.col(row, 1));
            a.setIdentifier(FileStorageManager.col(row, 2));
            a.setEmail(FileStorageManager.col(row, 3));
            a.setPasswordHash(FileStorageManager.col(row, 4));
            a.setDepartment(FileStorageManager.col(row, 5));
            a.setPhoneNumber(FileStorageManager.col(row, 6));
            a.setDesignation(FileStorageManager.col(row, 7));
            String st = FileStorageManager.col(row, 8);
            a.setStatus("SUSPENDED".equalsIgnoreCase(st) ? Enums.AccountStatus.SUSPENDED : Enums.AccountStatus.ACTIVE);
            a.setCreatedAt(DateUtils.parseDateTime(FileStorageManager.col(row, 9)));
            if (!a.getId().isBlank()) {
                adminsById.put(a.getId(), a);
            }
        }
    }

    public synchronized void saveAll() {
        List<List<String>> studentRows = new ArrayList<>();
        for (Student s : studentsById.values()) {
            studentRows.add(Arrays.asList(
                    s.getId(), s.getFullName(), s.getUsn(), s.getEmail(), s.getPasswordHash(),
                    s.getDepartment(), String.valueOf(s.getSemester()), s.getPhoneNumber(),
                    s.getStatus().name(), String.valueOf(s.getTrustScore()),
                    String.valueOf(s.getTotalBorrowed()), String.valueOf(s.getTotalReturnedOnTime()),
                    String.valueOf(s.getTotalLateReturns()), String.valueOf(s.getTotalFailedReturns()),
                    String.valueOf(s.getTotalLent()), String.format("%.2f", s.getAverageRating()),
                    String.valueOf(s.getReviewCount()), String.valueOf(s.isDueRemindersEnabled()),
                    DateUtils.toStorageDateTime(s.getCreatedAt()),
                    String.valueOf(s.getUnresolvedCaseCount()),
                    s.getBorrowingEligibility().name(),
                    String.valueOf(s.isAdminBorrowingRestricted()),
                    s.getAdminRestrictionReason()
            ));
        }
        storage.writeCsv(STUDENTS_FILE, STUDENT_HEADERS, studentRows);

        List<List<String>> adminRows = new ArrayList<>();
        for (Admin a : adminsById.values()) {
            adminRows.add(Arrays.asList(
                    a.getId(), a.getFullName(), a.getIdentifier(), a.getEmail(), a.getPasswordHash(),
                    a.getDepartment(), a.getPhoneNumber(), a.getDesignation(),
                    a.getStatus().name(), DateUtils.toStorageDateTime(a.getCreatedAt())
            ));
        }
        storage.writeCsv(ADMINS_FILE, ADMIN_HEADERS, adminRows);
    }

    public synchronized void saveStudent(Student student) {
        studentsById.put(student.getId(), student);
        saveAll();
    }

    public synchronized void saveAdmin(Admin admin) {
        adminsById.put(admin.getId(), admin);
        saveAll();
    }

    public synchronized List<Student> findAllStudents() {
        return new ArrayList<>(studentsById.values());
    }

    public synchronized List<Admin> findAllAdmins() {
        return new ArrayList<>(adminsById.values());
    }

    public synchronized Optional<Student> findStudentById(String id) {
        return Optional.ofNullable(studentsById.get(id));
    }

    public synchronized Student requireStudentById(String id) throws UserNotFoundException {
        Student s = studentsById.get(id);
        if (s == null) {
            throw new UserNotFoundException("Student account not found for ID: " + id);
        }
        return s;
    }

    public synchronized Optional<User> findByLoginIdentifier(String identifierOrEmail) {
        if (identifierOrEmail == null) return Optional.empty();
        String key = identifierOrEmail.trim().toLowerCase();
        for (Student s : studentsById.values()) {
            if (s.getUsn().equalsIgnoreCase(key) || s.getEmail().equalsIgnoreCase(key)) {
                return Optional.of(s);
            }
        }
        for (Admin a : adminsById.values()) {
            if (a.getIdentifier().equalsIgnoreCase(key) || a.getEmail().equalsIgnoreCase(key)) {
                return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    public synchronized Optional<User> findUserById(String id) {
        if (studentsById.containsKey(id)) return Optional.of(studentsById.get(id));
        if (adminsById.containsKey(id)) return Optional.of(adminsById.get(id));
        return Optional.empty();
    }

    public synchronized boolean existsUsnOrEmail(String usn, String email) {
        for (Student s : studentsById.values()) {
            if (s.getUsn().equalsIgnoreCase(usn) || s.getEmail().equalsIgnoreCase(email)) {
                return true;
            }
        }
        for (Admin a : adminsById.values()) {
            if (a.getIdentifier().equalsIgnoreCase(usn) || a.getEmail().equalsIgnoreCase(email)) {
                return true;
            }
        }
        return false;
    }

    public synchronized List<Student> searchStudents(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<Student> result = new ArrayList<>();
        for (Student s : studentsById.values()) {
            if (q.isEmpty()
                    || s.getUsn().toLowerCase().contains(q)
                    || s.getFullName().toLowerCase().contains(q)
                    || s.getEmail().toLowerCase().contains(q)
                    || s.getDepartment().toLowerCase().contains(q)) {
                result.add(s);
            }
        }
        return result;
    }
}
