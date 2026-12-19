package com.medicare.Services;

import com.medicare.Models.ActivityEvent;
import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.QueueEntry;
import com.medicare.ui.core.Route;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportService {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] DAY_LABELS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    public record DashboardStats(
            int activePatients,
            int appointmentsToday,
            int awaitingCheckInToday,
            int waitingQueueCount,
            long averageWaitMinutes,
            double revenueToday,
            double revenueYesterday) {}

    public record ScheduleItem(
            String time,
            String doctorName,
            String patientName,
            String department,
            String status) {}

    private final AuthService authService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final ConsultationService consultationService;
    private final BillingService billingService;

    public ReportService(
            AuthService authService,
            PatientService patientService,
            DoctorService doctorService,
            AppointmentService appointmentService,
            QueueService queueService,
            ConsultationService consultationService,
            BillingService billingService) {
        this.authService = authService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
        this.queueService = queueService;
        this.consultationService = consultationService;
        this.billingService = billingService;
    }

    public DashboardStats getDashboardStats() {
        authService.requireAuthorization(Route.HOME, Action.READ);
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        int activePatients = patientService.getActivePatients().size();
        List<Appointment> todayAppointments = appointmentService.getAppointmentsByDate(today);
        int appointmentsToday = (int) todayAppointments.stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.NO_SHOW)
                .count();
        int awaitingCheckInToday = (int) todayAppointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.BOOKED)
                .count();

        List<QueueEntry> waiting = queueService.getWaitingQueue();
        int waitingCount = waiting.size();
        long avgWaitMinutes = waiting.isEmpty() ? 0 : Math.round(
                waiting.stream()
                        .mapToLong(e -> Math.max(0, Duration.between(e.getCheckedInAt(), now).toMinutes()))
                        .average()
                        .orElse(0));

        double revenueToday = billingService.getRevenueForDate(today);
        double revenueYesterday = billingService.getRevenueForDate(today.minusDays(1));

        return new DashboardStats(
                activePatients,
                appointmentsToday,
                awaitingCheckInToday,
                waitingCount,
                avgWaitMinutes,
                revenueToday,
                revenueYesterday);
    }

    public Map<String, Integer> getWeeklyAppointmentCounts() {
        authService.requireAuthorization(Route.HOME, Action.READ);
        LocalDate monday = LocalDate.now().with(DayOfWeek.MONDAY);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            int count = (int) appointmentService.getAppointmentsByDate(day).stream()
                    .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                            && a.getStatus() != AppointmentStatus.NO_SHOW)
                    .count();
            counts.put(DAY_LABELS[i], count);
        }
        return counts;
    }

    public Map<String, Integer> getWeeklyCompletedConsultationCounts() {
        authService.requireAuthorization(Route.HOME, Action.READ);
        LocalDate monday = LocalDate.now().with(DayOfWeek.MONDAY);
        List<Consultation> completed = consultationService.getCompletedConsultations();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            int count = (int) completed.stream()
                    .filter(c -> c.getDateTime() != null && day.equals(c.getDateTime().toLocalDate()))
                    .count();
            counts.put(DAY_LABELS[i], count);
        }
        return counts;
    }

    public List<ScheduleItem> getTodaySchedule() {
        authService.requireAuthorization(Route.HOME, Action.READ);
        return appointmentService.getAppointmentsByDate(LocalDate.now()).stream()
                .map(a -> {
                    Doctor doctor = doctorService.findById(a.getDoctorID());
                    Patient patient = patientService.findById(a.getPatientID());
                    return new ScheduleItem(
                            a.getDateTime().format(TIME_FMT),
                            doctor == null ? "Unknown" : doctor.getName(),
                            patient == null ? "Unknown" : patient.getName(),
                            a.getDepartmentName(),
                            a.getStatus().toString());
                })
                .toList();
    }

    public List<ActivityEvent> getRecentActivity(int limit) {
        authService.requireAuthorization(Route.HOME, Action.READ);
        return ActivityLog.getInstance().getRecent(limit);
    }

    public void subscribe(Runnable observer) {
        patientService.subscribe(observer);
        appointmentService.subscribe(observer);
        queueService.subscribe(observer);
        consultationService.subscribe(observer);
        billingService.subscribe(observer);
        ActivityLog.getInstance().subscribe(observer);
    }

    public void unsubscribe(Runnable observer) {
        patientService.unsubscribe(observer);
        appointmentService.unsubscribe(observer);
        queueService.unsubscribe(observer);
        consultationService.unsubscribe(observer);
        billingService.unsubscribe(observer);
        ActivityLog.getInstance().unsubscribe(observer);
    }
}
