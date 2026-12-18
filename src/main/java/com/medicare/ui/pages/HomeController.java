package com.medicare.ui.pages;

import com.medicare.ui.components.ActivityItem;
import com.medicare.ui.components.StatCard;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.StackedBarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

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

    @FXML private GridPane statsGrid;
    @FXML private StatCard patientsCard;
    @FXML private StatCard appointmentsCard;
    @FXML private StatCard queueCard;
    @FXML private StatCard revenueCard;

    private Boolean isTwoByTwo;

    @FXML private StackedBarChart<String, Number> appointmentsChart;
    @FXML private VBox activityList;

    @FXML private TableView<ScheduleRow> scheduleTable;
    @FXML private TableColumn<ScheduleRow, String> timeColumn;
    @FXML private TableColumn<ScheduleRow, String> doctorColumn;
    @FXML private TableColumn<ScheduleRow, String> patientColumn;
    @FXML private TableColumn<ScheduleRow, String> departmentColumn;
    @FXML private TableColumn<ScheduleRow, String> statusColumn;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: card structure and table column bindings

        patientsCard.configure("Patients Today", AppIcon.PATIENTS, Accent.BLUE, "0");
        appointmentsCard.configure("Appointments", AppIcon.DOCTORS, Accent.TEAL, "0");
        queueCard.configure("Waiting Queue", AppIcon.HOME, Accent.AMBER, "0");
        revenueCard.configure("Revenue Today", AppIcon.EDIT, Accent.PURPLE, "0");

        // Defer layout switch so it runs on a fresh pass (avoids mid-layout overlap)
        statsGrid.widthProperty().addListener((obs, oldW, newW) ->
                Platform.runLater(() -> updateStatsLayout(newW.doubleValue())));
        updateStatsLayout(statsGrid.getWidth());

        bindColumn(timeColumn, r -> r.time);
        bindColumn(doctorColumn, r -> r.doctor);
        bindColumn(patientColumn, r -> r.patient);
        bindColumn(departmentColumn, r -> r.department);
        bindColumn(statusColumn, r -> r.status);
    }

    @Override
    public void onShow() {
        // Refresh data on every visit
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

    // Table & chart helpers
    private static <T> void bindColumn(TableColumn<T, String> column, Function<T, String> getter) {
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(getter.apply(cell.getValue())));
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
        activityList.getChildren().setAll(
                new ActivityItem("New patient registered", "10:42 AM", Accent.TEAL),
                new ActivityItem("Appointment rescheduled", "10:18 AM", Accent.BLUE),
                new ActivityItem("Prescription dispensed", "09:55 AM", Accent.GREEN),
                new ActivityItem("Payment received", "09:31 AM", Accent.PURPLE),
                new ActivityItem("Doctor checked in", "09:20 AM", Accent.AMBER)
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
