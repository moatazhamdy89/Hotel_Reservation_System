
package gui.controller.receptionist;

import com.hotel.enums.ReservationStatus;
import com.hotel.manager.DashboardManager;
import com.hotel.manager.ReservationManager;
import com.hotel.manager.InvoiceManager;
import com.hotel.manager.ServiceOrderManager;
import com.hotel.enums.RoomStatus;

import com.hotel.model.Receptionist;
import com.hotel.model.Reservation;
import com.hotel.model.RoomInvoice;
import com.hotel.model.ServiceOrder;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;


import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import gui.util.HotelAlert;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class CheckInOutController {

    private final ReservationManager reservationManager =
            new ReservationManager();

    private final DashboardManager dashboardManager =
            new DashboardManager();

    private final InvoiceManager invoiceManager =
            new InvoiceManager();

    private final ServiceOrderManager serviceOrderManager =
            new ServiceOrderManager();

    private Receptionist currentReceptionist;

    private List<Reservation> allReservations = new ArrayList<>();

    @FXML private Label arrivalsCount;
    @FXML private Label departuresCount;
    @FXML private Label todayDateLabel;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterBox;

    @FXML private TableView<Reservation> reservationsTable;

    @FXML private TableColumn<Reservation, String> idColumn;
    @FXML private TableColumn<Reservation, String> guestColumn;
    @FXML private TableColumn<Reservation, String> roomColumn;
    @FXML private TableColumn<Reservation, String> checkInColumn;
    @FXML private TableColumn<Reservation, String> checkOutColumn;
    @FXML private TableColumn<Reservation, String> statusColumn;

    @FXML private Label guestNameLabel;
    @FXML private Label roomLabel;
    @FXML private Label depositLabel;
    @FXML private Label roomStatusLabel;
    @FXML private Label messageLabel;

    @FXML private Button checkInButton;
    @FXML private Button checkOutButton;

    @FXML
    private void initialize() {

        setupTable();
        setupFilters();

        reservationsTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldValue, newValue) ->
                        showReservationDetails(newValue));

        showReservationDetails(null);

        todayDateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy",
                                Locale.ENGLISH
                        )
                )
        );
    }

    public void setReceptionist(Receptionist receptionist) {

        currentReceptionist = receptionist;

        loadReservations();
    }

    private void setupTable() {

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getReservationId()));

        guestColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getGuestName(data.getValue())));

        roomColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(data.getValue()
                                .getRoom().getRoomNumber())));

        checkInColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCheckInDate().toString()));

        checkOutColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCheckOutDate().toString()));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStatus().name()));
    }

    private void setupFilters() {

        filterBox.getItems().addAll(
                "All Reservations",
                "Today's Arrivals",
                "Today's Departures"
        );

        for (ReservationStatus status : ReservationStatus.values()) {

            filterBox.getItems().add(
                    status.name().replace("_", " "));
        }

        filterBox.setValue("All Reservations");

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        filterBox.valueProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());
    }

    private void applyFilters() {

        String search = searchField.getText().trim().toLowerCase();

        String filter = filterBox.getValue();

        LocalDate today = LocalDate.now();

        List<Reservation> results = new ArrayList<>();

        for (Reservation r : allReservations) {

            String guest = getGuestName(r).toLowerCase();

            String id = "#" + r.getReservationId();

            String room = String.valueOf(
                    r.getRoom().getRoomNumber());

            if (!guest.contains(search)
                    && !id.contains(search)
                    && !room.contains(search)) {

                continue;
            }

            ReservationStatus status = r.getStatus();

            if (filter == null || filter.equals("All Reservations")) {

                results.add(r);

            } else if (filter.equals("Today's Arrivals")) {

                if (today.equals(r.getCheckInDate())
                        && status == ReservationStatus.CONFIRMED) {

                    results.add(r);
                }

            } else if (filter.equals("Today's Departures")) {

                if (today.equals(r.getCheckOutDate())
                        && status == ReservationStatus.CHECKED_IN) {

                    results.add(r);
                }

            } else if (status.name().replace("_", " ").equals(filter)) {

                results.add(r);
            }
        }

        reservationsTable.getSelectionModel().clearSelection();

        reservationsTable.setItems(
                FXCollections.observableArrayList(results));
    }

    private void loadReservations() {

        try {

            allReservations = reservationManager.findAllReservations();

            arrivalsCount.setText(String.valueOf(
                    dashboardManager.calculateTodayArrivalsCount()));

            departuresCount.setText(String.valueOf(
                    dashboardManager.calculateTodayDeparturesCount()));

            applyFilters();

        } catch (Exception e) {

            allReservations = new ArrayList<>();

            reservationsTable.getSelectionModel().clearSelection();

            reservationsTable.getItems().clear();

            arrivalsCount.setText("—");
            departuresCount.setText("—");

            showReservationDetails(null);

            showError(e.getMessage());
        }
    }

    @FXML
    private void refresh() {

        loadReservations();
    }

    private void showReservationDetails(Reservation r) {

        checkInButton.setDisable(true);
        checkOutButton.setDisable(true);

        if (r == null) {

            guestNameLabel.setText("—");
            roomLabel.setText("—");
            depositLabel.setText("—");
            roomStatusLabel.setText("—");

            messageLabel.setText("Select a reservation.");

            return;
        }

        guestNameLabel.setText(getGuestName(r));

        roomLabel.setText(
                String.valueOf(r.getRoom().getRoomNumber()));

        roomStatusLabel.setText(
                r.getRoom().getStatus().name());

        if (r.isDepositPaid()) {

            depositLabel.setText("Paid");

        } else {

            depositLabel.setText("Not Paid");
        }

        if (currentReceptionist == null
                || !currentReceptionist.isLoggedIn()) {

            messageLabel.setText("Please log in.");

            return;
        }

        LocalDate today = LocalDate.now();

        if (r.getStatus() == ReservationStatus.CONFIRMED) {

            if (!today.equals(r.getCheckInDate())) {

                messageLabel.setText(
                        "Check-in is only allowed on "
                                + r.getCheckInDate());

            } else if (!r.isDepositPaid()) {

                messageLabel.setText("Deposit must be paid first.");

            } else if (r.getRoom().getStatus() != RoomStatus.AVAILABLE) {

                messageLabel.setText("Room is not available for check-in.");

            } else {

                checkInButton.setDisable(false);

                messageLabel.setText("Check-in available.");
            }

        } else if (r.getStatus() == ReservationStatus.CHECKED_IN) {

            if (today.isBefore(r.getCheckInDate())
                    || today.isAfter(r.getCheckOutDate())) {

                messageLabel.setText(
                        "Check-out must be within the reservation period.");

            } else if (r.getRoom().getStatus() != RoomStatus.OCCUPIED) {

                messageLabel.setText("Room is not occupied.");

            } else {

                checkOutButton.setDisable(false);

                messageLabel.setText("Check-out available.");
            }

        } else {

            messageLabel.setText("No action available.");
        }
    }

    @FXML
    private void handleCheckIn() {

        Reservation r = reservationsTable
                .getSelectionModel().getSelectedItem();

        if (r == null || currentReceptionist == null) {

            return;
        }

        try {

            currentReceptionist.checkInGuest(r);

            loadReservations();

            messageLabel.setText("Check-in completed successfully.");

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    @FXML
    private void handleCheckOut() {

        Reservation r = reservationsTable
                .getSelectionModel().getSelectedItem();

        if (r == null || currentReceptionist == null) {

            return;
        }

        try {

            currentReceptionist.checkOutGuest(r);

        } catch (Exception e) {

            showError(e.getMessage());

            loadReservations();

            return;
        }

        try {

            int id = r.getReservationId();

            Reservation reservation =
                    reservationManager.findReservationById(id);

            ServiceOrder order =
                    serviceOrderManager.findOrderByReservationId(id);

            RoomInvoice invoice =
                    invoiceManager.createRoomInvoice(reservation, order);

            loadReservations();

            messageLabel.setText(
                    "Check-out completed. Invoice ID: "
                            + invoice.getInvoiceId()
            );

            HotelAlert.success(
                    "Check-out Successful",
                    "Invoice ID: " + invoice.getInvoiceId()
                            + "\nRemaining Amount: "
                            + invoice.getRemainingAmount()
                            + " EGP"
            );

        } catch (Exception e) {

            loadReservations();

            messageLabel.setText(
                    "Check-out completed, but invoice creation failed."
            );

            showError(e.getMessage());
        }
    }

    private String getGuestName(Reservation r) {

        return r.getGuest().getFirstName()
                + " " + r.getGuest().getLastName();
    }

    private void showError(String message) {

        HotelAlert.error("Error", message);
    }
}
