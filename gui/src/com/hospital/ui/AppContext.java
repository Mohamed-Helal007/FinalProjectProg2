package com.hospital.ui;

import com.hospital.billing.*;
import com.hospital.clinical.*;
import com.hospital.clinical.event.*;
import com.hospital.core.TransactionCoordinator;
import com.hospital.patient.*;
import com.hospital.persistence.*;
import com.hospital.reporting.*;
import com.hospital.scheduling.*;
import com.hospital.security.*;
import com.hospital.validation.*;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Central application context that wires the unmodified Smart Hospital backend
 * services, CSV repositories, RBAC security proxy, event bus, and facade.
 *
 * Uses a dedicated data directory (gui/data) so the original project files and
 * CSV placeholders remain completely untouched.
 */
public final class AppContext {

    public final Path dataDir;
    public final Clock clock;

    // Repositories
    public final CsvUserRepository userRepo;
    public final CsvPatientRepository patientRepo;
    public final CsvDepartmentRepository departmentRepo;
    public final CsvDoctorRepository doctorRepo;
    public final CsvAppointmentRepository appointmentRepo;
    public final CsvQueueRepository queueRepo;
    public final CsvConsultationRepository consultationRepo;
    public final CsvMedicalRecordRepository medicalRecordRepo;
    public final CsvLabTestRepository labTestRepo;
    public final CsvMedicationRepository medicationRepo;
    public final CsvPrescriptionRepository prescriptionRepo;
    public final CsvDispenseRepository dispenseRepo;
    public final CsvInvoiceRepository invoiceRepo;
    public final CsvPaymentRepository paymentRepo;
    public final CsvActivityLogRepository activityLogRepo;

    // Security & Events
    public final DefaultUserFactory userFactory;
    public final AuthService authService;
    public final AuthorizedServiceProxy authProxy;
    public final HospitalEventBus eventBus;
    public final LowStockObserver lowStockObserver;
    public final ActivityLogObserver activityLogObserver;

    // Services & Facade
    public final PatientService patientService;
    public final PatientDirectoryService patientDirectoryService;
    public final DoctorDepartmentService doctorDepartmentService;
    public final AppointmentService appointmentService;
    public final QueueService queueService;
    public final ConsultationService consultationService;
    public final PharmacyService pharmacyService;
    public final BillingService billingService;
    public final DashboardService dashboardService;
    public final ReportService reportService;
    public final HospitalBackendFacade facade;

    // Pricing defaults used by BillingServiceImpl
    public final BigDecimal defaultDiscountRate = new BigDecimal("0.05");
    public final BigDecimal defaultServiceFee = new BigDecimal("25.00");

    // Current state
    private UserSession currentSession;
    private String currentStrategyName = "Urgency Triage";
    private final List<Consumer<HospitalEvent>> uiEventListeners = new CopyOnWriteArrayList<>();

    public AppContext() {
        this(resolveDataDir());
    }

    public AppContext(Path dataDir) {
        this.dataDir = dataDir.toAbsolutePath().normalize();
        this.clock = Clock.systemDefaultZone();

        this.userFactory = new DefaultUserFactory();

        // Wire all CSV repositories (separate directory keeps original data/ untouched)
        this.userRepo = new CsvUserRepository(this.dataDir.resolve("users.csv"), userFactory);
        this.patientRepo = new CsvPatientRepository(this.dataDir.resolve("patients.csv"));
        this.departmentRepo = new CsvDepartmentRepository(this.dataDir);
        this.doctorRepo = new CsvDoctorRepository(this.dataDir);
        this.appointmentRepo = new CsvAppointmentRepository(this.dataDir);
        this.queueRepo = new CsvQueueRepository(this.dataDir);
        this.consultationRepo = new CsvConsultationRepository(this.dataDir.resolve("consultations.csv"));
        this.medicalRecordRepo = new CsvMedicalRecordRepository(this.dataDir.resolve("medical_records.csv"));
        this.labTestRepo = new CsvLabTestRepository(this.dataDir.resolve("lab_tests.csv"));
        this.medicationRepo = new CsvMedicationRepository(this.dataDir.resolve("medications.csv"));
        this.prescriptionRepo = new CsvPrescriptionRepository(this.dataDir.resolve("prescriptions.csv"));
        this.dispenseRepo = new CsvDispenseRepository(this.dataDir.resolve("dispense_records.csv"));
        this.invoiceRepo = new CsvInvoiceRepository(this.dataDir.resolve("invoices.csv"));
        this.paymentRepo = new CsvPaymentRepository(this.dataDir.resolve("payments.csv"));
        this.activityLogRepo = new CsvActivityLogRepository(this.dataDir.resolve("activity_logs.csv"));

        // Event bus & observers
        this.eventBus = new HospitalEventBus();
        this.lowStockObserver = new LowStockObserver();
        this.activityLogObserver = new ActivityLogObserver(activityLogRepo);

        // Subscribe exact event classes (HospitalEventBus dispatches by exact class)
        eventBus.subscribe(lowStockObserver);
        eventBus.subscribe(new DomainEventListener<LowStockEvent>() {
            @Override
            public void onEvent(LowStockEvent event) {
                activityLogObserver.onEvent(event);
                dispatchUiEvent(event);
            }

            @Override
            public Class<LowStockEvent> getEventType() {
                return LowStockEvent.class;
            }
        });
        eventBus.subscribe(new DomainEventListener<SchedulingEvent>() {
            @Override
            public void onEvent(SchedulingEvent event) {
                activityLogObserver.onEvent(event);
                dispatchUiEvent(event);
            }

            @Override
            public Class<SchedulingEvent> getEventType() {
                return SchedulingEvent.class;
            }
        });

        // Auth & RBAC proxy
        this.authService = new AuthService(userRepo, userFactory, new UserValidator());
        this.authProxy = new AuthorizedServiceProxy(authService);

        // Patient history provider bridging real repos
        PatientHistoryProvider historyProvider = new PatientHistoryProvider() {
            @Override
            public List<String> getMedicalHistorySummaries(String patientId) {
                List<String> out = new ArrayList<>();
                for (MedicalRecord r : medicalRecordRepo.findAll()) {
                    if (patientId.equals(r.getPatientId())) {
                        String dt = r.getRecordedAt() != null ? r.getRecordedAt().toLocalDate().toString() : "N/A";
                        out.add(r.getRecordId() + " | " + dt + " | " + r.getSummary() + " (" + r.getConsultationId() + ")");
                    }
                }
                return out;
            }

            @Override
            public List<String> getAppointmentSummaries(String patientId) {
                List<String> out = new ArrayList<>();
                for (Appointment a : appointmentRepo.findAll()) {
                    if (patientId.equals(a.getPatientId())) {
                        String docName = doctorRepo.findById(a.getDoctorId()).map(Doctor::getFullName).orElse(a.getDoctorId());
                        out.add(a.getId() + " | " + a.getDateTime().toString().replace('T', ' ') + " | " + docName + " [" + a.getStatus() + "]");
                    }
                }
                return out;
            }

            @Override
            public List<String> getInvoiceSummaries(String patientId) {
                List<String> out = new ArrayList<>();
                for (Invoice inv : invoiceRepo.findAll()) {
                    if (patientId.equals(inv.getPatientId())) {
                        out.add(inv.getInvoiceId() + " | Total EGP " + inv.getTotalAmount().toPlainString()
                                + " | Paid EGP " + inv.getPaidAmount().toPlainString() + " [" + inv.getStatus() + "]");
                    }
                }
                return out;
            }
        };

        // Dedicated transaction coordinators prevent BillingServiceImpl (which omits commit())
        // from leaving active state on the clinical/pharmacy coordinator.
        TransactionCoordinator consultationTx = new TransactionCoordinator();
        TransactionCoordinator pharmacyTx = new TransactionCoordinator();
        TransactionCoordinator billingTx = new TransactionCoordinator();

        this.patientService = new PatientServiceImpl(patientRepo, new PatientValidator(), historyProvider);
        this.patientDirectoryService = new PatientDirectoryServiceImpl(patientRepo);
        this.doctorDepartmentService = new DoctorDepartmentServiceImpl(departmentRepo, doctorRepo, new DoctorValidator());
        this.appointmentService = new AppointmentServiceImpl(
                appointmentRepo,
                queueRepo,
                doctorDepartmentService,
                pid -> patientRepo.findById(pid).map(p -> p.getStatus() == PatientStatus.ACTIVE).orElse(false),
                clock
        );
        this.queueService = new QueueServiceImpl(
                queueRepo,
                appointmentRepo,
                new UrgencyTriageStrategy(),
                eventBus,
                clock
        );
        this.consultationService = new ConsultationServiceImpl(
                consultationRepo,
                medicalRecordRepo,
                appointmentRepo,
                queueRepo,
                appointmentService,
                queueService,
                new ConsultationValidator(),
                consultationTx
        );
        this.pharmacyService = new PharmacyServiceImpl(
                medicationRepo,
                prescriptionRepo,
                dispenseRepo,
                new PrescriptionValidator(),
                pharmacyTx,
                eventBus
        );
        this.billingService = new BillingServiceImpl(
                invoiceRepo,
                paymentRepo,
                new com.hospital.billing.PaymentValidator(),
                billingTx,
                defaultDiscountRate,
                defaultServiceFee
        );
        this.dashboardService = new DashboardServiceImpl(
                patientRepo,
                appointmentRepo,
                queueRepo,
                consultationRepo,
                invoiceRepo,
                medicationRepo,
                doctorRepo,
                activityLogRepo
        );
        this.reportService = new ReportServiceImpl(invoiceRepo);
        this.facade = new HospitalBackendFacade(billingService, dashboardService, reportService, eventBus, activityLogObserver);

        seedIfEmpty();
    }

    private static Path resolveDataDir() {
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        if (cwd.getFileName() != null && cwd.getFileName().toString().equalsIgnoreCase("gui")) {
            return cwd.resolve("data");
        }
        return cwd.resolve("gui").resolve("data");
    }

    public UserSession getCurrentSession() {
        return currentSession;
    }

    public void setCurrentSession(UserSession session) {
        this.currentSession = session;
    }

    public boolean hasPermission(Permission p) {
        return currentSession != null && currentSession.isValid() && currentSession.getUser().hasPermission(p);
    }

    public String getCurrentStrategyName() {
        return currentStrategyName;
    }

    public void setQueueStrategy(String name) {
        switch (name) {
            case "FIFO" -> {
                queueService.setStrategy(new FifoQueueStrategy());
                currentStrategyName = "FIFO";
            }
            case "Appointment Slot" -> {
                queueService.setStrategy(new AppointmentSlotPriorityStrategy(
                        aid -> appointmentRepo.findById(aid).map(Appointment::getDateTime).orElse(LocalDateTime.MAX)
                ));
                currentStrategyName = "Appointment Slot";
            }
            default -> {
                queueService.setStrategy(new UrgencyTriageStrategy());
                currentStrategyName = "Urgency Triage";
            }
        }
        logAudit("STRATEGY_CHANGED", "Queue sorting strategy set to " + currentStrategyName);
    }

    public void addUiEventListener(Consumer<HospitalEvent> listener) {
        uiEventListeners.add(listener);
    }

    private void dispatchUiEvent(HospitalEvent event) {
        for (Consumer<HospitalEvent> listener : uiEventListeners) {
            try {
                listener.accept(event);
            } catch (Exception ignored) {
            }
        }
    }

    public void logAudit(String eventType, String summary) {
        int next = activityLogRepo.findAll().size() + 1;
        String id = String.format("LOG-%04d", next);
        String actor = currentSession != null ? currentSession.getUser().getUsername() : "SYSTEM";
        activityLogRepo.save(new ActivityLogEntry(id, eventType, actor, summary, LocalDateTime.now()));
    }

    public String getPatientName(String patientId) {
        if (patientId == null) return "-";
        return patientRepo.findById(patientId).map(Patient::getFullName).orElse(patientId);
    }

    public String getDoctorName(String doctorId) {
        if (doctorId == null) return "-";
        return doctorRepo.findById(doctorId).map(Doctor::getFullName).orElse(doctorId);
    }

    public String getDepartmentName(String deptId) {
        if (deptId == null) return "-";
        return departmentRepo.findById(deptId).map(Department::getName).orElse(deptId);
    }

    public String getMedicationName(String medId) {
        if (medId == null) return "-";
        return medicationRepo.findById(medId).map(Medication::getName).orElse(medId);
    }

    public List<LowStockEvent> getCurrentLowStockAlerts() {
        List<LowStockEvent> alerts = new ArrayList<>();
        for (Medication med : medicationRepo.findAll()) {
            if (med.getStockStatus() != StockStatus.IN_STOCK) {
                alerts.add(new LowStockEvent(med.getMedicationId(), med.getName(), med.getStockQty(), med.getReorderThreshold()));
            }
        }
        return alerts;
    }

    public Map<String, Integer> getRemainingPrescriptionQty(Prescription rx) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (PrescriptionItem item : rx.getItems()) {
            if (item.getRemainingQty() > 0) {
                out.put(item.getMedicationId(), item.getRemainingQty());
            }
        }
        return out;
    }

    public int countPendingPrescriptions() {
        int count = 0;
        for (Prescription rx : prescriptionRepo.findAll()) {
            if (rx.getStatus() == PrescriptionStatus.PENDING || rx.getStatus() == PrescriptionStatus.PARTIALLY_DISPENSED) {
                count++;
            }
        }
        return count;
    }

    public int countWaitingQueueToday() {
        LocalDate today = LocalDate.now(clock);
        int count = 0;
        for (QueueEntry e : queueRepo.findAll()) {
            if (e.getCheckInTime() != null && e.getCheckInTime().toLocalDate().equals(today)
                    && (e.getStatus() == QueueStatus.WAITING || e.getStatus() == QueueStatus.CALLED)) {
                count++;
            }
        }
        return count;
    }

    private void seedIfEmpty() {
        // 1. Seed default users for every RBAC role
        if (userRepo.count() == 0) {
            authService.registerUser("admin", "1234", Role.ADMINISTRATOR);
            authService.registerUser("reception", "1234", Role.RECEPTIONIST);
            authService.registerUser("doctor", "1234", Role.DOCTOR);
            authService.registerUser("pharmacist", "1234", Role.PHARMACIST);
            authService.registerUser("accountant", "1234", Role.ACCOUNTANT);
        }

        // Only seed domain data if patients & departments are empty
        if (departmentRepo.count() > 0 || patientRepo.count() > 0) {
            return;
        }

        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);

        // 2. Departments
        Department cardio = doctorDepartmentService.addDepartment("Cardiology", "Heart, vascular care & ECG diagnostics");
        Department neuro = doctorDepartmentService.addDepartment("Neurology", "Brain, spine & nervous system disorders");
        Department pediatrics = doctorDepartmentService.addDepartment("Pediatrics", "Infants, children & adolescent medicine");
        Department ortho = doctorDepartmentService.addDepartment("Orthopedics", "Musculoskeletal, trauma & joint care");
        Department internal = doctorDepartmentService.addDepartment("Internal Medicine", "Comprehensive adult primary care");

        // 3. Doctors (working every day 08:00 - 23:00 so live demo slots work on any day/time)
        Map<DayOfWeek, TimeRange> fullWeek = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            fullWeek.put(day, new TimeRange(LocalTime.of(8, 0), LocalTime.of(23, 0)));
        }
        DoctorSchedule schedule = new DoctorSchedule(fullWeek);

        Doctor d1 = doctorDepartmentService.addDoctor("Dr. Karim Mansour", cardio.getId(), "Interventional Cardiology", new BigDecimal("650.00"), 30, schedule);
        Doctor d2 = doctorDepartmentService.addDoctor("Dr. Nadia El-Sayed", neuro.getId(), "Clinical Neurology", new BigDecimal("700.00"), 30, schedule);
        Doctor d3 = doctorDepartmentService.addDoctor("Dr. Omar Farouk", pediatrics.getId(), "Pediatric Specialist", new BigDecimal("450.00"), 20, schedule);
        Doctor d4 = doctorDepartmentService.addDoctor("Dr. Salma Hassan", ortho.getId(), "Orthopedic Surgery", new BigDecimal("600.00"), 30, schedule);
        Doctor d5 = doctorDepartmentService.addDoctor("Dr. Youssef Nabil", internal.getId(), "Internal Medicine", new BigDecimal("400.00"), 20, schedule);

        // 4. Patients
        Patient p1 = patientService.registerPatient("Ahmed Mahmoud Ali", "+20 100 555 0101", "14 Zamalek St, Cairo", LocalDate.of(1988, 4, 12), "Mona Ali (+20 100 555 0199)", List.of("Penicillin"));
        Patient p2 = patientService.registerPatient("Fatma Ibrahim Hassan", "+20 101 555 0102", "8 Maadi Corniche, Cairo", LocalDate.of(1995, 9, 24), "Tarek Hassan (+20 101 555 0188)", List.of("Sulfa"));
        Patient p3 = patientService.registerPatient("Hassan El-Gamal", "+20 102 555 0103", "22 Heliopolis Sq, Cairo", LocalDate.of(1972, 1, 5), "Rania El-Gamal (+20 102 555 0177)", List.of("Aspirin", "Shellfish"));
        Patient p4 = patientService.registerPatient("Mariam Mostafa", "+20 111 555 0104", "5 New Cairo Blvd", LocalDate.of(2001, 6, 18), "Mostafa Kamal (+20 111 555 0166)", List.of());
        Patient p5 = patientService.registerPatient("Khaled Abdelrahman", "+20 112 555 0105", "91 Dokki St, Giza", LocalDate.of(1965, 11, 30), "Heba Khaled (+20 112 555 0155)", List.of("Ibuprofen"));
        Patient p6 = patientService.registerPatient("Laila Sherif", "+20 114 555 0106", "31 Sheikh Zayed, Giza", LocalDate.of(1992, 3, 14), "Sherif Adel (+20 114 555 0144)", List.of("Latex"));
        Patient p7 = patientService.registerPatient("Seif El-Din Tarek", "+20 115 555 0107", "7 Smouha Ave, Alexandria", LocalDate.of(2016, 8, 9), "Dina Tarek (+20 115 555 0133)", List.of());
        Patient p8 = patientService.registerPatient("Nourhan Yasser", "+20 120 555 0108", "19 Nasr City, Cairo", LocalDate.of(1990, 12, 3), "Yasser Salem (+20 120 555 0122)", List.of("Codeine"));
        Patient p9 = patientService.registerPatient("Ziad Amr Fathy", "+20 122 555 0109", "44 Mohandessin, Giza", LocalDate.of(1983, 7, 21), "Amr Fathy (+20 122 555 0111)", List.of());

        patientService.recordPatientVisit(p1.getId(), today);
        patientService.recordPatientVisit(p2.getId(), today);
        patientService.recordPatientVisit(p3.getId(), today.minusDays(1));
        patientService.recordPatientVisit(p4.getId(), today);
        patientService.recordPatientVisit(p5.getId(), today.minusDays(3));
        patientService.recordPatientVisit(p6.getId(), today.minusDays(2));
        patientService.recordPatientVisit(p7.getId(), today);
        patientService.recordPatientVisit(p8.getId(), today.minusDays(5));

        // 5. Medications (includes IN_STOCK, LOW_STOCK, and OUT_OF_STOCK for live alerts!)
        medicationRepo.save(new Medication("MED-001", "Amoxicillin 500mg", "Antibiotic", 120, 25, new BigDecimal("45.00")));
        medicationRepo.save(new Medication("MED-002", "Atorvastatin 20mg", "Cardiology", 14, 20, new BigDecimal("85.00"))); // LOW_STOCK
        medicationRepo.save(new Medication("MED-003", "Paracetamol 1g", "Analgesic", 240, 40, new BigDecimal("18.00")));
        medicationRepo.save(new Medication("MED-004", "Metformin 850mg", "Endocrine", 90, 30, new BigDecimal("32.00")));
        medicationRepo.save(new Medication("MED-005", "Sumatriptan 50mg", "Neurology", 0, 15, new BigDecimal("110.00"))); // OUT_OF_STOCK
        medicationRepo.save(new Medication("MED-006", "Omeprazole 40mg", "Gastro", 11, 20, new BigDecimal("54.00"))); // LOW_STOCK
        medicationRepo.save(new Medication("MED-007", "Ibuprofen 400mg", "NSAID", 165, 30, new BigDecimal("22.00")));
        medicationRepo.save(new Medication("MED-008", "Azithromycin 500mg", "Antibiotic", 75, 20, new BigDecimal("68.00")));

        // 6. Appointments (mix of completed history, today's active queue, and upcoming bookings)
        String y = String.valueOf(today.getYear());
        Appointment aHist1 = new Appointment("APT-" + y + "-0001", p3.getId(), d1.getId(), cardio.getId(), today.minusDays(4).atTime(10, 0), 30, AppointmentStatus.COMPLETED);
        Appointment aHist2 = new Appointment("APT-" + y + "-0002", p5.getId(), d4.getId(), ortho.getId(), today.minusDays(3).atTime(11, 30), 30, AppointmentStatus.COMPLETED);
        Appointment aHist3 = new Appointment("APT-" + y + "-0003", p6.getId(), d2.getId(), neuro.getId(), today.minusDays(2).atTime(14, 0), 30, AppointmentStatus.COMPLETED);
        Appointment aHist4 = new Appointment("APT-" + y + "-0004", p8.getId(), d5.getId(), internal.getId(), today.minusDays(1).atTime(9, 30), 20, AppointmentStatus.CANCELLED);

        Appointment aToday1 = new Appointment("APT-" + y + "-0005", p1.getId(), d1.getId(), cardio.getId(), today.atTime(9, 0), 30, AppointmentStatus.IN_PROGRESS);
        Appointment aToday2 = new Appointment("APT-" + y + "-0006", p2.getId(), d1.getId(), cardio.getId(), today.atTime(9, 30), 30, AppointmentStatus.CHECKED_IN);
        Appointment aToday3 = new Appointment("APT-" + y + "-0007", p4.getId(), d2.getId(), neuro.getId(), today.atTime(10, 0), 30, AppointmentStatus.CHECKED_IN);
        Appointment aToday4 = new Appointment("APT-" + y + "-0008", p7.getId(), d3.getId(), pediatrics.getId(), today.atTime(10, 30), 20, AppointmentStatus.CHECKED_IN);
        Appointment aToday5 = new Appointment("APT-" + y + "-0009", p9.getId(), d5.getId(), internal.getId(), today.atTime(16, 0), 20, AppointmentStatus.BOOKED);
        Appointment aToday6 = new Appointment("APT-" + y + "-0010", p5.getId(), d1.getId(), cardio.getId(), today.plusDays(1).atTime(11, 0), 30, AppointmentStatus.BOOKED);
        Appointment aToday7 = new Appointment("APT-" + y + "-0011", p6.getId(), d4.getId(), ortho.getId(), today.plusDays(2).atTime(13, 0), 30, AppointmentStatus.BOOKED);

        for (Appointment a : List.of(aHist1, aHist2, aHist3, aHist4, aToday1, aToday2, aToday3, aToday4, aToday5, aToday6, aToday7)) {
            appointmentRepo.save(a);
        }

        // 7. Live Queue Entries for today
        queueRepo.save(new QueueEntry("Q-001", p1.getId(), d1.getId(), aToday1.getId(), QueuePriority.URGENT, QueueStatus.IN_CONSULTATION, now.minusMinutes(28), 0));
        queueRepo.save(new QueueEntry("Q-002", p2.getId(), d1.getId(), aToday2.getId(), QueuePriority.HIGH, QueueStatus.WAITING, now.minusMinutes(19), 0));
        queueRepo.save(new QueueEntry("Q-003", p4.getId(), d2.getId(), aToday3.getId(), QueuePriority.NORMAL, QueueStatus.CALLED, now.minusMinutes(14), 0));
        queueRepo.save(new QueueEntry("Q-004", p7.getId(), d3.getId(), aToday4.getId(), QueuePriority.URGENT, QueueStatus.WAITING, now.minusMinutes(8), 0));

        // 8. Completed Consultations & Medical Records
        Consultation c1 = new Consultation.Builder()
                .consultationId("CON-0001")
                .appointmentId(aHist1.getId())
                .patientId(p3.getId())
                .doctorId(d1.getId())
                .symptoms("Mild chest tightness on exertion, occasional fatigue")
                .vitals(new VitalSigns("138/88", 84, 36.8, 97))
                .diagnosis("Stage 1 Hypertension & Mild Dyslipidemia")
                .clinicalNotes("Recommended low-sodium diet, daily BP log, lipid panel follow-up in 4 weeks.")
                .addTest("LAB-0001")
                .prescriptionId("RX-0001")
                .completedAt(today.minusDays(4).atTime(10, 28))
                .build();

        Consultation c2 = new Consultation.Builder()
                .consultationId("CON-0002")
                .appointmentId(aHist2.getId())
                .patientId(p5.getId())
                .doctorId(d4.getId())
                .symptoms("Persistent right knee stiffness after walking")
                .vitals(new VitalSigns("126/80", 72, 36.6, 98))
                .diagnosis("Mild Knee Osteoarthritis")
                .clinicalNotes("Physiotherapy twice weekly, avoid high-impact activity.")
                .addTest("LAB-0002")
                .prescriptionId("RX-0002")
                .completedAt(today.minusDays(3).atTime(11, 55))
                .build();

        Consultation c3 = new Consultation.Builder()
                .consultationId("CON-0003")
                .appointmentId(aHist3.getId())
                .patientId(p6.getId())
                .doctorId(d2.getId())
                .symptoms("Recurrent throbbing headache with photophobia")
                .vitals(new VitalSigns("118/76", 76, 36.7, 99))
                .diagnosis("Migraine without Aura")
                .clinicalNotes("Trigger diary initiated; acute therapy prescribed.")
                .prescriptionId("RX-0003")
                .completedAt(today.minusDays(2).atTime(14, 25))
                .build();

        consultationRepo.save(c1);
        consultationRepo.save(c2);
        consultationRepo.save(c3);

        medicalRecordRepo.save(new MedicalRecord("MR-0001", p3.getId(), c1.getId(), c1.getDiagnosis(), c1.getCompletedAt()));
        medicalRecordRepo.save(new MedicalRecord("MR-0002", p5.getId(), c2.getId(), c2.getDiagnosis(), c2.getCompletedAt()));
        medicalRecordRepo.save(new MedicalRecord("MR-0003", p6.getId(), c3.getId(), c3.getDiagnosis(), c3.getCompletedAt()));

        // 9. Lab Tests
        labTestRepo.save(new LabTestRequest("LAB-0001", c1.getId(), p3.getId(), "Full Lipid Panel & ECG", new BigDecimal("320.00"), LabTestStatus.COMPLETED, today.minusDays(4).atTime(10, 20)));
        labTestRepo.save(new LabTestRequest("LAB-0002", c2.getId(), p5.getId(), "Right Knee Digital X-Ray", new BigDecimal("280.00"), LabTestStatus.IN_PROGRESS, today.minusDays(3).atTime(11, 50)));
        labTestRepo.save(new LabTestRequest("LAB-0003", c3.getId(), p6.getId(), "CBC & Electrolytes Panel", new BigDecimal("190.00"), LabTestStatus.REQUESTED, today.minusDays(2).atTime(14, 15)));

        // 10. Prescriptions (one DISPENSED, one PARTIALLY_DISPENSED, one PENDING for instant testing!)
        prescriptionRepo.save(new Prescription("RX-0001", c1.getId(), p3.getId(), d1.getId(),
                List.of(new PrescriptionItem("MED-002", "20mg", "Once daily", 30, "Take at bedtime", 30, 30)),
                today.minusDays(4).atTime(10, 25)));

        prescriptionRepo.save(new Prescription("RX-0002", c2.getId(), p5.getId(), d4.getId(),
                List.of(
                        new PrescriptionItem("MED-003", "1g", "Twice daily", 10, "Take after meals", 20, 10),
                        new PrescriptionItem("MED-006", "40mg", "Once daily", 14, "Before breakfast", 14, 0)
                ),
                today.minusDays(3).atTime(11, 52)));

        prescriptionRepo.save(new Prescription("RX-0003", c3.getId(), p6.getId(), d2.getId(),
                List.of(
                        new PrescriptionItem("MED-001", "500mg", "Three times daily", 7, "Complete full course", 21, 0),
                        new PrescriptionItem("MED-007", "400mg", "As needed", 5, "Max 3 tablets per day", 15, 0)
                ),
                today.minusDays(2).atTime(14, 22)));

        // 11. Dispense record for RX-0001
        dispenseRepo.save(new DispenseRecord("DSP-0001", "RX-0001", "pharmacist", Map.of("MED-002", 30), new BigDecimal("2550.00"), today.minusDays(4).atTime(11, 5)));

        // 12. Invoices & Payments spanning last 6 days so Revenue Chart looks rich and realistic
        Invoice inv1 = new Invoice("INV-2026-0001", p3.getId(), c1.getId(),
                List.of(
                        new InvoiceLineItem(c1.getId(), "Consultation - " + d1.getFullName(), 1, d1.getConsultationFee()),
                        new InvoiceLineItem("LAB-0001", "Full Lipid Panel & ECG", 1, new BigDecimal("320.00"))
                ),
                new BigDecimal("970.00"), new BigDecimal("48.50"), new BigDecimal("946.50"),
                new BigDecimal("946.50"), InvoiceStatus.PAID, today.minusDays(5).atTime(12, 0));

        Invoice inv2 = new Invoice("INV-2026-0002", p5.getId(), c2.getId(),
                List.of(
                        new InvoiceLineItem(c2.getId(), "Consultation - " + d4.getFullName(), 1, d4.getConsultationFee()),
                        new InvoiceLineItem("LAB-0002", "Right Knee Digital X-Ray", 1, new BigDecimal("280.00"))
                ),
                new BigDecimal("880.00"), new BigDecimal("44.00"), new BigDecimal("861.00"),
                new BigDecimal("500.00"), InvoiceStatus.PARTIALLY_PAID, today.minusDays(3).atTime(13, 15));

        Invoice inv3 = new Invoice("INV-2026-0003", p6.getId(), c3.getId(),
                List.of(
                        new InvoiceLineItem(c3.getId(), "Consultation - " + d2.getFullName(), 1, d2.getConsultationFee()),
                        new InvoiceLineItem("LAB-0003", "CBC & Electrolytes Panel", 1, new BigDecimal("190.00"))
                ),
                new BigDecimal("890.00"), new BigDecimal("44.50"), new BigDecimal("870.50"),
                BigDecimal.ZERO, InvoiceStatus.UNPAID, today.minusDays(2).atTime(15, 0));

        Invoice inv4 = new Invoice("INV-2026-0004", p1.getId(), "CON-0000",
                List.of(
                        new InvoiceLineItem("SRV-ECG", "Emergency ECG Screening", 1, new BigDecimal("450.00")),
                        new InvoiceLineItem("SRV-CAR", "Cardiology Follow-up", 1, new BigDecimal("650.00"))
                ),
                new BigDecimal("1100.00"), new BigDecimal("55.00"), new BigDecimal("1070.00"),
                new BigDecimal("1070.00"), InvoiceStatus.PAID, today.minusDays(1).atTime(17, 20));

        Invoice inv5 = new Invoice("INV-2026-0005", p7.getId(), "CON-0004",
                List.of(
                        new InvoiceLineItem("SRV-PED", "Pediatric Urgent Visit", 1, new BigDecimal("450.00")),
                        new InvoiceLineItem("SRV-IMM", "Immunity Assessment", 1, new BigDecimal("290.00"))
                ),
                new BigDecimal("740.00"), new BigDecimal("37.00"), new BigDecimal("728.00"),
                new BigDecimal("728.00"), InvoiceStatus.PAID, today.atTime(9, 45));

        for (Invoice inv : List.of(inv1, inv2, inv3, inv4, inv5)) {
            invoiceRepo.save(inv);
        }

        paymentRepo.save(new Payment("PAY-0001", inv1.getInvoiceId(), new BigDecimal("946.50"), PaymentMethod.CARD, "accountant", today.minusDays(5).atTime(12, 10)));
        paymentRepo.save(new Payment("PAY-0002", inv2.getInvoiceId(), new BigDecimal("500.00"), PaymentMethod.CASH, "accountant", today.minusDays(3).atTime(13, 30)));
        paymentRepo.save(new Payment("PAY-0003", inv4.getInvoiceId(), new BigDecimal("1070.00"), PaymentMethod.INSURANCE, "accountant", today.minusDays(1).atTime(17, 35)));
        paymentRepo.save(new Payment("PAY-0004", inv5.getInvoiceId(), new BigDecimal("728.00"), PaymentMethod.CARD, "accountant", today.atTime(10, 0)));

        // 13. Activity Logs
        activityLogRepo.save(new ActivityLogEntry("LOG-0001", "SYSTEM_BOOT", "SYSTEM", "MedCore Smart Hospital workspace initialized with 5 departments and 5 doctors", now.minusHours(5)));
        activityLogRepo.save(new ActivityLogEntry("LOG-0002", "PAYMENT_RECORDED", "accountant", "Payment PAY-0004 (EGP 728.00 CARD) applied to INV-2026-0005", now.minusMinutes(95)));
        activityLogRepo.save(new ActivityLogEntry("LOG-0003", "LOW_STOCK", "SYSTEM", "Low stock alert: Atorvastatin 20mg (MED-002), remaining: 14, threshold: 20", now.minusMinutes(52)));
        activityLogRepo.save(new ActivityLogEntry("LOG-0004", "LOW_STOCK", "SYSTEM", "Low stock alert: Sumatriptan 50mg (MED-005), remaining: 0, threshold: 15", now.minusMinutes(38)));
        activityLogRepo.save(new ActivityLogEntry("LOG-0005", "CHECK_IN", "reception", "Ahmed Mahmoud Ali (P-1001) checked in with token Q-001 [URGENT]", now.minusMinutes(28)));
        activityLogRepo.save(new ActivityLogEntry("LOG-0006", "PATIENT_CALLED", "doctor", "Token Q-003 called by Dr. Nadia El-Sayed", now.minusMinutes(10)));
    }
}
