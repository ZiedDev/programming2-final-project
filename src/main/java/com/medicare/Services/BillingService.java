package com.medicare.Services;

import com.medicare.Exceptions.DataPersistenceException;
import com.medicare.Models.Billing.Invoice;
import com.medicare.Models.Billing.InvoiceItem;
import com.medicare.Models.Billing.InvoiceState;
import com.medicare.Models.Billing.Payment;
import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Pharmacy.PrescriptionStatus;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class BillingService extends ObservableService {
    private final DataStore<Invoice> invoiceStore;
    private final DataStore<Payment> paymentStore;
    private final List<Invoice> invoices;
    private final List<Payment> payments;
    private final AuthService authService;
    private final ConsultationService consultationService;
    private final PharmacyService pharmacyService;
    private final DoctorService doctorService;

    public BillingService(
            AuthService authService,
            ConsultationService consultationService,
            PharmacyService pharmacyService,
            DoctorService doctorService) throws DataPersistenceException {
        this.authService = Objects.requireNonNull(authService, "AuthService cannot be null");
        this.consultationService = Objects.requireNonNull(consultationService, "ConsultationService cannot be null");
        this.pharmacyService = Objects.requireNonNull(pharmacyService, "PharmacyService cannot be null");
        this.doctorService = Objects.requireNonNull(doctorService, "DoctorService cannot be null");
        this.invoiceStore = new DataStore<>("invoices");
        this.paymentStore = new DataStore<>("payments");
        this.invoices = invoiceStore.load();
        this.payments = paymentStore.load();
    }

    // --- Invoice Queries ---

    public List<Invoice> getInvoices() {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        return Collections.unmodifiableList(invoices);
    }

    public Invoice findInvoiceById(String invoiceId) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        if (invoiceId == null || invoiceId.isBlank()) {
            return null;
        }
        return invoices.stream()
                .filter(inv -> invoiceId.equals(inv.getID()))
                .findFirst()
                .orElse(null);
    }

    public Invoice findInvoiceByConsultationId(String consultationId) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        if (consultationId == null || consultationId.isBlank()) {
            return null;
        }
        return invoices.stream()
                .filter(inv -> consultationId.equals(inv.getConsultationID()))
                .findFirst()
                .orElse(null);
    }

    public List<Invoice> getInvoicesByPatientId(String patientId) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        if (patientId == null || patientId.isBlank()) {
            return List.of();
        }
        return invoices.stream()
                .filter(inv -> patientId.equals(inv.getPatientID()))
                .toList();
    }

    public List<Invoice> getInvoicesByState(InvoiceState state) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        if (state == null) {
            return List.of();
        }
        return invoices.stream()
                .filter(inv -> inv.getInvoiceState() == state)
                .toList();
    }

    // --- Invoice Generation & Modification ---

    public Invoice generateInvoice(String consultationId) throws DataPersistenceException {
        authService.requireAuthorization(Route.BILLING, Action.WRITE);
        return createInvoice(consultationId);
    }

    // Allows completing a consultation to auto-generate an invoice without granting Billing page access
    public Invoice generateInvoiceForCompletedConsultation(String consultationId) throws DataPersistenceException {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        return createInvoice(consultationId);
    }

    private Invoice createInvoice(String consultationId) throws DataPersistenceException {
        if (consultationId == null || consultationId.isBlank()) {
            throw new IllegalArgumentException("Consultation ID cannot be blank");
        }
        if (invoices.stream().anyMatch(inv -> consultationId.equals(inv.getConsultationID()))) {
            throw new IllegalStateException("Invoice already exists for consultation: " + consultationId);
        }

        Consultation consultation = consultationService.findById(consultationId);
        if (consultation == null) {
            throw new IllegalArgumentException("Consultation not found: " + consultationId);
        }
        if (consultation.getInvoiceID() != null && !consultation.getInvoiceID().isBlank()) {
            throw new IllegalStateException("Consultation already has an invoice linked: " + consultation.getInvoiceID());
        }

        String patientId = consultation.getPatientID();
        String doctorId = consultation.getDoctorID();
        List<String> prescriptionIds = consultation.getPrescriptionIDs();

        Doctor doctor = doctorService.findById(doctorId);
        if (doctor == null) {
            throw new IllegalStateException("Doctor not found for consultation: " + doctorId);
        }

        Invoice invoice = new Invoice(patientId, consultationId, LocalDate.now());
        invoice.addItem(new InvoiceItem("Consultation", doctor.getConsultationFee()));

        addMedicationItems(invoice, prescriptionIds);

        if (invoice.getTotalAmount() <= 0.0) {
            invoice.setInvoiceState(InvoiceState.PAID);
        }

        invoices.add(invoice);
        boolean invoiceSaved = false;
        try {
            invoiceStore.save(invoices);
            invoiceSaved = true;
            consultationService.linkInvoice(consultation.getID(), invoice.getID());
            notifyObservers();
            ActivityLog.getInstance().record("Invoice generated");
            return invoice;
        } catch (DataPersistenceException e) {
            invoices.remove(invoices.size() - 1);
            if (invoiceSaved) {
                try {
                    invoiceStore.save(invoices);
                } catch (DataPersistenceException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            throw e;
        }
    }

    public void addInvoiceItem(String invoiceId, InvoiceItem item) throws DataPersistenceException {
        authService.requireAuthorization(Route.BILLING, Action.UPDATE);
        if (item == null) {
            throw new IllegalArgumentException("Invoice item cannot be null");
        }
        Invoice invoice = findInvoiceById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }
        if (invoice.getInvoiceState() == InvoiceState.PAID) {
            throw new IllegalStateException("Cannot add items to a paid invoice: " + invoiceId);
        }

        invoice.addItem(item);
        try {
            invoiceStore.save(invoices);
            notifyObservers();
        } catch (DataPersistenceException e) {
            invoice.removeItem(item);
            throw e;
        }
    }

    // --- Payments & Balances ---

    public List<Payment> getPayments() {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        return Collections.unmodifiableList(payments);
    }

    public List<Payment> getPaymentsByInvoiceId(String invoiceId) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        if (invoiceId == null || invoiceId.isBlank()) {
            return List.of();
        }
        return payments.stream()
                .filter(p -> invoiceId.equals(p.getInvoiceID()))
                .toList();
    }

    public double getPaidAmount(String invoiceId) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        if (invoiceId == null || invoiceId.isBlank()) {
            return 0.0;
        }
        return payments.stream()
                .filter(p -> invoiceId.equals(p.getInvoiceID()))
                .mapToDouble(Payment::getAmount)
                .sum();
    }

    public double getRevenueForDate(LocalDate date) {
        authService.requireAuthorization(Route.HOME, Action.READ);
        if (date == null) {
            return 0.0;
        }
        return payments.stream()
                .filter(p -> date.equals(p.getPaidAt()))
                .mapToDouble(Payment::getAmount)
                .sum();
    }

    public double getRemainingBalance(String invoiceId) {
        authService.requireAuthorization(Route.BILLING, Action.READ);
        Invoice invoice = findInvoiceById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }
        double remaining = invoice.getTotalAmount() - getPaidAmount(invoiceId);
        return remaining <= 0.0 ? 0.0 : remaining;
    }

    public Payment recordPayment(String invoiceId, double amount, String method) throws DataPersistenceException {
        authService.requireAuthorization(Route.BILLING, Action.WRITE);
        if (amount <= 0.0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }
        if (method == null || method.isBlank()) {
            throw new IllegalArgumentException("Payment method cannot be blank");
        }
        Invoice invoice = findInvoiceById(invoiceId);
        if (invoice == null) {
            throw new IllegalArgumentException("Invoice not found: " + invoiceId);
        }
        if (invoice.getInvoiceState() == InvoiceState.PAID) {
            throw new IllegalStateException("Invoice is already paid: " + invoiceId);
        }

        double paidSoFar = getPaidAmount(invoice.getID());
        double remaining = Math.max(0.0, invoice.getTotalAmount() - paidSoFar);
        if (amount > remaining) {
            throw new IllegalArgumentException(
                    "Payment amount (" + amount + ") exceeds remaining balance (" + remaining + ")");
        }

        String recordedBy = authService.getCurrentUser() != null ? authService.getCurrentUser().getId() : null;
        Payment payment = new Payment(invoice.getID(), amount, method.trim(), LocalDate.now(), recordedBy);

        InvoiceState prevState = invoice.getInvoiceState();
        InvoiceState newState = (paidSoFar + amount >= invoice.getTotalAmount())
                ? InvoiceState.PAID
                : InvoiceState.PARTIALLY_PAID;

        payments.add(payment);
        invoice.setInvoiceState(newState);

        boolean paymentSaved = false;
        try {
            paymentStore.save(payments);
            paymentSaved = true;
            invoiceStore.save(invoices);
            notifyObservers();
            ActivityLog.getInstance().record(String.format("Payment received: EGP %.2f", amount));
            return payment;
        } catch (DataPersistenceException e) {
            payments.remove(payments.size() - 1);
            invoice.setInvoiceState(prevState);
            if (paymentSaved) {
                try {
                    paymentStore.save(payments);
                } catch (DataPersistenceException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            throw e;
        }
    }

    // --- Helpers ---

    private void addMedicationItems(Invoice invoice, List<String> prescriptionIds) {
        if (prescriptionIds == null || prescriptionIds.isEmpty()) {
            return;
        }
        for (String prescriptionId : prescriptionIds) {
            Prescription prescription = pharmacyService.findPrescriptionById(prescriptionId);
            if (prescription == null || prescription.getStatus() == PrescriptionStatus.REJECTED) {
                continue;
            }
            Medication medication = pharmacyService.findMedicationById(prescription.getMedicationId());
            if (medication == null) {
                throw new IllegalStateException("Medication not found: " + prescription.getMedicationId());
            }
            double lineTotal = prescription.getQuantityPrescribed() * medication.getUnitPrice();
            if (lineTotal > 0.0) {
                invoice.addItem(new InvoiceItem(medication.getName(), lineTotal));
            }
        }
    }
}
