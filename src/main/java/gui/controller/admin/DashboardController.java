package gui.controller.admin;
import com.hotel.model.Admin;

import com.hotel.enums.RoomStatus;
import com.hotel.manager.DashboardManager;

import gui.utils.CustomAlert;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.Node;
import javafx.beans.value.ObservableValue;
import javafx.util.Duration;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.time.Month;
import java.time.format.TextStyle;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DashboardController {

    private final DashboardManager dashboardManager =
            new DashboardManager();


    // ==============================
    // PAGE HEADER
    // ==============================

    @FXML private Label welcomeLabel;

    @FXML private Label dateLabel;


    // ==============================
    // MAIN KPIs
    // ==============================

    @FXML private Label revenueLabel;

    @FXML private Label ratingLabel;

    @FXML private Label reviewsLabel;

    @FXML private Label occupancyLabel;

    @FXML private Label occupiedRoomsLabel;


    // ==============================
    // DAILY KPIs
    // ==============================

    @FXML private Label checkOutsLabel;

    @FXML private Label checkInsLabel;

    @FXML private Label newBookingsLabel;

    @FXML private Label cancellationsLabel;


    // ==============================
    // CHARTS
    // ==============================

    @FXML private PieChart roomStatusChart;

    @FXML private BarChart<String, Number> roomTypeChart;

    @FXML private LineChart<String, Number>
            annualRevenueChart;



    public void setAdmin(Admin admin) {

        welcomeLabel.setText(
                "Welcome back, " + admin.getFirstName() + "!"
        );
    }

    // ==============================
    // INITIALIZATION
    // ==============================



    @FXML
    private void initialize() {

        refresh();
    }


    // ==============================
    // REFRESH DASHBOARD
    // ==============================

    @FXML
    private void refresh() {

        try {

            LocalDate today = LocalDate.now();

            dashboardManager.setReportDate(today);

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern(
                            "EEEE, MMMM d, yyyy",
                            Locale.ENGLISH
                    );

            dateLabel.setText(today.format(formatter));

            loadMainKPIs();

            loadDailyKPIs();

            loadRoomStatusChart();

            loadRoomTypeChart();

            loadAnnualRevenueChart();

        } catch (Exception e) {

            e.printStackTrace();

            showError("Could not load dashboard.");
        }
    }


    // ==============================
    // MAIN KPIs
    // ==============================

    private void loadMainKPIs() {

        // TOTAL REVENUE

        revenueLabel.setText(
                String.format(
                        Locale.US,
                        "%,.2f",
                        dashboardManager.calculateTotalRevenue()
                )
        );


        // GUEST RATING

        long totalReviews =
                dashboardManager.calculateTotalReviews();

        if (totalReviews == 0) {

            ratingLabel.setText("—");

            reviewsLabel.setText("No reviews yet");

        } else {

            ratingLabel.setText(
                    String.format(
                            Locale.US,
                            "%.1f / 5",
                            dashboardManager
                                    .calculateAverageGuestRating()
                    )
            );

            reviewsLabel.setText(
                    "Based on " + totalReviews + " reviews"
            );
        }


        // OCCUPANCY RATE

        occupancyLabel.setText(
                String.format(
                        Locale.US,
                        "%.1f%%",
                        dashboardManager.calculateOccupancyRate()
                )
        );

        int occupiedRooms =
                dashboardManager.calculateRoomsCountByStatus(
                        RoomStatus.OCCUPIED
                );

        int totalRooms = 0;

        for (RoomStatus status : RoomStatus.values()) {

            totalRooms +=
                    dashboardManager.calculateRoomsCountByStatus(
                            status
                    );
        }

        occupiedRoomsLabel.setText(
                occupiedRooms + " of "
                        + totalRooms + " rooms occupied"
        );
    }


    // ==============================
    // DAILY KPIs
    // ==============================

    private void loadDailyKPIs() {

        checkOutsLabel.setText(
                String.valueOf(
                        dashboardManager.calculateCheckOutsCount()
                )
        );

        checkInsLabel.setText(
                String.valueOf(
                        dashboardManager.calculateCheckInsCount()
                )
        );

        newBookingsLabel.setText(
                String.valueOf(
                        dashboardManager.calculateNewBookingsCount()
                )
        );

        cancellationsLabel.setText(
                String.valueOf(
                        dashboardManager.calculateCancellationsCount()
                )
        );
    }


    // ==============================
    // PIE CHART - ROOM STATUS
    // ==============================

    private void loadRoomStatusChart() {

        roomStatusChart.getData().clear();

        int occupied =
                dashboardManager.calculateRoomsCountByStatus(
                        RoomStatus.OCCUPIED
                );

        int available =
                dashboardManager.calculateRoomsCountByStatus(
                        RoomStatus.AVAILABLE
                );

        int cleaning =
                dashboardManager.calculateRoomsCountByStatus(
                        RoomStatus.UNDER_CLEANING
                );

        int maintenance =
                dashboardManager.calculateRoomsCountByStatus(
                        RoomStatus.UNDER_MAINTAINANCE
                );

        roomStatusChart.setAnimated(false);

        roomStatusChart.getData().addAll(

                new PieChart.Data(
                        "Occupied (" + occupied + ")",
                        occupied
                ),

                new PieChart.Data(
                        "Available (" + available + ")",
                        available
                ),

                new PieChart.Data(
                        "Under Cleaning (" + cleaning + ")",
                        cleaning
                ),

                new PieChart.Data(
                        "Maintenance (" + maintenance + ")",
                        maintenance
                )
        );

        int total = occupied + available + cleaning + maintenance;

        for (PieChart.Data data : roomStatusChart.getData()) {
            double percentage = total == 0 ? 0 : data.getPieValue() * 100 / total;
            String message = data.getName() + " rooms\n"
                    + String.format(Locale.US, "%.1f%% of all rooms", percentage);
            installChartTooltip(data.nodeProperty(), message);
        }
    }


    // ==============================
    // BAR CHART - ROOM TYPES
    // ==============================

    private void loadRoomTypeChart() {
        roomTypeChart.setAnimated(false);
        roomTypeChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Bookings");
        int year = dashboardManager.getReportDate().getYear();
        String[] types = {"Single", "Double", "Suite", "VIP"};
        for (String type : types) {
            int count = dashboardManager.calculateBookingsByRoomType(type, year);
            XYChart.Data<String, Number> data = new XYChart.Data<>(type, count);
            installChartTooltip(data.nodeProperty(), type + " Room\n" + count + " bookings in " + year);
            series.getData().add(data);
        }
        roomTypeChart.getData().add(series);
    }

    // LINE CHART - ANNUAL REVENUE
    private void loadAnnualRevenueChart() {
        annualRevenueChart.setAnimated(false);
        annualRevenueChart.setCreateSymbols(true);
        annualRevenueChart.getData().clear();
        int year = dashboardManager.getReportDate().getYear();
        BigDecimal[] monthly = dashboardManager.calculateAnnualRevenue(year);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Paid invoice totals");
        for (int i = 0; i < 12; i++) {
            Month month = Month.of(i + 1);
            String name = month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            XYChart.Data<String, Number> point = new XYChart.Data<>(name, monthly[i]);
            String message = month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + year + "\n" + String.format(Locale.US, "EGP %,.2f", monthly[i]);
            installChartTooltip(point.nodeProperty(), message);
            series.getData().add(point);
        }
        annualRevenueChart.getData().add(series);
    }

    // ==============================
    // CHART INTERACTION
    // ==============================

    private void installChartTooltip(
            ObservableValue<Node> nodeProperty, String message) {

        Tooltip tooltip = new Tooltip(message);
        tooltip.getStyleClass().add("dashboard-chart-tooltip");
        tooltip.setShowDelay(Duration.millis(150));
        tooltip.setHideDelay(Duration.millis(100));
        tooltip.setShowDuration(Duration.seconds(15));

        if (nodeProperty.getValue() != null) {
            attachTooltip(nodeProperty.getValue(), tooltip);
        }

        nodeProperty.addListener((observable, oldNode, newNode) -> {
            if (oldNode != null) {
                Tooltip.uninstall(oldNode, tooltip);
            }
            if (newNode != null) {
                attachTooltip(newNode, tooltip);
            }
        });
    }

    private void attachTooltip(Node node, Tooltip tooltip) {
        Tooltip.install(node, tooltip);
        node.getStyleClass().add("dashboard-interactive-chart-item");
    }


    // ==============================
    // ERROR ALERT
    // ==============================

    private void showError(String message) {

        CustomAlert.error(
                dateLabel.getScene() == null
                        ? null
                        : dateLabel.getScene().getWindow(),
                "Error",
                message
        );
    }
}
