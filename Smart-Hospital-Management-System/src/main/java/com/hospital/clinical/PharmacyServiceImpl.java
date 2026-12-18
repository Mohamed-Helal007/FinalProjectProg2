package com.hospital.clinical;

import com.hospital.core.IdGenerator;
import com.hospital.core.TransactionCoordinator;
import com.hospital.core.TransactionalRepository;
import com.hospital.persistence.Repository;
import com.hospital.validation.Validator;
import com.hospital.validation.ValidationResult;
import com.hospital.clinical.event.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class PharmacyServiceImpl implements PharmacyService {

    private final Repository<Medication, String> medicationRepo;
    private final Repository<Prescription, String> prescriptionRepo;
    private final Repository<DispenseRecord, String> dispenseRepo;

    private final Validator<Prescription> validator;
    private final TransactionCoordinator transaction;
    private final HospitalEventBus eventBus;

    public PharmacyServiceImpl(
            Repository<Medication, String> medicationRepo,
            Repository<Prescription, String> prescriptionRepo,
            Repository<DispenseRecord, String> dispenseRepo,
            Validator<Prescription> validator,
            TransactionCoordinator transaction,
            HospitalEventBus eventBus) {

        this.medicationRepo = Objects.requireNonNull(medicationRepo);
        this.prescriptionRepo = Objects.requireNonNull(prescriptionRepo);
        this.dispenseRepo = Objects.requireNonNull(dispenseRepo);
        this.validator = Objects.requireNonNull(validator);
        this.transaction = Objects.requireNonNull(transaction);
        this.eventBus = Objects.requireNonNull(eventBus);

        if (!(medicationRepo instanceof TransactionalRepository)
                || !(prescriptionRepo instanceof TransactionalRepository)
                || !(dispenseRepo instanceof TransactionalRepository)) {
            throw new IllegalArgumentException(
                    "Repositories must support transactions");
        }
    }

    @Override
    public DispenseRecord dispensePrescription(
            String prescriptionId,
            String pharmacistId,
            Map<String, Integer> requestedQuantities,
            boolean allowPartial) {

        if (prescriptionId == null || prescriptionId.isBlank()
                || pharmacistId == null || pharmacistId.isBlank()
                || requestedQuantities == null
                || requestedQuantities.isEmpty()) {
            throw new IllegalArgumentException(
                    "Invalid dispensing request");
        }

        List<TransactionalRepository> repositories = List.of(
                (TransactionalRepository) medicationRepo,
                (TransactionalRepository) prescriptionRepo,
                (TransactionalRepository) dispenseRepo
        );

        List<LowStockEvent> events = new ArrayList<>();

        DispenseRecord record = transaction.executeInTransaction(
                repositories,
                () -> {

                    Prescription original = prescriptionRepo
                            .findById(prescriptionId)
                            .orElseThrow(() ->
                                    new IllegalArgumentException(
                                            "Prescription not found"));

                    ValidationResult result = validator.validate(original);

                    if (result == null || !result.isValid()) {
                        throw new IllegalArgumentException(
                                result == null
                                        ? "Validation failed"
                                        : result.getSummaryMessage());
                    }

                    if (original.getStatus() != PrescriptionStatus.PENDING
                            && original.getStatus()
                            != PrescriptionStatus.PARTIALLY_DISPENSED) {
                        throw new IllegalStateException(
                                "Prescription cannot be dispensed");
                    }

                    Prescription prescription = new Prescription(
                            original.getPrescriptionId(),
                            original.getConsultationId(),
                            original.getPatientId(),
                            original.getDoctorId(),
                            original.getItems(),
                            original.getCreatedAt()
                    );

                    Map<String, Integer> dispensed = new LinkedHashMap<>();
                    Map<String, Medication> updatedMeds =
                            new LinkedHashMap<>();

                    BigDecimal total = BigDecimal.ZERO;

                    for (Map.Entry<String, Integer> request
                            : requestedQuantities.entrySet()) {

                        String medId = request.getKey();
                        Integer quantity = request.getValue();

                        if (medId == null || medId.isBlank()
                                || quantity == null || quantity <= 0) {
                            throw new IllegalArgumentException(
                                    "Invalid medication ID or quantity");
                        }

                        PrescriptionItem item = null;

                        for (PrescriptionItem p : prescription.getItems()) {
                            if (p.getMedicationId().equals(medId)) {
                                item = p;
                                break;
                            }
                        }

                        if (item == null) {
                            throw new IllegalArgumentException(
                                    "Medication not in prescription: " + medId);
                        }

                        if (quantity > item.getRemainingQty()) {
                            throw new IllegalArgumentException(
                                    "Quantity exceeds prescription balance");
                        }

                        Medication originalMed = medicationRepo
                                .findById(medId)
                                .orElseThrow(() ->
                                        new IllegalArgumentException(
                                                "Medication not found: " + medId));

                        Medication med = new Medication(
                                originalMed.getMedicationId(),
                                originalMed.getName(),
                                originalMed.getCategory(),
                                originalMed.getStockQty(),
                                originalMed.getReorderThreshold(),
                                originalMed.getUnitPrice()
                        );

                        int actualQty = quantity;

                        if (actualQty > med.getStockQty()) {
                            if (!allowPartial) {
                                throw new IllegalStateException(
                                        "Insufficient stock for " + medId);
                            }

                            actualQty = med.getStockQty();
                        }

                        if (actualQty == 0) {
                            continue;
                        }

                        med.deductStock(actualQty);
                        prescription.recordDispense(medId, actualQty);

                        updatedMeds.put(medId, med);
                        dispensed.put(medId, actualQty);

                        total = total.add(
                                med.getUnitPrice().multiply(
                                        BigDecimal.valueOf(actualQty)
                                )
                        );
                    }

                    if (dispensed.isEmpty()) {
                        throw new IllegalStateException(
                                "No medication available to dispense");
                    }

                    List<String> existingIds = new ArrayList<>();

                    for (DispenseRecord d : dispenseRepo.findAll()) {
                        existingIds.add(d.getDispenseId());
                    }

                    String dispenseId = IdGenerator.nextSequentialId(
                            "DSP-", 1, 4, existingIds);

                    DispenseRecord newRecord = new DispenseRecord(
                            dispenseId,
                            prescriptionId,
                            pharmacistId,
                            dispensed,
                            total,
                            LocalDateTime.now()
                    );

                    for (Medication med : updatedMeds.values()) {
                        medicationRepo.save(med);
                    }

                    prescriptionRepo.save(prescription);
                    dispenseRepo.save(newRecord);

                    for (Medication med : updatedMeds.values()) {
                        if (med.getStockStatus() != StockStatus.IN_STOCK) {
                            events.add(new LowStockEvent(
                                    med.getMedicationId(),
                                    med.getName(),
                                    med.getStockQty(),
                                    med.getReorderThreshold()
                            ));
                        }
                    }

                    return newRecord;
                }
        );

        // Publish only after successful transaction completion
        for (LowStockEvent event : events) {
            eventBus.publish(event);
        }

        return record;
    }

    @Override
    public void addStock(String medicationId, int quantity) {

        if (medicationId == null || medicationId.isBlank()
                || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Invalid medication ID or quantity");
        }

        Medication original = medicationRepo.findById(medicationId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Medication not found"));

        Medication updated = new Medication(
                original.getMedicationId(),
                original.getName(),
                original.getCategory(),
                original.getStockQty(),
                original.getReorderThreshold(),
                original.getUnitPrice()
        );

        updated.addStock(quantity);
        medicationRepo.save(updated);
    }
}