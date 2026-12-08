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

    private final RoomManager roomManager = new RoomManager();
    private final ReservationManager reservationManager = new ReservationManager();

    private List<Room> allRooms = new ArrayList<>();
    private Admin currentAdmin;

    @FXML private Label subtitleLabel, resultsLabel, messageLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter, statusFilter;

    @FXML private TableView<Room> roomsTable;
    @FXML private TableColumn<Room, String> numberColumn, typeColumn,
            capacityColumn, viewColumn, priceColumn, statusColumn;

    @FXML private Label roomNumberLabel, roomTypeLabel, roomStatusLabel,
            capacityLabel, viewLabel, priceLabel;

    @FXML private Button markCleanedButton, maintenanceButton;
    @FXML private Button addRoomButton, editRoomButton, deleteRoomButton;
    @FXML private HBox adminActions;

    // ==================== INITIALIZATION ====================

    @FXML
    private void initialize() {
        setupTable();
        setupFilters();

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        roomsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> showRoomDetails(newValue));

        addRoomButton.setVisible(false);
        addRoomButton.setManaged(false);
        adminActions.setVisible(false);
        adminActions.setManaged(false);

        showRoomDetails(null);
        loadRooms();
    }

    // ==================== ADMIN PERMISSIONS ====================

    public void setAdmin(Admin admin) {
        currentAdmin = admin;
        boolean allowed = isAdmin();

        addRoomButton.setVisible(allowed);
        addRoomButton.setManaged(allowed);
        adminActions.setVisible(allowed);
        adminActions.setManaged(allowed);

        subtitleLabel.setText(allowed
                ? "Manage hotel rooms, prices, features and status."
                : "Monitor hotel rooms and manage their current status.");

        showRoomDetails(roomsTable.getSelectionModel().getSelectedItem());
    }

    private boolean isAdmin() {
        return currentAdmin != null && currentAdmin.isLoggedIn();
    }

    // ==================== TABLE ====================

    private void setupTable() {
        numberColumn.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getRoomNumber())));
        typeColumn.setCellValueFactory(d -> new SimpleStringProperty(getRoomType(d.getValue())));
        capacityColumn.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getMaxGuests())));
        viewColumn.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getViewType())));
        priceColumn.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getBasePrice())));
        statusColumn.setCellValueFactory(d -> new SimpleStringProperty(getStatusName(d.getValue().getStatus())));

        statusColumn.setCellFactory(column -> new TableCell<Room, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                setText(null);
                setStyle("");

                if (empty || status == null) {
                    return;
                }

                setText(status);
                String color;

                switch (status) {
                    case "Available": color = "#278050"; break;
                    case "Occupied": color = "#2878B5"; break;
                    case "Under Cleaning": color = "#B68A35"; break;
                    case "Maintenance": color = "#B94A48"; break;
                    default: return;
                }

                setStyle("-fx-text-fill: " + color + ";-fx-font-weight: bold;");
            }
        });
    }

    // ==================== FILTERS ====================

    private void setupFilters() {
        typeFilter.getItems().addAll("All Types", "Single", "Double", "Suite", "VIP");
        typeFilter.setValue("All Types");

        statusFilter.getItems().addAll("All Statuses", "Available",
                "Occupied", "Under Cleaning", "Maintenance");

        statusFilter.setValue("All Statuses");
    }

    @FXML
    private void applyFilters() {
        String search = searchField.getText().trim();
        String type = typeFilter.getValue();
        String status = statusFilter.getValue();

        List<Room> results = new ArrayList<>();

        for (Room room : allRooms) {
            boolean matchesSearch = String.valueOf(room.getRoomNumber()).contains(search);

            boolean matchesType = type == null
                    || type.equals("All Types")
                    || type.equals(getRoomType(room));

            boolean matchesStatus = status == null
                    || status.equals("All Statuses")
                    || status.equals(getStatusName(room.getStatus()));

            if (matchesSearch && matchesType && matchesStatus) {
                results.add(room);
            }
        }

        roomsTable.getSelectionModel().clearSelection();
        roomsTable.setItems(FXCollections.observableArrayList(results));
        resultsLabel.setText(results.size() + " rooms found");
        showRoomDetails(null);
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        typeFilter.setValue("All Types");
        statusFilter.setValue("All Statuses");
        applyFilters();
    }

    // ==================== LOAD ROOMS ====================

    private void loadRooms() {
        try {
            allRooms = roomManager.findAllRooms();
            applyFilters();
        } catch (Exception e) {
            allRooms = new ArrayList<>();
            roomsTable.getItems().clear();
            resultsLabel.setText("Unable to load rooms.");
            showRoomDetails(null);

            e.printStackTrace();
            showError("Could not load rooms.");
        }
    }

    @FXML
    private void refresh() {
        loadRooms();
    }

    // ==================== ROOM DETAILS ====================

    private void showRoomDetails(Room room) {
        markCleanedButton.setDisable(true);
        markCleanedButton.setText("Mark as Cleaned");
        maintenanceButton.setDisable(true);
        editRoomButton.setDisable(true);
        deleteRoomButton.setDisable(true);

        if (room == null) {
            Label[] labels = {
                    roomNumberLabel, roomTypeLabel, roomStatusLabel,
                    capacityLabel, viewLabel, priceLabel
            };

            for (Label label : labels) {
                label.setText("—");
            }

            messageLabel.setText("Select a room.");
            return;
        }

        roomNumberLabel.setText(String.valueOf(room.getRoomNumber()));
        roomTypeLabel.setText(getRoomType(room));
        roomStatusLabel.setText(getStatusName(room.getStatus()));
        capacityLabel.setText(String.valueOf(room.getMaxGuests()));
        viewLabel.setText(String.valueOf(room.getViewType()));
        priceLabel.setText(room.getBasePrice() + " EGP / night");

        RoomStatus status = room.getStatus();

        if (isAdmin()) {
            editRoomButton.setDisable(false);
            deleteRoomButton.setDisable(status == RoomStatus.OCCUPIED);
        }

        if (status == RoomStatus.UNDER_CLEANING) {
            markCleanedButton.setDisable(false);
            maintenanceButton.setDisable(false);
            messageLabel.setText("Cleaning or maintenance required.");

        } else if (status == RoomStatus.UNDER_MAINTAINANCE) {
            markCleanedButton.setText("Finish Maintenance");
            markCleanedButton.setDisable(false);
            messageLabel.setText("Finish maintenance when the room is ready.");

        } else if (status == RoomStatus.AVAILABLE) {
            maintenanceButton.setDisable(false);
            messageLabel.setText("Room is available.");

        } else {
            messageLabel.setText("No manual status change allowed.");
        }
    }

    // ==================== STATUS ACTIONS ====================

    @FXML
    private void handleMarkCleaned() {
        changeRoomStatus(RoomStatus.AVAILABLE);
    }

    @FXML
    private void handleMaintenance() {
        changeRoomStatus(RoomStatus.UNDER_MAINTAINANCE);
    }

    private void changeRoomStatus(RoomStatus newStatus) {
        Room selected = roomsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        try {
            Room room = roomManager.findRoomById(selected.getRoomId());

            if (room == null) {
                showError("Room not found.");
                loadRooms();
                return;
            }

            if (room.getStatus() != selected.getStatus()) {
                showError("Room status has changed. Please select it again.");
                loadRooms();
                return;
            }

            RoomStatus status = room.getStatus();

            boolean canMakeAvailable = newStatus == RoomStatus.AVAILABLE
                    && (status == RoomStatus.UNDER_CLEANING
                    || status == RoomStatus.UNDER_MAINTAINANCE);

            boolean canStartMaintenance = newStatus == RoomStatus.UNDER_MAINTAINANCE
                    && (status == RoomStatus.AVAILABLE
                    || status == RoomStatus.UNDER_CLEANING);

            if (!canMakeAvailable && !canStartMaintenance) {
                return;
            }

            roomManager.updateRoomStatus(room.getRoomId(), newStatus);
            loadRooms();

            CustomAlert.success(
                    roomsTable.getScene().getWindow(),
                    "Room Updated",
                    "Room " + room.getRoomNumber()
                            + " status: " + getStatusName(newStatus),
                    "OK"
            );

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // ==================== ADD & EDIT ====================

    @FXML
    private void handleAddRoom() {
        if (isAdmin()) {
            openRoomForm(null);
        }
    }

    @FXML
    private void handleEditRoom() {
        if (!isAdmin()) {
            return;
        }

        Room selected = roomsTable.getSelectionModel().getSelectedItem();

        if (selected != null) {
            openRoomForm(selected);
        }
    }

    private void openRoomForm(Room selectedRoom) {
        if (!isAdmin()) {
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/admin/room-form.fxml"));

            Parent root = loader.load();
            RoomFormController controller = loader.getController();

            controller.setAdmin(currentAdmin);

            if (selectedRoom == null) {
                controller.setupAddMode();

            } else {
                Room room = roomManager.findRoomById(selectedRoom.getRoomId());

                if (room == null) {
                    showError("Room not found.");
                    loadRooms();
                    return;
                }

                controller.setupEditMode(room);
            }

            Stage stage = new Stage();
            stage.initOwner(roomsTable.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle(selectedRoom == null ? "Add New Room" : "Edit Room");
            stage.setScene(new Scene(root, 570, 650));
            stage.setResizable(false);
            stage.centerOnScreen();
            stage.showAndWait();

            if (controller.isSaved()) {
                loadRooms();
            }

        } catch (Exception e) {
            e.printStackTrace();
            showError("Could not open the room form.");
        }
    }

    // ==================== DELETE ROOM ====================

    @FXML
    private void handleDeleteRoom() {
        if (!isAdmin()) {
            return;
        }

        Room selected = roomsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        try {
            Room room = roomManager.findRoomById(selected.getRoomId());

            if (room == null) {
                showError("Room not found.");
                loadRooms();
                return;
            }

            if (room.getStatus() == RoomStatus.OCCUPIED) {
                showError("Occupied rooms cannot be deleted.");
                loadRooms();
                return;
            }

            if (hasReservations(room)) {
                showError("This room cannot be deleted because "
                        + "it is linked to existing reservations.");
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

            // Recheck after confirmation
            room = roomManager.findRoomById(selected.getRoomId());

            if (room == null) {
                showError("Room not found.");
                loadRooms();
                return;
            }

            if (room.getStatus() == RoomStatus.OCCUPIED || hasReservations(room)) {
                showError("The room can no longer be deleted.");
                loadRooms();
                return;
            }

            if (!roomManager.deleteRoom(room.getRoomId())) {
                showError("Could not delete the room.");
                return;
            }

            loadRooms();

            CustomAlert.success(
                    roomsTable.getScene().getWindow(),
                    "Room Deleted",
                    "Room " + room.getRoomNumber() + " was deleted successfully.",
                    "OK"
            );

        } catch (Exception e) {
            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // ==================== HELPERS ====================

    private boolean hasReservations(Room room) {
        for (Reservation reservation : reservationManager.findAllReservations()) {
            if (reservation.getRoom() != null
                    && reservation.getRoom().getRoomId() == room.getRoomId()) {
                return true;
            }
        }

        return false;
    }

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

    private void showError(String message) {
        CustomAlert.error(
                roomsTable.getScene() == null
                        ? null : roomsTable.getScene().getWindow(),
                "Error",
                message == null ? "An error occurred." : message
        );
    }
}