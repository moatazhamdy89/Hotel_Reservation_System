package gui.controller.shared;

import com.hotel.enums.ReservationStatus;
import com.hotel.manager.ReservationManager;
import com.hotel.model.Reservation;
import com.hotel.model.User;
import gui.utils.CustomAlert;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReservationsController {

    private final ReservationManager reservationManager = new ReservationManager();
    private List<Reservation> allReservations = new ArrayList<>();

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    @FXML private Label welcomeLabel, resultsLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker dateFilter;
    @FXML private Button refreshButton;

    @FXML private TableView<Reservation> reservationsTable;
    @FXML private TableColumn<Reservation, String> idColumn, guestColumn,
            roomColumn, checkInColumn, checkOutColumn, statusColumn;

    @FXML private Label guestNameLabel, roomLabel, bookingDateLabel,
            nightsLabel, depositAmountLabel, depositStatusLabel;

    public void setUser(User user) {
        if (user != null) {
            welcomeLabel.setText("Welcome, " + user.getFirstName() + " " + user.getLastName());
        }
    }

    // ==================== INITIALIZATION ====================

    @FXML
    private void initialize() {
        setupTable();
        setupFilters();

        reservationsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> showReservationDetails(newValue));

        showReservationDetails(null);
        loadReservations();
    }

    private void setupTable() {
        idColumn.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().getReservationId()));
        guestColumn.setCellValueFactory(d -> new SimpleStringProperty(getGuestName(d.getValue())));
        roomColumn.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getRoom().getRoomNumber())));
        checkInColumn.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getCheckInDate())));
        checkOutColumn.setCellValueFactory(d -> new SimpleStringProperty(formatDate(d.getValue().getCheckOutDate())));
        statusColumn.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().name()));

        idColumn.setComparator((first, second) ->
                Integer.compare(Integer.parseInt(first.replace("#", "")),
                        Integer.parseInt(second.replace("#", ""))));

        checkInColumn.setComparator(this::compareDates);
        checkOutColumn.setComparator(this::compareDates);

        statusColumn.setCellFactory(column -> new TableCell<Reservation, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                setText(null);
                setStyle("");

                if (empty || status == null) {
                    return;
                }

                setText(status.replace("_", " "));
                String color;

                switch (status) {
                    case "CONFIRMED": color = "#278050"; break;
                    case "PENDING": color = "#B68A35"; break;
                    case "CHECKED_IN": color = "#2878B5"; break;
                    case "CHECKED_OUT": color = "#687180"; break;
                    case "CANCELLED": color = "#B94A48"; break;
                    default: color = "#102344";
                }

                setStyle("-fx-text-fill:" + color + ";-fx-font-weight:bold;");
            }
        });
    }

    // ==================== FILTERS ====================

    private void setupFilters() {
        statusFilter.getItems().add("All Statuses");

        for (ReservationStatus status : ReservationStatus.values()) {
            statusFilter.getItems().add(status.name().replace("_", " "));
        }

        statusFilter.setValue("All Statuses");

        searchField.textProperty().addListener((obs, oldValue, newValue) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilters());
        dateFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilters());
    }

    private void applyFilters() {
        String search = searchField.getText();
        search = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        String selectedStatus = statusFilter.getValue();
        LocalDate selectedDate = dateFilter.getValue();
        List<Reservation> results = new ArrayList<>();

        for (Reservation r : allReservations) {
            String id = "#" + r.getReservationId();
            String guest = getGuestName(r).toLowerCase(Locale.ROOT);
            String room = String.valueOf(r.getRoom().getRoomNumber());
            String status = r.getStatus().name().replace("_", " ");

            boolean matchesSearch = id.contains(search)
                    || guest.contains(search) || room.contains(search);

            boolean matchesStatus = selectedStatus == null
                    || selectedStatus.equals("All Statuses")
                    || status.equals(selectedStatus);

            boolean matchesDate = selectedDate == null
                    || selectedDate.equals(r.getCheckInDate());

            if (matchesSearch && matchesStatus && matchesDate) {
                results.add(r);
            }
        }

        reservationsTable.getSelectionModel().clearSelection();
        reservationsTable.setItems(FXCollections.observableArrayList(results));
        reservationsTable.sort();
        resultsLabel.setText(results.size() + " reservations");
        showReservationDetails(null);
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        statusFilter.setValue("All Statuses");
        dateFilter.setValue(null);
        applyFilters();
    }

    // ==================== LOAD RESERVATIONS ====================

    private void loadReservations() {
        try {
            allReservations = reservationManager.findAllReservations();
            applyFilters();
            reservationsTable.setPlaceholder(new Label("No matching reservations."));
        } catch (Exception e) {
            allReservations.clear();
            reservationsTable.getSelectionModel().clearSelection();
            reservationsTable.getItems().clear();

            resultsLabel.setText("Unable to load data");
            showReservationDetails(null);
            reservationsTable.setPlaceholder(new Label("Could not load reservations."));

            e.printStackTrace();

            CustomAlert.error(
                    reservationsTable.getScene() == null
                            ? null : reservationsTable.getScene().getWindow(),
                    "Database Error",
                    "Could not load reservations. Please check your database connection."
            );
        }
    }

    @FXML
    private void refresh() {
        loadReservations();
    }

    // ==================== RESERVATION DETAILS ====================

    private void showReservationDetails(Reservation r) {
        if (r == null) {
            Label[] labels = {
                    guestNameLabel, roomLabel, bookingDateLabel,
                    nightsLabel, depositAmountLabel, depositStatusLabel
            };

            for (Label label : labels) {
                label.setText("—");
            }

            depositStatusLabel.setStyle("");
            return;
        }

        guestNameLabel.setText(getGuestName(r));
        roomLabel.setText(String.valueOf(r.getRoom().getRoomNumber()));
        bookingDateLabel.setText(formatDate(r.getBookingDate()));
        nightsLabel.setText(r.calculateNights() + " Nights");

        depositAmountLabel.setText(r.getDepositAmount() == null
                ? "—"
                : String.format(Locale.ENGLISH, "EGP %,.2f", r.getDepositAmount()));

        boolean paid = r.isDepositPaid();

        depositStatusLabel.setText(paid ? "Paid" : "Not Paid");
        depositStatusLabel.setStyle(paid
                ? "-fx-text-fill:#278050;"
                : "-fx-text-fill:#B94A48;");
    }

    // ==================== UTILITIES ====================

    private String getGuestName(Reservation r) {
        return r.getGuest().getFirstName() + " " + r.getGuest().getLastName();
    }

    private String formatDate(LocalDate date) {
        return date == null ? "—" : date.format(dateFormatter);
    }

    private int compareDates(String first, String second) {
        if (first.equals(second)) {
            return 0;
        }

        if (first.equals("—")) {
            return 1;
        }

        if (second.equals("—")) {
            return -1;
        }

        return LocalDate.parse(first, dateFormatter)
                .compareTo(LocalDate.parse(second, dateFormatter));
    }
}