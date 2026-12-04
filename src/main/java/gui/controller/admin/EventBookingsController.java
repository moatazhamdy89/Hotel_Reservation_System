package gui.controller.admin;

import com.hotel.enums.EventBookingStatus;
import com.hotel.manager.EventBookingManager;
import com.hotel.manager.UserManager;
import com.hotel.model.Admin;
import com.hotel.model.EventBooking;
import com.hotel.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Modality;
import gui.utils.CustomAlert;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EventBookingsController {

    private EventBookingManager eventManager;
    private final UserManager userManager = new UserManager();

    private Admin currentAdmin;

    private List<EventBooking> allBookings = new ArrayList<>();

    private final Map<Integer, String> guestNames = new HashMap<>();

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy - hh:mm a");

    // Filters

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label resultsLabel;

    // Table

    @FXML private TableView<EventBooking> bookingsTable;

    @FXML private TableColumn<EventBooking, String> idColumn;
    @FXML private TableColumn<EventBooking, String> guestColumn;
    @FXML private TableColumn<EventBooking, String> hallColumn;
    @FXML private TableColumn<EventBooking, String> startColumn;
    @FXML private TableColumn<EventBooking, String> statusColumn;

    // Booking Details

    @FXML private Label bookingIdLabel;
    @FXML private Label guestNameLabel;
    @FXML private Label hallNameLabel;
    @FXML private Label startDateLabel;
    @FXML private Label endDateLabel;
    @FXML private Label rentalPriceLabel;
    @FXML private Label depositAmountLabel;
    @FXML private Label depositStatusLabel;
    @FXML private Label bookingStatusLabel;
    @FXML private Label cancellationReasonLabel;

    // Actions

    @FXML private Button payDepositButton;
    @FXML private Button confirmButton;
    @FXML private Button cancelButton;

    @FXML private Label messageLabel;

    @FXML
    private void initialize() {

        setupTable();

        statusFilter.getItems().setAll(
                "All Statuses",
                "Pending",
                "Confirmed",
                "Cancelled"
        );

        statusFilter.setValue("All Statuses");

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters()
        );

        bookingsTable.getSelectionModel()
                .selectedItemProperty().addListener(
                        (obs, oldValue, newValue) ->
                                showBookingDetails(newValue)
                );

        showBookingDetails(null);
    }

    public void setAdmin(Admin admin) {

        currentAdmin = admin;

        if (isAdmin()) {

            eventManager = currentAdmin.manageEvent();

            loadBookings();
        }
    }

    private boolean isAdmin() {

        return currentAdmin != null
                && currentAdmin.isLoggedIn();
    }

    // Setup Table

    private void setupTable() {

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getBookingId()
                )
        );

        guestColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getGuestName(data.getValue())
                )
        );

        hallColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getHall().getHallName()
                )
        );

        startColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStartDateTime()
                                .format(formatter)
                )
        );

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getStatus(data.getValue())
                )
        );

        statusColumn.setCellFactory(column -> new TableCell<>() {

            @Override
            protected void updateItem(String status, boolean empty) {

                super.updateItem(status, empty);

                setText(null);
                setStyle("");

                if (empty || status == null) {
                    return;
                }

                setText(status);

                String color = "#102344";

                if (status.equals("Confirmed")) {
                    color = "#278050";

                } else if (status.equals("Pending")) {
                    color = "#B17B25";

                } else if (status.equals("Cancelled")) {
                    color = "#B94A48";
                }

                setStyle(
                        "-fx-text-fill: " + color + ";"
                                + "-fx-font-weight: bold;"
                );
            }
        });
    }

    // Load Bookings

    private void loadBookings() {

        if (!isAdmin()) {
            return;
        }

        try {

            guestNames.clear();

            for (User user : userManager.findAllUsers()) {

                guestNames.put(
                        user.getUserID(),
                        user.getFirstName() + " "
                                + user.getLastName()
                );
            }

            allBookings = eventManager.findAllBookings();

            applyFilters();

        } catch (Exception e) {

            allBookings.clear();
            bookingsTable.getItems().clear();

            showBookingDetails(null);

            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // Search and Filters

    @FXML
    private void applyFilters() {

        String search = searchField.getText()
                .trim().toLowerCase();

        String status = statusFilter.getValue();

        List<EventBooking> filtered = new ArrayList<>();

        for (EventBooking booking : allBookings) {

            String id = "#" + booking.getBookingId();

            String guest = getGuestName(booking)
                    .toLowerCase();

            String hall = booking.getHall()
                    .getHallName().toLowerCase();

            boolean matchesSearch =
                    id.contains(search)
                            || guest.contains(search)
                            || hall.contains(search);

            boolean matchesStatus =
                    status == null
                            || status.equals("All Statuses")
                            || status.equals(getStatus(booking));

            if (matchesSearch && matchesStatus) {
                filtered.add(booking);
            }
        }

        bookingsTable.getSelectionModel().clearSelection();

        bookingsTable.setItems(
                FXCollections.observableArrayList(filtered)
        );

        resultsLabel.setText(
                filtered.size() + " booking(s) found"
        );

        showBookingDetails(null);
    }

    @FXML
    private void clearFilters() {

        searchField.clear();

        statusFilter.setValue("All Statuses");

        applyFilters();
    }

    @FXML
    private void refresh() {

        loadBookings();
    }

    // Selected Booking Details

    private void showBookingDetails(EventBooking booking) {

        payDepositButton.setDisable(true);
        confirmButton.setDisable(true);
        cancelButton.setDisable(true);

        if (booking == null) {

            bookingIdLabel.setText("—");
            guestNameLabel.setText("—");
            hallNameLabel.setText("—");
            startDateLabel.setText("—");
            endDateLabel.setText("—");
            rentalPriceLabel.setText("—");
            depositAmountLabel.setText("—");
            depositStatusLabel.setText("—");
            bookingStatusLabel.setText("—");
            cancellationReasonLabel.setText("—");

            messageLabel.setText(
                    "Select a booking to view its details."
            );

            return;
        }

        bookingIdLabel.setText(
                "#" + booking.getBookingId()
        );

        guestNameLabel.setText(getGuestName(booking));

        hallNameLabel.setText(
                booking.getHall().getHallName()
        );

        startDateLabel.setText(
                booking.getStartDateTime().format(formatter)
        );

        endDateLabel.setText(
                booking.getEndDateTime().format(formatter)
        );

        rentalPriceLabel.setText(
                booking.getHall().getRentalPrice() + " EGP"
        );

        depositAmountLabel.setText(
                booking.getDepositAmount() + " EGP"
        );

        depositStatusLabel.setText(
                booking.isDepositPaid() ? "Paid" : "Unpaid"
        );

        bookingStatusLabel.setText(getStatus(booking));

        cancellationReasonLabel.setText(
                booking.getCancellationReason() == null
                        ? "—"
                        : booking.getCancellationReason()
        );

        if (!isAdmin()) {
            return;
        }

        // Pending Booking

        if (booking.getStatus() == EventBookingStatus.PENDING) {

            payDepositButton.setDisable(
                    booking.isDepositPaid()
            );

            confirmButton.setDisable(
                    !booking.isDepositPaid()
            );

            cancelButton.setDisable(false);

            if (booking.isDepositPaid()) {

                messageLabel.setText(
                        "Deposit paid. Booking can be confirmed."
                );

            } else {

                messageLabel.setText(
                        "Deposit must be paid before confirmation."
                );
            }

            // Confirmed Booking

        } else if (booking.getStatus()
                == EventBookingStatus.CONFIRMED) {

            cancelButton.setDisable(false);

            messageLabel.setText(
                    "This booking is confirmed."
            );

            // Cancelled Booking

        } else {

            messageLabel.setText(
                    "This booking has been cancelled."
            );
        }
    }

    // Pay Deposit

    @FXML
    private void handlePayDeposit() {

        if (!isAdmin()) {
            return;
        }

        try {

            EventBooking booking = getSelectedBooking();

            if (booking == null) {
                return;
            }

            if (booking.getStatus() != EventBookingStatus.PENDING
                    || booking.isDepositPaid()) {

                showError("Deposit cannot be paid for this booking.");

                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    bookingsTable.getScene().getWindow(),
                    "Pay Deposit",
                    "Confirm that "
                            + booking.getDepositAmount()
                            + " EGP has been received?",
                    "Pay Deposit"
            );

            if (!confirmed || !isAdmin()) {
                return;
            }

            EventBooking updated = eventManager.payDeposit(
                    booking.getBookingId()
            );

            if (updated == null) {

                showError("Unable to record deposit payment.");

                return;
            }

            loadBookings();

            showSuccess(
                    "Deposit Paid",
                    "Deposit payment recorded successfully."
            );

        } catch (Exception e) {

            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // Confirm Booking

    @FXML
    private void handleConfirmBooking() {

        if (!isAdmin()) {
            return;
        }

        try {

            EventBooking booking = getSelectedBooking();

            if (booking == null) {
                return;
            }

            if (booking.getStatus() != EventBookingStatus.PENDING
                    || !booking.isDepositPaid()) {

                showError(
                        "Booking must be pending with a paid deposit."
                );

                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    bookingsTable.getScene().getWindow(),
                    "Confirm Booking",
                    "Are you sure you want to confirm booking #"
                            + booking.getBookingId() + "?",
                    "Confirm"
            );

            if (!confirmed || !isAdmin()) {
                return;
            }

            boolean updated = eventManager.confirmBooking(
                    booking.getBookingId()
            );

            if (!updated) {

                showError("Unable to confirm booking.");

                return;
            }

            loadBookings();

            showSuccess(
                    "Booking Confirmed",
                    "Event booking confirmed successfully."
            );

        } catch (Exception e) {

            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // Cancel Booking

    @FXML
    private void handleCancelBooking() {

        if (!isAdmin()) {
            return;
        }

        try {

            EventBooking booking = getSelectedBooking();

            if (booking == null) {
                return;
            }

            if (booking.getStatus() != EventBookingStatus.PENDING
                    && booking.getStatus()
                    != EventBookingStatus.CONFIRMED) {

                showError("This booking cannot be cancelled.");
                return;
            }

            String reason = showCancellationDialog(
                    booking.getBookingId()
            );

            if (reason == null || !isAdmin()) {
                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    bookingsTable.getScene().getWindow(),
                    "Cancel Booking",
                    "Are you sure you want to cancel this event booking?"
                            + "\nReason: " + reason,
                    "Cancel Booking"
            );

            if (!confirmed || !isAdmin()) {
                return;
            }

            boolean cancelled = eventManager.cancelBooking(
                    booking.getBookingId(),
                    reason
            );

            if (!cancelled) {

                showError("Unable to cancel booking.");
                return;
            }

            loadBookings();

            showSuccess(
                    "Booking Cancelled",
                    "Event booking cancelled successfully."
            );

        } catch (Exception e) {

            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // Helper Methods

    private EventBooking getSelectedBooking() {

        EventBooking selected = bookingsTable
                .getSelectionModel().getSelectedItem();

        if (selected == null) {

            showError("Please select a booking first.");

            return null;
        }

        EventBooking booking = eventManager.findBookingById(
                selected.getBookingId()
        );

        if (booking == null) {

            showError("Booking not found.");

            loadBookings();
        }

        return booking;
    }

    private String showCancellationDialog(int bookingId) {

        Stage dialog = new Stage();

        dialog.initStyle(StageStyle.UNDECORATED);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initOwner(bookingsTable.getScene().getWindow());
        dialog.setResizable(false);

        String[] result = {null};

        VBox root = new VBox(16);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        root.setStyle(
                "-fx-background-color: #FCF7F3;"
                        + "-fx-border-color: #D6B477;"
                        + "-fx-border-width: 2;"
        );

        // Hotel Header

        Label crown = new Label("♛");

        crown.setStyle(
                "-fx-font-size: 38px;"
                        + "-fx-text-fill: #B17B25;"
        );

        Label hotelName = new Label("Elite Hotel");

        hotelName.setStyle(
                "-fx-font-size: 26px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #102344;"
        );

        Label subtitle = new Label("HOTEL RESERVATION SYSTEM");

        subtitle.setStyle(
                "-fx-font-size: 10px;"
                        + "-fx-text-fill: #B17B25;"
        );

        VBox header = new VBox(2, crown, hotelName, subtitle);

        header.setAlignment(Pos.CENTER);

        // Dialog Title

        Label title = new Label("Cancel Event Booking");

        title.setStyle(
                "-fx-font-size: 22px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #102344;"
        );

        Label description = new Label(
                "Please provide a reason for cancelling booking #"
                        + bookingId + "."
        );

        description.setWrapText(true);
        description.setStyle("-fx-text-fill: #687180;");

        // Cancellation Reason

        Label reasonLabel = new Label("Cancellation Reason");

        reasonLabel.setStyle(
                "-fx-font-weight: bold;"
                        + "-fx-text-fill: #102344;"
        );

        TextArea reasonField = new TextArea();

        reasonField.setPromptText("Enter cancellation reason...");
        reasonField.setWrapText(true);
        reasonField.setPrefRowCount(4);
        reasonField.setPrefHeight(100);

        reasonField.getStyleClass().add("receptionist-input");

        Label hint = new Label("Maximum 255 characters");

        hint.setStyle(
                "-fx-font-size: 11px;"
                        + "-fx-text-fill: #687180;"
        );

        Label errorLabel = new Label();

        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #B94A48;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        VBox form = new VBox(7,
                reasonLabel,
                reasonField,
                hint,
                errorLabel
        );

        // Action Buttons

        Button backButton = new Button("Go Back");

        backButton.setPrefHeight(40);
        backButton.setMaxWidth(Double.MAX_VALUE);
        backButton.setCancelButton(true);

        backButton.getStyleClass().add(
                "receptionist-secondary-button"
        );

        Button cancelBookingButton = new Button("Cancel Booking");

        cancelBookingButton.setPrefHeight(40);
        cancelBookingButton.setMaxWidth(Double.MAX_VALUE);

        cancelBookingButton.setStyle(
                "-fx-background-color: #B94A48;"
                        + "-fx-background-radius: 8;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-weight: bold;"
                        + "-fx-cursor: hand;"
        );

        backButton.setOnAction(e -> dialog.close());

        cancelBookingButton.setOnAction(e -> {

            String reason = reasonField.getText().trim();

            if (reason.isEmpty()) {

                errorLabel.setText(
                        "Please enter a cancellation reason."
                );

                errorLabel.setVisible(true);
                errorLabel.setManaged(true);

                return;
            }

            if (reason.length() > 255) {

                errorLabel.setText(
                        "Reason must not exceed 255 characters."
                );

                errorLabel.setVisible(true);
                errorLabel.setManaged(true);

                return;
            }

            result[0] = reason;

            dialog.close();
        });

        HBox actions = new HBox(12,
                backButton,
                cancelBookingButton
        );

        HBox.setHgrow(backButton, Priority.ALWAYS);
        HBox.setHgrow(cancelBookingButton, Priority.ALWAYS);

        // Footer

        Label footer = new Label(
                "Elite Hotel • Excellence in Hospitality"
        );

        footer.setStyle(
                "-fx-font-size: 11px;"
                        + "-fx-text-fill: #B17B25;"
        );

        root.getChildren().addAll(
                header,
                new Separator(),
                title,
                description,
                form,
                actions,
                new Separator(),
                footer
        );

        Scene scene = new Scene(root, 420, 510);

        scene.getStylesheets().add(
                getClass().getResource("/css/shared.css")
                        .toExternalForm()
        );

        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();

        return result[0];
    }

    private String getGuestName(EventBooking booking) {

        if (booking.getGuest() != null) {

            return guestNames.getOrDefault(
                    booking.getGuest().getUserID(),
                    "Unknown Guest"
            );
        }

        if (booking.getExternalClientName() != null) {

            return booking.getExternalClientName();
        }

        return "Unknown Client";
    }

    private String getStatus(EventBooking booking) {

        switch (booking.getStatus()) {

            case PENDING:
                return "Pending";

            case CONFIRMED:
                return "Confirmed";

            case CANCELLED:
                return "Cancelled";

            default:
                return "Unknown";
        }
    }

    private void showError(String message) {

        CustomAlert.error(
                bookingsTable.getScene() == null
                        ? null
                        : bookingsTable.getScene().getWindow(),
                "Error",
                message == null
                        ? "Something went wrong."
                        : message
        );
    }

    private void showSuccess(String title, String message) {

        CustomAlert.success(
                bookingsTable.getScene().getWindow(),
                title,
                message,
                "OK"
        );
    }
}