package borrowbox.service;

import borrowbox.controller.*;
import borrowbox.model.*;
import borrowbox.repository.*;
import borrowbox.util.PasswordUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Central dependency container and background lifecycle coordinator for BorrowBox.
 */
public class DataContext {
    private final FileStorageManager storageManager;
    private final StudentRepository studentRepository;
    private final ItemRepository itemRepository;
    private final TransactionRepository transactionRepository;
    private final AgreementRepository agreementRepository;
    private final FineRepository fineRepository;
    private final PaymentRepository paymentRepository;
    private final CaseRepository caseRepository;
    private final CaseAuditRepository caseAuditRepository;

    private final NotificationService notificationService;
    private final CaseNotificationService caseNotificationService;
    private final CompensationService compensationService;
    private final AgreementService agreementService;
    private final TrustScoreService trustScoreService;
    private final FineManagementService fineManagementService;
    private final DamageManagementService damageManagementService;
    private final PaymentSimulationService paymentSimulationService;
    private final BorrowingEligibilityService borrowingEligibilityService;
    private final CaseManagementService caseManagementService;
    private final AchievementService achievementService;
    private final AvailabilityService availabilityService;
    private final HandoverService handoverService;
    private final ReturnManagementService returnManagementService;
    private final RecommendationService recommendationService;

    private final AuthController authController;
    private final ItemController itemController;
    private final BorrowController borrowController;
    private final AdminController adminController;
    private final CommunityController communityController;

    private final ScheduledExecutorService backgroundScheduler;

    public DataContext() {
        this(resolveDefaultDataDirectory());
    }

    private static Path resolveDefaultDataDirectory() {
        Path cwd = Paths.get(".").toAbsolutePath().normalize();
        if (cwd.getNameCount() > 0 && Files.isWritable(cwd)) {
            return cwd.resolve("data");
        }
        return Paths.get(System.getProperty("user.home"), "BorrowBoxData");
    }

    public DataContext(Path dataDirectory) {
        this.storageManager = new FileStorageManager(dataDirectory);
        this.studentRepository = new StudentRepository(storageManager);
        this.itemRepository = new ItemRepository(storageManager);
        this.transactionRepository = new TransactionRepository(storageManager);
        this.agreementRepository = new AgreementRepository(storageManager);
        this.fineRepository = new FineRepository(storageManager);
        this.paymentRepository = new PaymentRepository(storageManager);
        this.caseRepository = new CaseRepository(storageManager);
        this.caseAuditRepository = new CaseAuditRepository(storageManager);

        this.notificationService = new NotificationService(transactionRepository);
        this.caseNotificationService = new CaseNotificationService(notificationService);
        this.compensationService = new CompensationService(fineRepository);
        this.agreementService = new AgreementService(
                agreementRepository, transactionRepository, studentRepository,
                compensationService, caseNotificationService);
        this.trustScoreService = new TrustScoreService(studentRepository, transactionRepository);
        this.fineManagementService = new FineManagementService(
                fineRepository, transactionRepository, itemRepository, agreementRepository,
                compensationService, trustScoreService, caseNotificationService);
        this.damageManagementService = new DamageManagementService(
                transactionRepository, itemRepository, fineManagementService,
                trustScoreService, caseNotificationService);
        this.paymentSimulationService = new PaymentSimulationService(
                paymentRepository, fineRepository, transactionRepository, caseNotificationService);
        this.borrowingEligibilityService = new BorrowingEligibilityService(
                caseRepository, studentRepository, caseNotificationService);
        this.caseManagementService = new CaseManagementService(
                caseRepository, caseAuditRepository, transactionRepository, agreementRepository,
                studentRepository, itemRepository, fineRepository, fineManagementService,
                damageManagementService, trustScoreService, borrowingEligibilityService,
                caseNotificationService);
        this.achievementService = new AchievementService(transactionRepository, itemRepository, notificationService);
        this.availabilityService = new AvailabilityService(transactionRepository);
        this.handoverService = new HandoverService(transactionRepository, itemRepository, notificationService);
        this.returnManagementService = new ReturnManagementService(
                transactionRepository, studentRepository, itemRepository,
                trustScoreService, achievementService, notificationService);
        this.returnManagementService.setFineManagementService(fineManagementService);
        this.recommendationService = new RecommendationService(itemRepository, transactionRepository);

        this.authController = new AuthController(studentRepository, returnManagementService);
        this.itemController = new ItemController(itemRepository, achievementService, availabilityService);
        this.borrowController = new BorrowController(
                transactionRepository, itemRepository, studentRepository,
                availabilityService, handoverService, returnManagementService, notificationService);
        this.borrowController.setAgreementService(agreementService);
        this.borrowController.setEligibilityService(borrowingEligibilityService);
        this.adminController = new AdminController(
                studentRepository, itemRepository, transactionRepository,
                returnManagementService, notificationService);
        this.adminController.setExpansionRepositories(fineRepository, caseRepository);
        this.communityController = new CommunityController(
                transactionRepository, itemRepository, studentRepository, notificationService);

        seedDemoDataIfEmpty();
        this.returnManagementService.refreshOverdueStatuses();

        this.backgroundScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "BorrowBox-Background-Monitor");
            t.setDaemon(true);
            return t;
        });
        this.backgroundScheduler.scheduleAtFixedRate(() -> {
            try {
                returnManagementService.refreshOverdueStatuses();
                caseManagementService.flagTimedOutCasesForAdminReview();
            } catch (Exception ignored) {
            }
        }, 60, 60, TimeUnit.SECONDS);
    }

    private void seedDemoDataIfEmpty() {
        if (!studentRepository.findAllAdmins().isEmpty() || !studentRepository.findAllStudents().isEmpty()) {
            return;
        }

        // Clearly identified demo admin & student records for immediate testing
        Admin admin = new Admin(
                "ADM-0001", "Dr. Meera Kulkarni", "ADMIN01", "admin@campus.edu",
                PasswordUtils.hashPassword("Admin@123"), "Administration", "9876543210", "Campus Coordinator"
        );
        studentRepository.saveAdmin(admin);

        Student aarav = new Student("STU-0001", "Aarav Sharma", "1MS23CS001", "aarav@campus.edu",
                PasswordUtils.hashPassword("Pass@123"), "Computer Science", 3, "9845011223");
        aarav.setTrustScore(96);
        aarav.setTotalBorrowed(2);
        aarav.setTotalReturnedOnTime(2);
        aarav.setTotalLent(1);

        Student diya = new Student("STU-0002", "Diya Nair", "1MS23EC014", "diya@campus.edu",
                PasswordUtils.hashPassword("Pass@123"), "Electronics & Comm.", 3, "9845022334");
        diya.setTrustScore(100);
        diya.setTotalBorrowed(1);
        diya.setTotalReturnedOnTime(1);
        diya.setTotalLent(2);

        Student rohan = new Student("STU-0003", "Rohan Verma", "1MS23ME022", "rohan@campus.edu",
                PasswordUtils.hashPassword("Pass@123"), "Mechanical Engg.", 5, "9845033445");
        rohan.setTrustScore(92);

        studentRepository.saveStudent(aarav);
        studentRepository.saveStudent(diya);
        studentRepository.saveStudent(rohan);

        Item i1 = new Item("ITM-1001", "Casio fx-991EX Scientific Calculator", Enums.ItemCategory.CALCULATORS,
                "Original ClassWiz calculator, ideal for engineering math and circuit analysis exams.",
                Enums.ItemCondition.LIKE_NEW, true, diya.getId(), diya.getFullName(), diya.getDepartment(), 7);
        i1.setBorrowCount(4);
        i1.setAverageRating(4.8);
        i1.setReviewCount(1);
        i1.setDeclaredReplacementValue(800.0);

        Item i2 = new Item("ITM-1002", "Data Structures & Algorithms in Java (Notes + Lab Manual)", Enums.ItemCategory.BOOKS_NOTES,
                "Complete 3rd semester VTU handwritten notes, solved question papers, and lab programs.",
                Enums.ItemCondition.GOOD, true, aarav.getId(), aarav.getFullName(), aarav.getDepartment(), 14);
        i2.setBorrowCount(6);
        i2.setAverageRating(5.0);
        i2.setReviewCount(1);
        i2.setDeclaredReplacementValue(250.0);

        Item i3 = new Item("ITM-1003", "Arduino Uno Starter Kit & Breadboard", Enums.ItemCategory.LAB_EQUIPMENT,
                "Includes Uno R3 board, USB cable, jumper wires, ultrasonic sensor, and 830-pin breadboard.",
                Enums.ItemCondition.GOOD, true, diya.getId(), diya.getFullName(), diya.getDepartment(), 10);
        i3.setBorrowCount(3);
        i3.setDeclaredReplacementValue(1200.0);

        Item i4 = new Item("ITM-1004", "Engineering Drawing Mini-Drafter & Roller Scale", Enums.ItemCategory.STATIONERY,
                "Precision mini-drafter with carrying pouch for CAED and machine drawing labs.",
                Enums.ItemCondition.LIKE_NEW, true, rohan.getId(), rohan.getFullName(), rohan.getDepartment(), 5);
        i4.setBorrowCount(2);
        i4.setDeclaredReplacementValue(450.0);

        Item i5 = new Item("ITM-1005", "Yonex Graphite Badminton Racket (Pair)", Enums.ItemCategory.SPORTS_EQUIPMENT,
                "Lightweight aluminum-graphite rackets with protective cover for evening hostel matches.",
                Enums.ItemCondition.GOOD, true, rohan.getId(), rohan.getFullName(), rohan.getDepartment(), 4);
        i5.setBorrowCount(5);
        i5.setDeclaredReplacementValue(1500.0);

        Item i6 = new Item("ITM-1006", "White Cotton Lab Coat (Size M)", Enums.ItemCategory.CLOTHING,
                "Clean, freshly pressed chemistry & workshop lab apron.",
                Enums.ItemCondition.LIKE_NEW, true, aarav.getId(), aarav.getFullName(), aarav.getDepartment(), 3);
        i6.setBorrowCount(1);
        i6.setDeclaredReplacementValue(350.0);

        itemRepository.saveItem(i1);
        itemRepository.saveItem(i2);
        itemRepository.saveItem(i3);
        itemRepository.saveItem(i4);
        itemRepository.saveItem(i5);
        itemRepository.saveItem(i6);

        // One completed demo transaction + review
        BorrowRequest completedReq = new BorrowRequest("REQ-9001", i1.getId(), i1.getName(),
                aarav.getId(), aarav.getFullName(), diya.getId(), diya.getFullName(),
                LocalDate.now().minusDays(9), LocalDate.now().minusDays(4), "Internal assessment test");
        completedReq.setStatus(Enums.BorrowStatus.ACCEPTED);
        transactionRepository.addRequest(completedReq);

        BorrowTransaction completedTx = new BorrowTransaction();
        completedTx.setId("TXN-9001");
        completedTx.setRequestId(completedReq.getId());
        completedTx.setItemId(i1.getId());
        completedTx.setItemName(i1.getName());
        completedTx.setBorrowerId(aarav.getId());
        completedTx.setBorrowerName(aarav.getFullName());
        completedTx.setOwnerId(diya.getId());
        completedTx.setOwnerName(diya.getFullName());
        completedTx.setStartDate(LocalDate.now().minusDays(9));
        completedTx.setDueDate(LocalDate.now().minusDays(4));
        completedTx.setActualReturnDate(LocalDate.now().minusDays(5));
        completedTx.setStatus(Enums.BorrowStatus.RETURNED);
        completedTx.setPickupLocation("ECE Block Atrium");
        completedTx.setHandoverCode("BB-DEMO91");
        completedTx.setOwnerHandoverConfirmed(true);
        completedTx.setBorrowerHandoverConfirmed(true);
        completedTx.setTrustScoreProcessed(true);
        completedTx.setReturnNotes("Returned in spotless condition.");
        transactionRepository.addTransaction(completedTx);
        BorrowingAgreement demoAg1 = agreementService.createAgreementForTransaction(completedTx, i1);
        agreementService.acceptAgreement(demoAg1.getAgreementId(), aarav.getId(), true);

        // One active demo borrowing due tomorrow (demonstrates 24h reminder on login)
        BorrowRequest activeReq = new BorrowRequest("REQ-9002", i3.getId(), i3.getName(),
                aarav.getId(), aarav.getFullName(), diya.getId(), diya.getFullName(),
                LocalDate.now().minusDays(3), LocalDate.now().plusDays(1), "IoT mini project prototyping");
        activeReq.setStatus(Enums.BorrowStatus.ACCEPTED);
        transactionRepository.addRequest(activeReq);

        BorrowTransaction activeTx = new BorrowTransaction();
        activeTx.setId("TXN-9002");
        activeTx.setRequestId(activeReq.getId());
        activeTx.setItemId(i3.getId());
        activeTx.setItemName(i3.getName());
        activeTx.setBorrowerId(aarav.getId());
        activeTx.setBorrowerName(aarav.getFullName());
        activeTx.setOwnerId(diya.getId());
        activeTx.setOwnerName(diya.getFullName());
        activeTx.setStartDate(LocalDate.now().minusDays(3));
        activeTx.setDueDate(LocalDate.now().plusDays(1));
        activeTx.setStatus(Enums.BorrowStatus.BORROWED);
        activeTx.setPickupLocation("Central Library Steps");
        activeTx.setHandoverCode("BB-IOT402");
        activeTx.setOwnerHandoverConfirmed(true);
        activeTx.setBorrowerHandoverConfirmed(true);
        transactionRepository.addTransaction(activeTx);
        BorrowingAgreement demoAg2 = agreementService.createAgreementForTransaction(activeTx, i3);
        agreementService.acceptAgreement(demoAg2.getAgreementId(), aarav.getId(), true);

        // Demo pending request for Aarav's book from Rohan
        BorrowRequest pendingReq = new BorrowRequest("REQ-9003", i2.getId(), i2.getName(),
                rohan.getId(), rohan.getFullName(), aarav.getId(), aarav.getFullName(),
                LocalDate.now().plusDays(1), LocalDate.now().plusDays(5), "Preparing for DSA module quiz");
        transactionRepository.addRequest(pendingReq);

        // Demo trust score entry & achievements
        transactionRepository.addTrustEntry(new TrustScoreEntry(
                "TST-9001", aarav.getId(), completedTx.getId(), 5, 96,
                "On-time return of " + i1.getName()
        ));
        achievementService.evaluateAndUnlock(aarav);
        achievementService.evaluateAndUnlock(diya);

        // Demo Lost & Found entry
        LostFoundReport lf = new LostFoundReport();
        lf.setId("LFR-9001");
        lf.setReporterId(diya.getId());
        lf.setReporterName(diya.getFullName());
        lf.setReportType(Enums.LostFoundType.FOUND);
        lf.setItemName("Silver SanDisk 32GB Pendrive");
        lf.setCategory(Enums.ItemCategory.ACCESSORIES);
        lf.setDescription("Found near CSE Lab 2 desk row B after afternoon session.");
        lf.setIncidentDate(LocalDate.now().minusDays(1));
        lf.setLocation("CSE Lab 2");
        lf.setContactInfo("diya@campus.edu / 9845022334");
        transactionRepository.addLostFoundReport(lf);

        notificationService.send(aarav, Enums.NotificationType.BORROW_REQUEST,
                "New Borrow Request",
                rohan.getFullName() + " requested \"" + i2.getName() + "\".",
                pendingReq.getId());
    }

    public void shutdown() {
        backgroundScheduler.shutdownNow();
    }

    public StudentRepository getStudentRepository() { return studentRepository; }
    public ItemRepository getItemRepository() { return itemRepository; }
    public TransactionRepository getTransactionRepository() { return transactionRepository; }
    public AgreementRepository getAgreementRepository() { return agreementRepository; }
    public FineRepository getFineRepository() { return fineRepository; }
    public PaymentRepository getPaymentRepository() { return paymentRepository; }
    public CaseRepository getCaseRepository() { return caseRepository; }
    public CaseAuditRepository getCaseAuditRepository() { return caseAuditRepository; }
    public NotificationService getNotificationService() { return notificationService; }
    public CaseNotificationService getCaseNotificationService() { return caseNotificationService; }
    public CompensationService getCompensationService() { return compensationService; }
    public AgreementService getAgreementService() { return agreementService; }
    public TrustScoreService getTrustScoreService() { return trustScoreService; }
    public FineManagementService getFineManagementService() { return fineManagementService; }
    public DamageManagementService getDamageManagementService() { return damageManagementService; }
    public PaymentSimulationService getPaymentSimulationService() { return paymentSimulationService; }
    public BorrowingEligibilityService getBorrowingEligibilityService() { return borrowingEligibilityService; }
    public CaseManagementService getCaseManagementService() { return caseManagementService; }
    public AchievementService getAchievementService() { return achievementService; }
    public AvailabilityService getAvailabilityService() { return availabilityService; }
    public HandoverService getHandoverService() { return handoverService; }
    public ReturnManagementService getReturnManagementService() { return returnManagementService; }
    public RecommendationService getRecommendationService() { return recommendationService; }

    public AuthController getAuthController() { return authController; }
    public ItemController getItemController() { return itemController; }
    public BorrowController getBorrowController() { return borrowController; }
    public AdminController getAdminController() { return adminController; }
    public CommunityController getCommunityController() { return communityController; }
}
