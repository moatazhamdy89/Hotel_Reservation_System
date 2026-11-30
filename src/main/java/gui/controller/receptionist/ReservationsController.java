
package gui.controller.receptionist;

import com.hotel.enums.ReservationStatus;
import com.hotel.manager.DashboardManager;
import com.hotel.model.Reservation;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import gui.util.HotelAlert;

public class ReservationsController {

    private final DashboardManager dashboardManager =
            new DashboardManager();

    private List<Reservation> allReservations =
            new ArrayList<>();

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy", Locale.ENGLISH
            );


    // ==================== SUMMARY CARDS ====================

    @FXML private Label totalCount;
    @FXML private Label confirmedCount;
    @FXML private Label pendingCount;
    @FXML private Label checkedInCount;


    // ==================== SEARCH AND FILTERS ====================

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker dateFilter;
    @FXML private Button refreshButton;
    @FXML private Label resultsLabel;


    // ==================== TABLE ====================

    @FXML private TableView<Reservation> reservationsTable;

    @FXML private TableColumn<Reservation, String> idColumn;
    @FXML private TableColumn<Reservation, String> guestColumn;
    @FXML private TableColumn<Reservation, String> roomColumn;
    @FXML private TableColumn<Reservation, String> checkInColumn;
    @FXML private TableColumn<Reservation, String> checkOutColumn;
    @FXML private TableColumn<Reservation, String> statusColumn;


    // ==================== DETAILS ====================

    @FXML private Label guestNameLabel;
    @FXML private Label roomLabel;
    @FXML private Label bookingDateLabel;
    @FXML private Label nightsLabel;
    @FXML private Label depositAmountLabel;
    @FXML private Label depositStatusLabel;


    // ==================== INITIALIZE ====================

    @FXML
    private void initialize() {

        setupTable();

        setupFilters();

        reservationsTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) ->
                        showReservationDetails(newValue)
                );

        showReservationDetails(null);

        loadReservations();
    }


    // ==================== TABLE SETUP ====================

    private void setupTable() {

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getReservationId()
                )
        );

        guestColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getGuestName(data.getValue())
                )
        );

        roomColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue()
                                        .getRoom().getRoomNumber()
                        )
                )
        );

        checkInColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatDate(
                                data.getValue().getCheckInDate()
                        )
                )
        );

        checkOutColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        formatDate(
                                data.getValue().getCheckOutDate()
                        )
                )
        );

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStatus().name()
                )
        );


        // Numeric sorting for reservation IDs

        idColumn.setComparator((first, second) -> {

            int firstId =
                    Integer.parseInt(first.replace("#", ""));

            int secondId =
                    Integer.parseInt(second.replace("#", ""));

            return Integer.compare(firstId, secondId);
        });


        // Chronological sorting for dates

        checkInColumn.setComparator(
                (first, second) -> compareDates(first, second)
        );

        checkOutColumn.setComparator(
                (first, second) -> compareDates(first, second)
        );


        // Reservation status colors

        statusColumn.setCellFactory(column ->
                new TableCell<Reservation, String>() {

                    @Override
                    protected void updateItem(
                            String status, boolean empty) {

                        super.updateItem(status, empty);

                        setText(null);
                        setStyle("");

                        if (empty || status == null) {
                            return;
                        }

                        setText(status.replace("_", " "));

                        String color;

                        switch (status) {

                            case "CONFIRMED":
                                color = "#278050";
                                break;

                            case "PENDING":
                                color = "#B68A35";
                                break;

                            case "CHECKED_IN":
                                color = "#2878B5";
                                break;

                            case "CHECKED_OUT":
                                color = "#687180";
                                break;

                            case "CANCELLED":
                                color = "#B94A48";
                                break;

                            default:
                                color = "#102344";
                        }

                        setStyle(
                                "-fx-text-fill:" + color + ";" +
                                        "-fx-font-weight:bold;"
                        );
                    }
                }
        );
    }


    // ==================== FILTERS ====================

    private void setupFilters() {

        statusFilter.getItems().add("All Statuses");

        for (ReservationStatus status :
                ReservationStatus.values()) {

            statusFilter.getItems().add(
                    status.name().replace("_", " ")
            );
        }

        statusFilter.setValue("All Statuses");

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyFilters()
        );

        statusFilter.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyFilters()
        );

        dateFilter.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        applyFilters()
        );
    }


    private void applyFilters() {

        String search = searchField.getText();

        if (search == null) {
            search = "";
        }

        search = search.trim().toLowerCase(Locale.ROOT);

        String selectedStatus = statusFilter.getValue();

        LocalDate selectedDate = dateFilter.getValue();

        List<Reservation> filteredReservations =
                new ArrayList<>();


        for (Reservation reservation : allReservations) {

            String id =
                    "#" + reservation.getReservationId();

            String guest =
                    getGuestName(reservation)
                            .toLowerCase(Locale.ROOT);

            String room =
                    String.valueOf(
                            reservation.getRoom().getRoomNumber()
                    );

            String status =
                    reservation.getStatus()
                            .name().replace("_", " ");


            // Search by reservation ID, guest or room

            boolean matchesSearch =
                    search.isEmpty()
                            || id.contains(search)
                            || guest.contains(search)
                            || room.contains(search);


            // Filter by reservation status

            boolean matchesStatus =
                    selectedStatus == null
                            || selectedStatus.equals("All Statuses")
                            || status.equals(selectedStatus);


            // Filter by check-in date

            boolean matchesDate =
                    selectedDate == null
                            || selectedDate.equals(
                            reservation.getCheckInDate()
                    );


            if (matchesSearch && matchesStatus && matchesDate) {

                filteredReservations.add(reservation);
            }
        }


        reservationsTable.getSelectionModel().clearSelection();

        reservationsTable.setItems(
                FXCollections.observableArrayList(
                        filteredReservations
                )
        );

        reservationsTable.sort();

        resultsLabel.setText(
                filteredReservations.size() + " reservations"
        );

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

            allReservations =
                    dashboardManager.getSortedReservations();

            updateSummary();

            applyFilters();

            reservationsTable.setPlaceholder(
                    new Label("No matching reservations.")
            );

        } catch (Exception e) {

            allReservations.clear();

            reservationsTable.getSelectionModel()
                    .clearSelection();

            reservationsTable.getItems().clear();

            totalCount.setText("—");
            confirmedCount.setText("—");
            pendingCount.setText("—");
            checkedInCount.setText("—");

            resultsLabel.setText("Unable to load data");

            showReservationDetails(null);

            reservationsTable.setPlaceholder(
                    new Label("Could not load reservations.")
            );

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);

            alert.setTitle("Database Error");

            alert.setHeaderText(
                    "Could not load reservations."
            );

            alert.setContentText(
                    "Please check your database connection."
            );

            alert.showAndWait();
        }
    }


    @FXML
    private void refresh() {

        loadReservations();
    }


    // ==================== SUMMARY CARDS ====================

    private void updateSummary() {

        long total =
                dashboardManager.getTotalReservations();

        long confirmed =
                dashboardManager.calculateReservationsCountByStatus(
                        ReservationStatus.CONFIRMED
                );

        long pending =
                dashboardManager.calculateReservationsCountByStatus(
                        ReservationStatus.PENDING
                );

        long checkedIn =
                dashboardManager.calculateReservationsCountByStatus(
                        ReservationStatus.CHECKED_IN
                );

        totalCount.setText(String.valueOf(total));

        confirmedCount.setText(String.valueOf(confirmed));

        pendingCount.setText(String.valueOf(pending));

        checkedInCount.setText(String.valueOf(checkedIn));
    }


    // ==================== RESERVATION DETAILS ====================

    private void showReservationDetails(
            Reservation reservation) {

        if (reservation == null) {

            guestNameLabel.setText("—");
            roomLabel.setText("—");
            bookingDateLabel.setText("—");
            nightsLabel.setText("—");
            depositAmountLabel.setText("—");
            depositStatusLabel.setText("—");
            depositStatusLabel.setStyle("");

            return;
        }

        guestNameLabel.setText(
                getGuestName(reservation)
        );

        roomLabel.setText(
                String.valueOf(
                        reservation.getRoom().getRoomNumber()
                )
        );

        bookingDateLabel.setText(
                formatDate(reservation.getBookingDate())
        );

        nightsLabel.setText(
                reservation.calculateNights() + " Nights"
        );


        // Display deposit amount

        if (reservation.getDepositAmount() == null) {

            depositAmountLabel.setText("—");

        } else {

            depositAmountLabel.setText(
                    String.format(
                            Locale.ENGLISH,
                            "EGP %,.2f",
                            reservation.getDepositAmount()
                    )
            );
        }


        // Display deposit status

        if (reservation.isDepositPaid()) {

            depositStatusLabel.setText("Paid");

            depositStatusLabel.setStyle(
                    "-fx-text-fill:#278050;"
            );

        } else {

            depositStatusLabel.setText("Not Paid");

            depositStatusLabel.setStyle(
                    "-fx-text-fill:#B94A48;"
            );
        }
    }


    // ==================== HELPERS ====================

    private String getGuestName(Reservation reservation) {

        return reservation.getGuest().getFirstName()
                + " "
                + reservation.getGuest().getLastName();
    }


    private String formatDate(LocalDate date) {

        if (date == null) {
            return "—";
        }

        return date.format(dateFormatter);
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

        LocalDate firstDate =
                LocalDate.parse(first, dateFormatter);

        LocalDate secondDate =
                LocalDate.parse(second, dateFormatter);

        return firstDate.compareTo(secondDate);
    }
}
