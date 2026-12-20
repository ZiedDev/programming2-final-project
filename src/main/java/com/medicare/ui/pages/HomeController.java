package com.medicare.ui.pages;

import com.medicare.Models.ActivityEvent;
import com.medicare.Services.ReportService;
import com.medicare.ui.components.ActivityItem;
import com.medicare.ui.components.StatCard;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.StackedBarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class HomeController extends PageController {

    private static final double STATS_FOUR_COL_MIN_WIDTH = 780;
    private static final DateTimeFormatter ACTIVITY_TIME = DateTimeFormatter.ofPattern("hh:mm a");

    private final Runnable refreshObserver = () -> Platform.runLater(this::refreshAll);

    @FXML private GridPane statsGrid;
    @FXML private StatCard patientsCard;
    @FXML private StatCard appointmentsCard;
    @FXML private StatCard queueCard;
    @FXML private StatCard revenueCard;

    private Boolean isTwoByTwo;

    @FXML private StackedBarChart<String, Number> appointmentsChart;
    @FXML private VBox activityList;
    @FXML private TableView<ReportService.ScheduleItem> scheduleTable;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: card structure and table columns
        patientsCard.configure("Patients Today", AppIcon.PATIENTS, Accent.BLUE, "0");
        appointmentsCard.configure("Appointments", AppIcon.APPOINTMENTS, Accent.TEAL, "0");
        queueCard.configure("Waiting Queue", AppIcon.QUEUE, Accent.AMBER, "0");
        revenueCard.configure("Revenue Today", AppIcon.BILLING, Accent.PURPLE, "0");

        // Defer layout switch so it runs on a fresh pass (avoids mid-layout overlap)
        statsGrid.widthProperty().addListener((obs, oldW, newW) ->
                Platform.runLater(() -> updateStatsLayout(newW.doubleValue())));
        updateStatsLayout(statsGrid.getWidth());

        TableBuilder.create(scheduleTable)
                .column("Time", ReportService.ScheduleItem::time).width(80)
                .column("Doctor", ReportService.ScheduleItem::doctorName).width(130)
                .column("Patient", ReportService.ScheduleItem::patientName).width(140)
                .column("Department", ReportService.ScheduleItem::department).width(130)
                .column("Status", ReportService.ScheduleItem::status).width(115)
                .scrollable();
    }

    @Override
    public void onShow() {
        context.getReportService().subscribe(refreshObserver);
        refreshAll();
    }

    @Override
    public void onHide() {
        context.getReportService().unsubscribe(refreshObserver);
    }

    private void refreshAll() {
        loadStats();
        loadChart();
        loadRecentActivity();
        loadTodaySchedule();
    }

    // Switch stats grid between 2x2 and 1x4 when crossing STATS_FOUR_COL_MIN_WIDTH
    private void updateStatsLayout(double width) {
        boolean twoByTwo = width < STATS_FOUR_COL_MIN_WIDTH;
        if (Boolean.valueOf(twoByTwo).equals(isTwoByTwo)) return;
        isTwoByTwo = twoByTwo;

        int cols = twoByTwo ? 2 : 4;
        statsGrid.getColumnConstraints().clear();
        for (int i = 0; i < cols; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / cols);
            cc.setHgrow(Priority.ALWAYS);
            statsGrid.getColumnConstraints().add(cc);
        }

        StatCard[] cards = {patientsCard, appointmentsCard, queueCard, revenueCard};
        for (int i = 0; i < cards.length; i++) {
            GridPane.setConstraints(cards[i], i % cols, i / cols);
        }
    }

    private static XYChart.Series<String, Number> buildSeries(String name, Map<String, Integer> data) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
        }
        return series;
    }

    private void loadStats() {
        ReportService.DashboardStats stats = context.getReportService().getDashboardStats();
        patientsCard.setData(String.valueOf(stats.activePatients()), "active", "Registered patients");
        appointmentsCard.setData(String.valueOf(stats.appointmentsToday()), "today", stats.awaitingCheckInToday() + " awaiting check-in");
        queueCard.setData(String.valueOf(stats.waitingQueueCount()), "waiting", "Average wait " + stats.averageWaitMinutes() + " min");
        revenueCard.setData(String.format("%,.0f", stats.revenueToday()), "EGP", String.format("Yesterday: EGP %,.0f", stats.revenueYesterday()));
    }

    private void loadChart() {
        appointmentsChart.getData().setAll(List.of(
                buildSeries("Weekly visits", context.getReportService().getWeeklyAppointmentCounts()),
                buildSeries("Completed consultations", context.getReportService().getWeeklyCompletedConsultationCounts())
        ));
    }

    private void loadRecentActivity() {
        List<ActivityEvent> recent = context.getReportService().getRecentActivity(6);
        if (recent.isEmpty()) {
            Label empty = new Label("No recent activity yet");
            empty.getStyleClass().add("muted-text");
            activityList.getChildren().setAll(empty);
            return;
        }
        activityList.getChildren().setAll(
                recent.stream()
                        .map(e -> new ActivityItem(e.getMessage(), e.getTimestamp().format(ACTIVITY_TIME), Accent.TEAL))
                        .toList()
        );
    }

    private void loadTodaySchedule() {
        scheduleTable.getItems().setAll(context.getReportService().getTodaySchedule());
    }
}
