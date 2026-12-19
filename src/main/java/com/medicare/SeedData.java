package com.medicare;

import com.medicare.Models.Billing.Invoice;
import com.medicare.Models.Billing.InvoiceItem;
import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VisitType;
import com.medicare.Models.Clinical.VitalSigns;
import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Roles.RoleFactory;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.QueuePriority;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Models.Users.User;
import com.medicare.Services.AppointmentService;
import com.medicare.Services.AuthService;
import com.medicare.Services.BillingService;
import com.medicare.Services.ConsultationService;
import com.medicare.Services.DoctorService;
import com.medicare.Services.PatientService;
import com.medicare.Services.PharmacyService;
import com.medicare.Services.QueueService;
import com.medicare.Services.UserService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Run this once from IntelliJ or Maven to reset data/ with realistic sample records
public class SeedData {
    public static void main(String[] args) throws IOException {
        clearDataDirectory();

        UserService userService = new UserService();
        AuthService authService = new AuthService(userService);
        DoctorService doctorService = new DoctorService(authService);
        PatientService patientService = new PatientService(authService);
        PharmacyService pharmacyService = new PharmacyService(authService);
        AppointmentService appointmentService = new AppointmentService(authService, patientService, doctorService);
        ConsultationService consultationService = new ConsultationService(
                authService, patientService, doctorService, pharmacyService, appointmentService);
        QueueService queueService = new QueueService(authService, appointmentService, consultationService);
        BillingService billingService = new BillingService(
                authService, consultationService, pharmacyService, doctorService);

        // Log in as seeded admin (admin / admin123)
        authService.login("admin", "admin123");

        // Users
        userService.register("dr.karim", "doc123", RoleFactory.createDoctor());
        userService.register("dr.nadia", "doc123", RoleFactory.createDoctor());
        userService.register("pharmacist", "pharm123", RoleFactory.createPharmacist());
        userService.register("reception", "rec123", RoleFactory.createReceptionist());
        userService.register("accountant", "acc123", RoleFactory.createAccountant());

        User drKarimUser = findUser(userService, "dr.karim");
        User drNadiaUser = findUser(userService, "dr.nadia");

        // Departments (Cardiology, Neurology, Pediatrics are already seeded by DoctorService)
        doctorService.addDepartment(new Department("Dermatology"));

        // Doctors (use all-day schedule while seeding walk-ins so this script works at any hour)
        Set<DayOfWeek> sunToThu = EnumSet.of(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY);
        Set<DayOfWeek> satToWed = EnumSet.of(
                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY);
        WorkingSchedule seedAllDay = new WorkingSchedule(
                EnumSet.allOf(DayOfWeek.class), LocalTime.of(0, 0), LocalTime.of(23, 59), Duration.ofMinutes(30));

        Doctor drKarim = new Doctor(
                "Dr. Karim Mansour", "Interventional Cardiology", drKarimUser.getId(), "Cardiology", seedAllDay, 450);
        Doctor drNadia = new Doctor(
                "Dr. Nadia El-Sayed", "Pediatric Neurology", drNadiaUser.getId(), "Neurology", seedAllDay, 400);
        Doctor drOmar = new Doctor(
                "Dr. Omar Hassan", "General Pediatrics", null, "Pediatrics",
                new WorkingSchedule(sunToThu, LocalTime.of(9, 0), LocalTime.of(15, 0), Duration.ofMinutes(20)), 300);

        doctorService.addDoctor(drKarim);
        doctorService.addDoctor(drNadia);
        doctorService.addDoctor(drOmar);

        // Medications
        Medication amoxicillin = new Medication("Amoxicillin 500mg", "Antibiotic", 120, 20, 65.0);
        Medication paracetamol = new Medication("Paracetamol 500mg", "Analgesic", 200, 30, 25.0);
        Medication cetirizine = new Medication("Cetirizine 10mg", "Antihistamine", 80, 15, 35.0);
        Medication ibuprofen = new Medication("Ibuprofen 400mg", "Analgesic", 95, 20, 30.0);
        Medication atorvastatin = new Medication("Atorvastatin 20mg", "Cardiology", 8, 15, 90.0);
        Medication omeprazole = new Medication("Omeprazole 20mg", "Gastro", 0, 10, 55.0);

        pharmacyService.addMedication(amoxicillin);
        pharmacyService.addMedication(paracetamol);
        pharmacyService.addMedication(cetirizine);
        pharmacyService.addMedication(ibuprofen);
        pharmacyService.addMedication(atorvastatin);
        pharmacyService.addMedication(omeprazole);

        // Patients
        Patient mariam = new Patient("Mariam Adel", "01012345678", "12 Zamalek St, Cairo", LocalDate.of(1998, 4, 14), "01098765432");
        Patient youssef = new Patient("Youssef Nabil", "01123456789", "45 Maadi Rd, Cairo", LocalDate.of(1987, 9, 2), "01187654321");
        Patient hana = new Patient("Hana Mostafa", "01234567890", "8 Heliopolis Ave, Cairo", LocalDate.of(2005, 1, 22), "01276543210");
        Patient tarek = new Patient("Tarek Salem", "01545678901", "21 Dokki St, Giza", LocalDate.of(1975, 11, 30), "01565432109");
        Patient salma = new Patient("Salma Fawzy", "01099887766", "3 New Cairo Blvd", LocalDate.of(1993, 7, 19), "01011223344");

        patientService.registerPatient(mariam);
        patientService.registerPatient(youssef);
        patientService.registerPatient(hana);
        patientService.registerPatient(tarek);
        patientService.registerPatient(salma);

        patientService.updateMedicalFile(
                mariam.getID(),
                List.of("Penicillin"),
                List.of("Asthma"),
                "Childhood asthma, mild seasonal rhinitis."
        );
        patientService.updateMedicalFile(
                youssef.getID(),
                List.of(),
                List.of("Hypertension"),
                "Managed on daily medication since 2021."
        );
        patientService.updateMedicalFile(
                tarek.getID(),
                List.of("Aspirin", "Shellfish"),
                List.of("Type 2 Diabetes"),
                "Routine cardiac checkups every 6 months."
        );

        // 1. Completed consultation for Mariam -> PAID invoice (2 payments) + dispensed prescription
        Consultation mariamVisit = startSeededConsultation(
                appointmentService, consultationService, mariam, drKarim,
                new VitalSigns("118/76", 74, 36.8, 99),
                "Dry cough and mild fatigue",
                "Acute Bronchitis",
                "Rest and hydration advised.",
                List.of("Chest X-Ray")
        );
        Prescription mariamPrescription = new Prescription(
                mariamVisit.getID(), cetirizine.getMedicationID(), "10mg", "Once daily", "10 days", "After dinner", 10);
        consultationService.addPrescription(mariamPrescription);
        consultationService.completeConsultation(mariamVisit.getID());
        pharmacyService.dispense(mariamPrescription.getId(), 10);
        Invoice mariamInvoice = billingService.generateInvoiceForCompletedConsultation(mariamVisit.getID());
        billingService.recordPayment(mariamInvoice.getID(), 500.0, "Cash");
        billingService.recordPayment(mariamInvoice.getID(), billingService.getRemainingBalance(mariamInvoice.getID()), "Card");

        // 2. Completed consultation for Youssef -> PARTIALLY PAID invoice + extra line item + pending/rejected prescriptions
        Consultation youssefVisit = startSeededConsultation(
                appointmentService, consultationService, youssef, drKarim,
                new VitalSigns("138/88", 82, 37.1, 98),
                "Mild headache and elevated BP readings",
                "Hypertension Follow-up",
                "Monitor BP morning and evening for 2 weeks.",
                List.of("CBC Blood Test")
        );
        Prescription youssefPrescription1 = new Prescription(
                youssefVisit.getID(), paracetamol.getMedicationID(), "500mg", "As needed", "5 days", "Max 3/day", 10);
        Prescription youssefPrescription2 = new Prescription(
                youssefVisit.getID(), ibuprofen.getMedicationID(), "400mg", "Twice daily", "5 days", "With food", 10);
        consultationService.addPrescription(youssefPrescription1);
        consultationService.addPrescription(youssefPrescription2);
        consultationService.completeConsultation(youssefVisit.getID());
        pharmacyService.rejectPrescription(youssefPrescription2.getId(), "Avoid NSAIDs due to elevated BP");
        Invoice youssefInvoice = billingService.generateInvoiceForCompletedConsultation(youssefVisit.getID());
        billingService.addInvoiceItem(youssefInvoice.getID(), new InvoiceItem("CBC Blood Test", 120.0));
        billingService.recordPayment(youssefInvoice.getID(), 300.0, "Cash");

        // 3. Completed consultation for Salma -> UNPAID invoice + pending prescription
        Consultation salmaVisit = startSeededConsultation(
                appointmentService, consultationService, salma, drNadia,
                new VitalSigns("115/75", 70, 36.7, 99),
                "Occasional migraine with aura",
                "Migraine",
                "Limit screen time and track headache triggers.",
                List.of()
        );
        Prescription salmaPrescription = new Prescription(
                salmaVisit.getID(), amoxicillin.getMedicationID(), "500mg", "Twice daily", "7 days", "Finish full course", 14);
        consultationService.addPrescription(salmaPrescription);
        consultationService.completeConsultation(salmaVisit.getID());
        billingService.generateInvoiceForCompletedConsultation(salmaVisit.getID());

        // Active waiting queue for Dr. Karim & Dr. Nadia
        queueService.checkInWalkIn(mariam.getID(), drKarim.getID(), VisitType.FOLLOW_UP, QueuePriority.URGENT);
        queueService.checkInWalkIn(youssef.getID(), drKarim.getID(), VisitType.CONSULTATION, QueuePriority.HIGH);
        queueService.checkInWalkIn(tarek.getID(), drKarim.getID(), VisitType.CHECK_UP, QueuePriority.NORMAL);
        queueService.checkInWalkIn(hana.getID(), drNadia.getID(), VisitType.CONSULTATION, QueuePriority.NORMAL);

        // Restore realistic working hours for display
        doctorService.updateDoctor(
                drKarim.getID(), 450,
                new WorkingSchedule(sunToThu, LocalTime.of(9, 0), LocalTime.of(17, 0), Duration.ofMinutes(30)),
                "Cardiology", true);
        doctorService.updateDoctor(
                drNadia.getID(), 400,
                new WorkingSchedule(satToWed, LocalTime.of(10, 0), LocalTime.of(16, 0), Duration.ofMinutes(30)),
                "Neurology", true);

        System.out.println("Seed data created successfully in data/");
        System.out.println("Logins:");
        System.out.println("  admin      / admin123  (Administrator)");
        System.out.println("  dr.karim   / doc123    (Doctor -> Dr. Karim Mansour)");
        System.out.println("  dr.nadia   / doc123    (Doctor -> Dr. Nadia El-Sayed)");
        System.out.println("  pharmacist / pharm123  (Pharmacist)");
        System.out.println("  reception  / rec123    (Receptionist)");
        System.out.println("  accountant / acc123    (Accountant)");
    }

    private static Consultation startSeededConsultation(
            AppointmentService appointmentService,
            ConsultationService consultationService,
            Patient patient,
            Doctor doctor,
            VitalSigns vitals,
            String symptoms,
            String diagnosis,
            String notes,
            List<String> tests) {
        Appointment appointment = appointmentService.createInstantAppointment(
                patient.getID(), doctor.getID(), VisitType.CONSULTATION);
        Consultation consultation = consultationService.startConsultation(appointment.getID());
        consultationService.updateConsultation(consultation.getID(), vitals, symptoms, diagnosis, notes, tests);
        return consultation;
    }

    private static User findUser(UserService userService, String username) {
        return userService.getUsers().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username))
                .findFirst()
                .orElseThrow();
    }

    private static void clearDataDirectory() throws IOException {
        Path dataDir = Path.of("data");
        if (!Files.exists(dataDir)) return;
        try (var files = Files.list(dataDir)) {
            for (Path file : files.toList()) {
                if (file.getFileName().toString().endsWith(".dat")) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }
}
