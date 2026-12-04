package gui.controller.shared;

import com.hotel.enums.RoomStatus;
import com.hotel.manager.RoomManager;
import com.hotel.manager.ReservationManager;
import com.hotel.model.*;

import gui.controller.admin.RoomFormController;
import gui.utils.CustomAlert;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

public class RoomsController {

    private final RoomManager roomManager =
            new RoomManager();

    private final ReservationManager reservationManager =
            new ReservationManager();

    private List<Room> allRooms = new ArrayList<>();

    private Admin currentAdmin;

    // ==============================
    // PAGE HEADER
    // ==============================

    @FXML private Label subtitleLabel;

    @FXML private Button addRoomButton;

    // ==============================
    // SEARCH AND FILTERS
    // ==============================

    @FXML private TextField searchField;

    @FXML private ComboBox<String> typeFilter;
    @FXML private ComboBox<String> statusFilter;

    @FXML private Label resultsLabel;

    // ==============================
    // ROOMS TABLE
    // ==============================

    @FXML private TableView<Room> roomsTable;

    @FXML private TableColumn<Room, String> numberColumn;
    @FXML private TableColumn<Room, String> typeColumn;
    @FXML private TableColumn<Room, String> capacityColumn;
    @FXML private TableColumn<Room, String> viewColumn;
    @FXML private TableColumn<Room, String> priceColumn;
    @FXML private TableColumn<Room, String> statusColumn;

    // ==============================
    // ROOM DETAILS
    // ==============================

    @FXML private Label roomNumberLabel;
    @FXML private Label roomTypeLabel;
    @FXML private Label roomStatusLabel;
    @FXML private Label capacityLabel;
    @FXML private Label viewLabel;
    @FXML private Label priceLabel;

    // ==============================
    // SHARED STATUS ACTIONS
    // ==============================

    @FXML private Button markCleanedButton;
    @FXML private Button maintenanceButton;

    // ==============================
    // ADMIN ACTIONS
    // ==============================

    @FXML private HBox adminActions;

    @FXML private Button editRoomButton;
    @FXML private Button deleteRoomButton;

    @FXML private Label messageLabel;

    // ==============================
    // INITIALIZATION
    // ==============================

    @FXML
    private void initialize() {

        setupTable();

        setupFilters();

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters()
        );

        roomsTable.getSelectionModel()
                .selectedItemProperty().addListener(
                        (obs, oldValue, newValue) ->
                                showRoomDetails(newValue)
                );

        addRoomButton.setVisible(false);
        addRoomButton.setManaged(false);

        adminActions.setVisible(false);
        adminActions.setManaged(false);

        showRoomDetails(null);

        loadRooms();
    }

    // ==============================
    // ADMIN PERMISSIONS
    // ==============================

    public void setAdmin(Admin admin) {

        this.currentAdmin = admin;

        boolean allowed = isAdmin();

        addRoomButton.setVisible(allowed);
        addRoomButton.setManaged(allowed);

        adminActions.setVisible(allowed);
        adminActions.setManaged(allowed);

        if (allowed) {

            subtitleLabel.setText(
                    "Manage hotel rooms, prices, features and status."
            );

        } else {

            subtitleLabel.setText(
                    "Monitor hotel rooms and manage their current status."
            );
        }

        showRoomDetails(
                roomsTable.getSelectionModel()
                        .getSelectedItem()
        );
    }

    private boolean isAdmin() {

        return currentAdmin != null
                && currentAdmin.isLoggedIn();
    }

    // ==============================
    // TABLE SETUP
    // ==============================

    private void setupTable() {

        numberColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getRoomNumber()
                        )
                )
        );

        typeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getRoomType(data.getValue())
                )
        );

        capacityColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getMaxGuests()
                        )
                )
        );

        viewColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getViewType()
                        )
                )
        );

        priceColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        String.valueOf(
                                data.getValue().getBasePrice()
                        )
                )
        );

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getStatusName(
                                data.getValue().getStatus()
                        )
                )
        );

        statusColumn.setCellFactory(column ->
                new TableCell<Room, String>() {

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

                            case "Available":

                                setStyle(
                                        "-fx-text-fill: #278050;"
                                                + "-fx-font-weight: bold;"
                                );

                                break;

                            case "Occupied":

                                setStyle(
                                        "-fx-text-fill: #2878B5;"
                                                + "-fx-font-weight: bold;"
                                );

                                break;

                            case "Under Cleaning":

                                setStyle(
                                        "-fx-text-fill: #B68A35;"
                                                + "-fx-font-weight: bold;"
                                );

                                break;

                            case "Maintenance":

                                setStyle(
                                        "-fx-text-fill: #B94A48;"
                                                + "-fx-font-weight: bold;"
                                );

                                break;
                        }
                    }
                }
        );
    }

    // ==============================
    // FILTER SETUP
    // ==============================

    private void setupFilters() {

        typeFilter.getItems().addAll(
                "All Types",
                "Single",
                "Double",
                "Suite",
                "VIP"
        );

        typeFilter.setValue("All Types");

        statusFilter.getItems().addAll(
                "All Statuses",
                "Available",
                "Occupied",
                "Under Cleaning",
                "Maintenance"
        );

        statusFilter.setValue("All Statuses");
    }

    // ==============================
    // LOAD ROOMS
    // ==============================

    private void loadRooms() {

        try {

            allRooms = roomManager.findAllRooms();

            applyFilters();

        } catch (Exception e) {

            allRooms = new ArrayList<>();

            roomsTable.getItems().clear();

            resultsLabel.setText(
                    "Unable to load rooms."
            );

            showRoomDetails(null);

            e.printStackTrace();

            showError("Could not load rooms.");
        }
    }

    // ==============================
    // SEARCH AND FILTERING
    // ==============================

    @FXML
    private void applyFilters() {

        String search = searchField.getText().trim();

        String selectedType = typeFilter.getValue();

        String selectedStatus = statusFilter.getValue();

        List<Room> results = new ArrayList<>();

        for (Room room : allRooms) {

            boolean matchesSearch =
                    String.valueOf(room.getRoomNumber())
                            .contains(search);

            boolean matchesType =
                    selectedType == null
                            || selectedType.equals("All Types")
                            || selectedType.equals(
                            getRoomType(room)
                    );

            boolean matchesStatus =
                    selectedStatus == null
                            || selectedStatus.equals("All Statuses")
                            || selectedStatus.equals(
                            getStatusName(room.getStatus())
                    );

            if (matchesSearch
                    && matchesType
                    && matchesStatus) {

                results.add(room);
            }
        }

        roomsTable.getSelectionModel().clearSelection();

        roomsTable.setItems(
                FXCollections.observableArrayList(results)
        );

        resultsLabel.setText(
                results.size() + " rooms found"
        );

        showRoomDetails(null);
    }

    @FXML
    private void clearFilters() {

        searchField.clear();

        typeFilter.setValue("All Types");

        statusFilter.setValue("All Statuses");

        applyFilters();
    }

    @FXML
    private void refresh() {

        loadRooms();
    }

    // ==============================
    // SELECTED ROOM DETAILS
    // ==============================

    private void showRoomDetails(Room room) {

        markCleanedButton.setDisable(true);

        markCleanedButton.setText(
                "Mark as Cleaned"
        );

        maintenanceButton.setDisable(true);

        editRoomButton.setDisable(true);

        deleteRoomButton.setDisable(true);

        if (room == null) {

            roomNumberLabel.setText("—");
            roomTypeLabel.setText("—");
            roomStatusLabel.setText("—");
            capacityLabel.setText("—");
            viewLabel.setText("—");
            priceLabel.setText("—");

            messageLabel.setText("Select a room.");

            return;
        }

        roomNumberLabel.setText(
                String.valueOf(room.getRoomNumber())
        );

        roomTypeLabel.setText(
                getRoomType(room)
        );

        roomStatusLabel.setText(
                getStatusName(room.getStatus())
        );

        capacityLabel.setText(
                String.valueOf(room.getMaxGuests())
        );

        viewLabel.setText(
                String.valueOf(room.getViewType())
        );

        priceLabel.setText(
                room.getBasePrice() + " EGP / night"
        );

        RoomStatus status = room.getStatus();

        // ADMIN ACTIONS

        if (isAdmin()) {

            editRoomButton.setDisable(false);

            deleteRoomButton.setDisable(
                    status == RoomStatus.OCCUPIED
            );
        }

        // SHARED STATUS ACTIONS

        if (status == RoomStatus.UNDER_CLEANING) {

            markCleanedButton.setDisable(false);

            maintenanceButton.setDisable(false);

            messageLabel.setText(
                    "Cleaning or maintenance required."
            );

        } else if (
                status == RoomStatus.UNDER_MAINTAINANCE
        ) {

            markCleanedButton.setText(
                    "Finish Maintenance"
            );

            markCleanedButton.setDisable(false);

            messageLabel.setText(
                    "Finish maintenance when the room is ready."
            );

        } else if (status == RoomStatus.AVAILABLE) {

            maintenanceButton.setDisable(false);

            messageLabel.setText(
                    "Room is available."
            );

        } else {

            messageLabel.setText(
                    "No manual status change allowed."
            );
        }
    }

    // ==============================
    // ROOM STATUS ACTIONS
    // ==============================

    @FXML
    private void handleMarkCleaned() {

        changeRoomStatus(
                RoomStatus.AVAILABLE
        );
    }

    @FXML
    private void handleMaintenance() {

        changeRoomStatus(
                RoomStatus.UNDER_MAINTAINANCE
        );
    }

    private void changeRoomStatus(
            RoomStatus newStatus) {

        Room selected = roomsTable.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            return;
        }

        try {

            Room room = roomManager.findRoomById(
                    selected.getRoomId()
            );

            if (room == null) {

                showError("Room not found.");

                loadRooms();

                return;
            }

            if (room.getStatus()
                    != selected.getStatus()) {

                showError(
                        "Room status has changed. "
                                + "Please select it again."
                );

                loadRooms();

                return;
            }

            RoomStatus status = room.getStatus();

            if (newStatus == RoomStatus.AVAILABLE) {

                if (status != RoomStatus.UNDER_CLEANING
                        && status != RoomStatus.UNDER_MAINTAINANCE) {

                    return;
                }

            } else if (
                    newStatus == RoomStatus.UNDER_MAINTAINANCE
            ) {

                if (status != RoomStatus.AVAILABLE
                        && status != RoomStatus.UNDER_CLEANING) {

                    return;
                }

            } else {

                return;
            }

            roomManager.updateRoomStatus(
                    room.getRoomId(),
                    newStatus
            );

            loadRooms();

            CustomAlert.success(
                    roomsTable.getScene().getWindow(),
                    "Room Updated",
                    "Room " + room.getRoomNumber()
                            + " status: "
                            + getStatusName(newStatus),
                    "OK"
            );

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }

    // ==============================
    // ADD ROOM - ADMIN ONLY
    // ==============================

    @FXML
    private void handleAddRoom() {

        if (!isAdmin()) {
            return;
        }

        openRoomForm(null);
    }

    // ==============================
    // EDIT ROOM - ADMIN ONLY
    // ==============================

    @FXML
    private void handleEditRoom() {

        if (!isAdmin()) {
            return;
        }

        Room selected = roomsTable.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            return;
        }

        openRoomForm(selected);
    }

    // ==============================
    // OPEN ADD / EDIT ROOM FORM
    // ==============================

    private void openRoomForm(Room selectedRoom) {

        if (!isAdmin()) {
            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/admin/room-form.fxml"
                    )
            );

            Parent root = loader.load();

            RoomFormController controller =
                    loader.getController();

            controller.setAdmin(currentAdmin);

            if (selectedRoom == null) {

                controller.setupAddMode();

            } else {

                Room room = roomManager.findRoomById(
                        selectedRoom.getRoomId()
                );

                if (room == null) {

                    showError("Room not found.");

                    loadRooms();

                    return;
                }

                controller.setupEditMode(room);
            }

            Stage stage = new Stage();

            stage.initOwner(
                    roomsTable.getScene().getWindow()
            );

            stage.initModality(
                    Modality.WINDOW_MODAL
            );

            stage.setTitle(
                    selectedRoom == null
                            ? "Add New Room"
                            : "Edit Room"
            );

            Scene scene = new Scene(
                    root, 570, 650
            );

            stage.setScene(scene);

            stage.setResizable(false);

            stage.centerOnScreen();

            stage.showAndWait();

            if (controller.isSaved()) {

                loadRooms();
            }

        } catch (Exception e) {

            e.printStackTrace();

            showError(
                    "Could not open the room form."
            );
        }
    }

    // ==============================
    // DELETE ROOM - ADMIN ONLY
    // ==============================

    @FXML
    private void handleDeleteRoom() {

        if (!isAdmin()) {
            return;
        }

        Room selected = roomsTable.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            return;
        }

        try {

            Room room = roomManager.findRoomById(
                    selected.getRoomId()
            );

            if (room == null) {

                showError("Room not found.");

                loadRooms();

                return;
            }

            if (room.getStatus()
                    == RoomStatus.OCCUPIED) {

                showError(
                        "Occupied rooms cannot be deleted."
                );

                loadRooms();

                return;
            }

            if (hasReservations(room)) {

                showError(
                        "This room cannot be deleted because "
                                + "it is linked to existing reservations."
                );

                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    roomsTable.getScene().getWindow(),
                    "Confirm Room Deletion",
                    "Are you sure you want to delete Room "
                            + room.getRoomNumber() + "?",
                    "Delete"
            );

            if (!confirmed || !isAdmin()) {
                return;
            }

            // Recheck the room after confirmation.

            room = roomManager.findRoomById(
                    selected.getRoomId()
            );

            if (room == null) {

                showError("Room not found.");

                loadRooms();

                return;
            }

            if (room.getStatus() == RoomStatus.OCCUPIED
                    || hasReservations(room)) {

                showError(
                        "The room can no longer be deleted."
                );

                loadRooms();

                return;
            }

            boolean deleted = roomManager.deleteRoom(
                    room.getRoomId()
            );

            if (!deleted) {

                showError(
                        "Could not delete the room."
                );

                return;
            }

            loadRooms();

            CustomAlert.success(
                    roomsTable.getScene().getWindow(),
                    "Room Deleted",
                    "Room " + room.getRoomNumber()
                            + " was deleted successfully.",
                    "OK"
            );

        } catch (Exception e) {

            e.printStackTrace();

            showError(e.getMessage());
        }
    }

    // ==============================
    // CHECK ROOM RESERVATIONS
    // ==============================

    private boolean hasReservations(Room room) {

        List<Reservation> reservations =
                reservationManager.findAllReservations();

        for (Reservation reservation : reservations) {

            if (reservation.getRoom() != null
                    && reservation.getRoom().getRoomId()
                    == room.getRoomId()) {

                return true;
            }
        }

        return false;
    }

    // ==============================
    // ROOM TYPE
    // ==============================

    private String getRoomType(Room room) {

        if (room instanceof SingleRoom) {
            return "Single";
        }

        if (room instanceof DoubleRoom) {
            return "Double";
        }

        if (room instanceof SuiteRoom) {
            return "Suite";
        }

        if (room instanceof VIPRoom) {
            return "VIP";
        }

        return "Unknown";
    }

    // ==============================
    // ROOM STATUS NAME
    // ==============================

    private String getStatusName(RoomStatus status) {

        if (status == RoomStatus.AVAILABLE) {
            return "Available";
        }

        if (status == RoomStatus.OCCUPIED) {
            return "Occupied";
        }

        if (status == RoomStatus.UNDER_CLEANING) {
            return "Under Cleaning";
        }

        if (status == RoomStatus.UNDER_MAINTAINANCE) {
            return "Maintenance";
        }

        return "Unknown";
    }

    // ==============================
    // ERROR ALERT
    // ==============================

    private void showError(String message) {

        CustomAlert.error(
                roomsTable.getScene() == null
                        ? null
                        : roomsTable.getScene().getWindow(),
                "Error",
                message == null
                        ? "An error occurred."
                        : message
        );
    }
}