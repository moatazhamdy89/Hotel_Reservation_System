
package gui.controller.receptionist;

import com.hotel.manager.DashboardManager;
import com.hotel.model.Reservation;
import com.hotel.model.Receptionist;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import java.util.List;

public class ReceptionistDashboardController {

    private final DashboardManager dashboardManager =
            new DashboardManager();

    @FXML private Label welcomeLabel;
    @FXML private Label todayDateLabel;

    @FXML private Label reservationsCount;
    @FXML private Label checkInsCount;
    @FXML private Label checkOutsCount;
    @FXML private Label pendingInvoicesCount;

    @FXML private TableView<Reservation> reservationsTable;

    @FXML private TableColumn<Reservation, String> idColumn;
    @FXML private TableColumn<Reservation, String> guestColumn;
    @FXML private TableColumn<Reservation, String> roomColumn;
    @FXML private TableColumn<Reservation, String> checkInColumn;
    @FXML private TableColumn<Reservation, String> statusColumn;


    @FXML
    private void initialize() {

        welcomeLabel.setText("Welcome!");

        todayDateLabel.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern(
                                "EEEE, dd MMMM yyyy",
                                Locale.ENGLISH
                        )
                )
        );

        setupTable();

        loadDashboard();
    }


    // Display receptionist name

    public void setReceptionist(Receptionist receptionist) {

        if (receptionist != null) {

            welcomeLabel.setText(
                    "Welcome, "
                            + receptionist.getFirstName()
                            + " "
                            + receptionist.getLastName()
                            + "!"
            );

        } else {

            welcomeLabel.setText("Welcome!");
        }
    }


    // Configure table columns

    private void setupTable() {

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getReservationId()
                )
        );

        guestColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getGuest().getFirstName()
                                + " "
                                + data.getValue().getGuest().getLastName()
                )
        );

        roomColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "Room " + data.getValue()
                                .getRoom().getRoomNumber()
                )
        );

        checkInColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getCheckInDate().toString()
                )
        );

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getStatus().toString()
                )
        );


        // Status colors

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

                        setText(status);

                        switch (status) {

                            case "CONFIRMED":

                                setStyle(
                                        "-fx-text-fill:#278050;" +
                                                "-fx-font-weight:bold;"
                                );

                                break;

                            case "PENDING":

                                setStyle(
                                        "-fx-text-fill:#B68A35;" +
                                                "-fx-font-weight:bold;"
                                );

                                break;

                            case "CANCELLED":

                                setStyle(
                                        "-fx-text-fill:#B94A48;" +
                                                "-fx-font-weight:bold;"
                                );

                                break;

                            case "CHECKED_IN":

                                setStyle(
                                        "-fx-text-fill:#2878B5;" +
                                                "-fx-font-weight:bold;"
                                );

                                break;

                            default:

                                setStyle(
                                        "-fx-text-fill:#687180;" +
                                                "-fx-font-weight:bold;"
                                );
                        }
                    }
                }
        );
    }


    // Load dashboard data from DashboardManager

    private void loadDashboard() {

        try {

            long reservations =
                    dashboardManager.calculateNewBookingsCount();

            long checkIns =
                    dashboardManager.calculateCheckInsCount();

            long checkOuts =
                    dashboardManager.calculateCheckOutsCount();

            long pendingInvoices =
                    dashboardManager.calculatePendingInvoicesCount();

            List<Reservation> recentReservations =
                    dashboardManager.getRecentReservations(10);


            // Display dashboard statistics

            reservationsCount.setText(
                    String.valueOf(reservations)
            );

            checkInsCount.setText(
                    String.valueOf(checkIns)
            );

            checkOutsCount.setText(
                    String.valueOf(checkOuts)
            );

            pendingInvoicesCount.setText(
                    String.valueOf(pendingInvoices)
            );


            // Display recent reservations

            reservationsTable.setItems(
                    FXCollections.observableArrayList(
                            recentReservations
                    )
            );

            reservationsTable.setPlaceholder(
                    new Label("No reservations found.")
            );

        } catch (Exception e) {

            reservationsCount.setText("—");
            checkInsCount.setText("—");
            checkOutsCount.setText("—");
            pendingInvoicesCount.setText("—");

            reservationsTable.getItems().clear();

            reservationsTable.setPlaceholder(
                    new Label("Could not load reservations.")
            );

            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);

            alert.setTitle("Database Error");

            alert.setHeaderText("Could not load dashboard");

            alert.setContentText(
                    "Please check your database connection."
            );

            alert.showAndWait();
        }
    }
}
