package com.medicare.ui.pages;

import com.medicare.Models.ActivityEvent;
import com.medicare.Services.ActivityLog;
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

public class HomeController extends PageController {

    private static class ScheduleRow {
        final String time, doctor, patient, department, status;

        ScheduleRow(String time, String doctor, String patient, String department, String status) {
            this.time = time;
            this.doctor = doctor;
            this.patient = patient;
            this.department = department;
            this.status = status;
        }
    }

    private static final double STATS_FOUR_COL_MIN_WIDTH = 780;
    private static final DateTimeFormatter ACTIVITY_TIME = DateTimeFormatter.ofPattern("hh:mm a");

    private final Runnable activityObserver = () -> Platform.runLater(this::loadRecentActivity);

    @FXML private GridPane statsGrid;
    @FXML private StatCard patientsCard;
    @FXML private StatCard appointmentsCard;
    @FXML private StatCard queueCard;
    @FXML private StatCard revenueCard;

    private Boolean isTwoByTwo;

    @FXML private StackedBarChart<String, Number> appointmentsChart;
    @FXML private VBox activityList;
    @FXML private TableView<ScheduleRow> scheduleTable;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: card structure and table columns
        patientsCard.configure("Patients Today", AppIcon.PATIENTS, Accent.BLUE, "0");
        appointmentsCard.configure("Appointments", AppIcon.DOCTORS, Accent.TEAL, "0");
        queueCard.configure("Waiting Queue", AppIcon.HOME, Accent.AMBER, "0");
        revenueCard.configure("Revenue Today", AppIcon.EDIT, Accent.PURPLE, "0");

        // Defer layout switch so it runs on a fresh pass (avoids mid-layout overlap)
        statsGrid.widthProperty().addListener((obs, oldW, newW) ->
                Platform.runLater(() -> updateStatsLayout(newW.doubleValue())));
        updateStatsLayout(statsGrid.getWidth());

        TableBuilder.create(scheduleTable)
                .column("Time", r -> r.time).width(80)
                .column("Doctor", r -> r.doctor).width(130)
                .column("Patient", r -> r.patient).width(140)
                .column("Department", r -> r.department).width(130)
                .column("Status", r -> r.status).width(115)
                .scrollable();
    }

    @Override
    public void onShow() {
        ActivityLog.getInstance().subscribe(activityObserver);
        // Refresh data on every visit
        loadStats();
        loadChart();
        loadRecentActivity();
        loadTodaySchedule();
    }

    @Override
    public void onHide() {
        ActivityLog.getInstance().unsubscribe(activityObserver);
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

    private static XYChart.Series<String, Number> buildSeries(String name, String[] labels, int... values) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        for (int i = 0; i < labels.length; i++) {
            series.getData().add(new XYChart.Data<>(labels[i], values[i]));
        }
        return series;
    }

    // Placeholder data (replace with services later)
    private void loadStats() {
        patientsCard.setData("128", "patients", "+12% vs yesterday");
        appointmentsCard.setData("42", "visits", "8 awaiting check-in");
        queueCard.setData("14", "waiting", "Average wait 18 min");
        revenueCard.setData("4,820", "EGP", "+8.4% this week");
    }

    private void loadChart() {
        String[] days = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        appointmentsChart.getData().setAll(List.of(
                buildSeries("Weekly visits", days, 24, 32, 28, 40, 35, 46, 42),
                buildSeries("Completed consultations", days, 18, 22, 20, 30, 24, 34, 31)
        ));
    }

    private void loadRecentActivity() {
        List<ActivityEvent> recent = ActivityLog.getInstance().getRecent(5);
        if (recent.isEmpty()) {
            Label empty = new Label("No recent activity yet");
            empty.getStyleClass().add("text-muted");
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
        scheduleTable.getItems().setAll(
                new ScheduleRow("09:00", "Dr. Ahmed", "Mona Hassan", "Cardiology", "Completed"),
                new ScheduleRow("10:30", "Dr. Karim", "Omar Adel", "Pediatrics", "In Progress"),
                new ScheduleRow("11:15", "Dr. Lina", "Youssef Ali", "Dermatology", "Scheduled"),
                new ScheduleRow("01:00", "Dr. Hany", "Nourhan Mostafa", "Orthopedics", "Scheduled")
        );
    }
}
