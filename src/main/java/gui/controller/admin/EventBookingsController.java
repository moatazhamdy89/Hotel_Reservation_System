package gui.controller.admin;

import com.hotel.enums.EventBookingStatus;
import com.hotel.manager.EventBookingManager;
import com.hotel.manager.InvoiceManager;
import com.hotel.manager.UserManager;
import com.hotel.model.*;
        import gui.utils.CustomAlert;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

        import java.time.format.DateTimeFormatter;
import java.util.*;

public class EventBookingsController {

    private Admin currentAdmin;
    private EventBookingManager eventManager;

    private final InvoiceManager invoiceManager = new InvoiceManager();
    private final UserManager userManager = new UserManager();

    private List<EventBooking> allBookings = new ArrayList<>();
    private final Map<Integer, String> guestNames = new HashMap<>();

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy - hh:mm a");

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label resultsLabel;

    @FXML private TableView<EventBooking> bookingsTable;

    @FXML private TableColumn<EventBooking, String> idColumn,
            guestColumn, hallColumn, startColumn, statusColumn;

    @FXML private Label bookingIdLabel, guestNameLabel,
            hallNameLabel, startDateLabel, endDateLabel,
            rentalPriceLabel, depositAmountLabel, depositStatusLabel,
            bookingStatusLabel, invoiceStatusLabel, remainingAmountLabel,
            cancellationReasonLabel, messageLabel;

    @FXML private Button cancelButton;

    // ==================== INITIALIZATION ====================

    @FXML
    private void initialize() {
        setupTable();

        statusFilter.getItems().setAll(
                "All Statuses", "Pending", "Confirmed", "Cancelled");

        statusFilter.setValue("All Statuses");

        searchField.textProperty().addListener(
                (obs, old, value) -> applyFilters());

        bookingsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, booking) -> showDetails(booking));

        showDetails(null);
    }

    public void setAdmin(Admin admin) {
        currentAdmin = admin;

        if (isAdmin()) {
            eventManager = admin.manageEvent();
            loadBookings();
        }
    }

    private boolean isAdmin() {
        return currentAdmin != null && currentAdmin.isLoggedIn();
    }

    // ==================== TABLE ====================

    private void setupTable() {
        idColumn.setCellValueFactory(d ->
                new SimpleStringProperty("#" + d.getValue().getBookingId()));

        guestColumn.setCellValueFactory(d ->
                new SimpleStringProperty(getGuestName(d.getValue())));

        hallColumn.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getHall().getHallName()));

        startColumn.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getStartDateTime().format(formatter)));

        statusColumn.setCellValueFactory(d ->
                new SimpleStringProperty(getStatus(d.getValue())));

        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                setText(empty ? null : status);
                setStyle("");

                if (empty || status == null) {
                    return;
                }

                String color = switch (status) {
                    case "Confirmed" -> "#278050";
                    case "Pending" -> "#B17B25";
                    case "Cancelled" -> "#B94A48";
                    default -> "#102344";
                };

                setStyle("-fx-text-fill:" + color + "; -fx-font-weight:bold;");
            }
        });
    }

    // ==================== LOAD BOOKINGS ====================


    private void loadBookings() {
        if (!isAdmin()) {
            return;
        }

        try {
            guestNames.clear();

            for (User user : userManager.findAllUsers()) {
                guestNames.put(user.getUserID(),
                        user.getFirstName() + " " + user.getLastName());
            }

            allBookings = eventManager.findAllBookings();
            applyFilters();

        } catch (Exception e) {
            allBookings = new ArrayList<>();
            applyFilters();
            showError(e.getMessage());
        }
    }

    // ==================== FILTERS ====================

    @FXML
    private void applyFilters() {
        String search = searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();

        List<EventBooking> filtered = new ArrayList<>();

        for (EventBooking booking : allBookings) {
            boolean matchesSearch =
                    ("#" + booking.getBookingId()).contains(search)
                            || getGuestName(booking).toLowerCase().contains(search)
                            || booking.getHall().getHallName().toLowerCase().contains(search);

            boolean matchesStatus = status == null
                    || status.equals("All Statuses")
                    || status.equals(getStatus(booking));

            if (matchesSearch && matchesStatus) {
                filtered.add(booking);
            }
        }

        bookingsTable.getSelectionModel().clearSelection();
        bookingsTable.setItems(FXCollections.observableArrayList(filtered));
        resultsLabel.setText(filtered.size() + " booking(s) found");

        showDetails(null);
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

    // ==================== BOOKING DETAILS ====================

    private void showDetails(EventBooking booking) {
        cancelButton.setDisable(true);
        invoiceStatusLabel.setText("—");
        remainingAmountLabel.setText("—");

        if (booking == null) {
            for (Label label : List.of(
                    bookingIdLabel, guestNameLabel, hallNameLabel,
                    startDateLabel, endDateLabel, rentalPriceLabel,
                    depositAmountLabel, depositStatusLabel,
                    bookingStatusLabel, cancellationReasonLabel)) {

                label.setText("—");
            }

            messageLabel.setText("Select a booking to view its details.");
            return;
        }

        bookingIdLabel.setText("#" + booking.getBookingId());
        guestNameLabel.setText(getGuestName(booking));
        hallNameLabel.setText(booking.getHall().getHallName());

        startDateLabel.setText(booking.getStartDateTime().format(formatter));
        endDateLabel.setText(booking.getEndDateTime().format(formatter));

        rentalPriceLabel.setText(booking.getHall().getRentalPrice() + " EGP");
        depositAmountLabel.setText(booking.getDepositAmount() + " EGP");
        depositStatusLabel.setText(booking.isDepositPaid() ? "Paid" : "Unpaid");
        bookingStatusLabel.setText(getStatus(booking));

        cancellationReasonLabel.setText(booking.getCancellationReason() == null
                ? "—" : booking.getCancellationReason());

        if (!isAdmin()) {
            return;
        }

        try {
            EventInvoice invoice =
                    invoiceManager.findEventInvoiceByBookingId(booking.getBookingId());

            boolean paid = invoice != null && invoice.isPaid();
            EventBookingStatus status = booking.getStatus();

            invoiceStatusLabel.setText(invoice == null
                    ? "Not Created" : paid ? "Paid" : "Unpaid");

            if (invoice != null && status != EventBookingStatus.CANCELLED) {
                remainingAmountLabel.setText(paid
                        ? "0 EGP" : invoice.getRemainingAmount() + " EGP");
            }


            boolean canCancel = !paid
                    && (status == EventBookingStatus.PENDING
                    || status == EventBookingStatus.CONFIRMED);

            cancelButton.setDisable(!canCancel);

            switch (status) {
                case PENDING:
                    messageLabel.setText("Waiting for deposit payment.");
                    break;

                case CONFIRMED:
                    messageLabel.setText(invoice == null
                            ? "Invoice not found."
                            : paid ? "This booking is fully paid."
                            : "Booking confirmed. Waiting for remaining payment.");
                    break;

                case CANCELLED:
                    if (invoice != null && !paid) {
                        invoiceStatusLabel.setText("Payment Blocked");
                    }

                    messageLabel.setText(
                            "Booking cancelled. Deposit is non-refundable.");
                    break;
            }

        } catch (Exception e) {
            messageLabel.setText("Unable to load invoice details.");
            showError(e.getMessage());
        }
    }

    // ==================== CANCEL BOOKING ====================

    @FXML
    private void handleCancelBooking() {
        if (!isAdmin()) {
            return;
        }

        EventBooking selected = bookingsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showError("Please select a booking first.");
            return;
        }

        try {
            EventBooking booking = eventManager.findBookingById(selected.getBookingId());

            if (booking == null) {
                showError("Booking not found.");
                loadBookings();
                return;
            }

            if (booking.getStatus() != EventBookingStatus.PENDING
                    && booking.getStatus() != EventBookingStatus.CONFIRMED) {

                showError("This booking cannot be cancelled.");
                return;
            }

            EventInvoice invoice =
                    invoiceManager.findEventInvoiceByBookingId(booking.getBookingId());

            if (invoice != null && invoice.isPaid()) {
                showError("Fully paid bookings cannot be cancelled.");
                return;
            }

            String reason = getCancellationReason();

            if (reason == null || !isAdmin()) {
                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    bookingsTable.getScene().getWindow(),
                    "Cancel Booking",
                    "Cancel booking #" + booking.getBookingId()
                            + "?\nReason: " + reason
                            + "\nAny paid deposit is non-refundable.",
                    "Cancel Booking"
            );

            if (!confirmed || !isAdmin()) {
                return;
            }

            if (!eventManager.cancelBooking(booking.getBookingId(), reason)) {
                showError("Unable to cancel booking.");
                return;
            }

            loadBookings();

            CustomAlert.success(
                    bookingsTable.getScene().getWindow(),
                    "Booking Cancelled",
                    "Event booking cancelled successfully.",
                    "OK"
            );

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private String getCancellationReason() {
        return CustomAlert.input(
                bookingsTable.getScene().getWindow(),
                "Cancel Event Booking",
                "Please enter the reason for cancelling this booking.",
                "Continue"
        );
    }

    // ==================== HELPERS ====================

    private String getGuestName(EventBooking booking) {
        if (booking.getGuest() != null) {
            return guestNames.getOrDefault(
                    booking.getGuest().getUserID(), "Unknown Guest");
        }


        return booking.getExternalClientName() == null
                ? "Unknown Client" : booking.getExternalClientName();
    }

    private String getStatus(EventBooking booking) {
        return switch (booking.getStatus()) {
            case PENDING -> "Pending";
            case CONFIRMED -> "Confirmed";
            case CANCELLED -> "Cancelled";
            default -> "Unknown";
        };
    }

    private void showError(String message) {
        CustomAlert.error(
                bookingsTable.getScene() == null
                        ? null : bookingsTable.getScene().getWindow(),
                "Error",
                message == null ? "Something went wrong." : message
        );
    }
}