
package gui.controller.receptionist;

import com.hotel.manager.UserManager;
import com.hotel.manager.ReservationManager;
import com.hotel.model.Guest;
import com.hotel.model.Reservation;
import gui.utils.CustomAlert;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.ArrayList;
import java.util.List;

public class GuestsController {

    private final UserManager userManager = new UserManager();
    private final ReservationManager reservationManager = new ReservationManager();

    private List<Guest> allGuests = new ArrayList<>();
    private List<Reservation> guestReservations = new ArrayList<>();

    @FXML private TextField searchField;
    @FXML private Label resultsLabel;
    @FXML private TableView<Guest> guestsTable;

    @FXML private TableColumn<Guest, String> idColumn, nameColumn;
    @FXML private TableColumn<Guest, String> phoneColumn, emailColumn;
    @FXML private TableColumn<Guest, String> nationalityColumn;

    @FXML private Label guestNameLabel, nationalIdLabel, emailLabel;
    @FXML private Label phoneLabel, nationalityLabel, genderLabel;
    @FXML private Label ageLabel, reservationsCountLabel, guestIdLabel;

    @FXML private Button historyButton;

    @FXML
    private void initialize() {
        setupTable();

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applySearch());

        guestsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) ->
                        showGuestDetails(newValue));

        showGuestDetails(null);
        loadGuests();
    }

    private void setupTable() {
        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty("#" + data.getValue().getUserID()));

        nameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(getFullName(data.getValue())));

        phoneColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getPhone()));

        emailColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getEmail()));

        nationalityColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getNationality()));
    }

    private void loadGuests() {
        try {
            allGuests = userManager.findAllGuests();
            applySearch();

        } catch (Exception e) {
            allGuests = new ArrayList<>();
            guestsTable.getSelectionModel().clearSelection();
            guestsTable.getItems().clear();

            resultsLabel.setText("Unable to load guests.");
            showGuestDetails(null);
            showError(e.getMessage());
        }
    }

    @FXML
    private void refresh() {
        loadGuests();
    }

    private void applySearch() {
        String search = searchField.getText().trim().toLowerCase();
        List<Guest> results = new ArrayList<>();

        for (Guest guest : allGuests) {
            if (matches(getFullName(guest), search)
                    || matches("#" + guest.getUserID(), search)
                    || matches(guest.getNationalID(), search)
                    || matches(guest.getPhone(), search)
                    || matches(guest.getEmail(), search)
                    || matches(guest.getNationality(), search)) {

                results.add(guest);
            }
        }

        guestsTable.getSelectionModel().clearSelection();
        guestsTable.setItems(FXCollections.observableArrayList(results));
        resultsLabel.setText(results.size() + " guests found");
    }

    private boolean matches(String value, String search) {
        return value != null && value.toLowerCase().contains(search);
    }

    private void showGuestDetails(Guest guest) {
        historyButton.setDisable(true);
        guestReservations = new ArrayList<>();

        if (guest == null) {
            Label[] labels = {
                    guestNameLabel, nationalIdLabel, emailLabel,
                    phoneLabel, nationalityLabel, genderLabel,
                    ageLabel, reservationsCountLabel, guestIdLabel
            };

            for (Label label : labels) {
                label.setText("—");
            }

            return;
        }

        guestNameLabel.setText(getFullName(guest));
        nationalIdLabel.setText(guest.getNationalID());
        emailLabel.setText(guest.getEmail());
        phoneLabel.setText(guest.getPhone());
        nationalityLabel.setText(guest.getNationality());
        genderLabel.setText(guest.getGender());
        ageLabel.setText(String.valueOf(guest.getAge()));
        guestIdLabel.setText("#" + guest.getUserID());

        try {
            guestReservations = reservationManager.findReservationsByGuest(
                    guest.getUserID());

            reservationsCountLabel.setText(
                    String.valueOf(guestReservations.size()));

            historyButton.setDisable(guestReservations.isEmpty());

        } catch (Exception e) {
            reservationsCountLabel.setText("—");
            showError(e.getMessage());
        }
    }

    @FXML
    private void viewReservationHistory() {
        Guest guest = guestsTable.getSelectionModel().getSelectedItem();

        if (guest == null)
            return;

        TableView<Reservation> historyTable = new TableView<>();

        TableColumn<Reservation, String> reservationId =
                new TableColumn<>("Reservation ID");

        reservationId.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getReservationId()));

        TableColumn<Reservation, String> room = new TableColumn<>("Room");

        room.setCellValueFactory(data ->
                new SimpleStringProperty(String.valueOf(
                        data.getValue().getRoom().getRoomNumber())));

        TableColumn<Reservation, String> checkIn = new TableColumn<>("Check-in");

        checkIn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCheckInDate().toString()));

        TableColumn<Reservation, String> checkOut = new TableColumn<>("Check-out");

        checkOut.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCheckOutDate().toString()));

        TableColumn<Reservation, String> status = new TableColumn<>("Status");

        status.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getStatus().name()));

        historyTable.getColumns().addAll(
                reservationId, room, checkIn, checkOut, status);

        historyTable.setItems(FXCollections.observableArrayList(guestReservations));
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        historyTable.setPrefHeight(350);

        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle("Reservation History");
        dialog.setHeaderText(getFullName(guest)
                + " - " + guestReservations.size() + " reservations");

        dialog.initOwner(guestsTable.getScene().getWindow());
        dialog.getDialogPane().setContent(historyTable);
        dialog.getDialogPane().setPrefWidth(750);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        dialog.showAndWait();
    }

    private String getFullName(Guest guest) {
        return guest.getFirstName() + " " + guest.getLastName();
    }

    private void showError(String message) {
        CustomAlert.error(
                guestsTable.getScene().getWindow(),
                "Error",
                message
        );
    }
}
