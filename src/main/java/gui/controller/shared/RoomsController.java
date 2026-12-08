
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
    @FXML private Button markCleanedButton, maintenanceButton,
            addRoomButton, editRoomButton, deleteRoomButton;
    @FXML private HBox adminActions;

    @FXML
    private void initialize() {
        setupTable();

        typeFilter.getItems().addAll("All Types", "Single", "Double", "Suite", "VIP");
        typeFilter.setValue("All Types");
        statusFilter.getItems().addAll("All Statuses", "Available",
                "Occupied", "Under Cleaning", "Maintenance");
        statusFilter.setValue("All Statuses");

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        roomsTable.getSelectionModel().selectedItemProperty()
                .addListener((o, a, b) -> showRoomDetails(b));

        showAdminActions(false);
        showRoomDetails(null);
        loadRooms();
    }

    public void setAdmin(Admin admin) {
        currentAdmin = admin;
        boolean allowed = isAdmin();
        showAdminActions(allowed);

        subtitleLabel.setText(allowed
                ? "Manage hotel rooms, prices, features and status."
                : "Monitor hotel rooms and manage their current status.");

        showRoomDetails(selectedRoom());
    }

    private void showAdminActions(boolean allowed) {
        addRoomButton.setVisible(allowed);
        addRoomButton.setManaged(allowed);
        adminActions.setVisible(allowed);
        adminActions.setManaged(allowed);
    }

    private boolean isAdmin() {
        return currentAdmin != null && currentAdmin.isLoggedIn();
    }

    private Room selectedRoom() {
        return roomsTable.getSelectionModel().getSelectedItem();
    }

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
                setText(empty ? null : status);
                setStyle("");

                if (empty || status == null) return;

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

    @FXML
    private void applyFilters() {
        String search = searchField.getText().trim();
        String type = typeFilter.getValue(), status = statusFilter.getValue();
        List<Room> results = new ArrayList<>();

        for (Room r : allRooms) {
            if (String.valueOf(r.getRoomNumber()).contains(search)
                    && matches(type, "All Types", getRoomType(r))
                    && matches(status, "All Statuses", getStatusName(r.getStatus())))
                results.add(r);
        }

        roomsTable.getSelectionModel().clearSelection();
        roomsTable.setItems(FXCollections.observableArrayList(results));
        resultsLabel.setText(results.size() + " rooms found");
        showRoomDetails(null);
    }

    private boolean matches(String filter, String all, String value) {
        return filter == null || filter.equals(all) || filter.equals(value);
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        typeFilter.setValue("All Types");
        statusFilter.setValue("All Statuses");
        applyFilters();
    }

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

    private void showRoomDetails(Room r) {
        RoomStatus status = r == null ? null : r.getStatus();

        boolean cleaning = status == RoomStatus.UNDER_CLEANING;
        boolean maintenance = status == RoomStatus.UNDER_MAINTAINANCE;
        boolean available = status == RoomStatus.AVAILABLE;

        markCleanedButton.setDisable(!cleaning && !maintenance);
        markCleanedButton.setText(maintenance ? "Finish Maintenance" : "Mark as Cleaned");
        maintenanceButton.setDisable(!cleaning && !available);
        editRoomButton.setDisable(r == null || !isAdmin());
        deleteRoomButton.setDisable(r == null || !isAdmin() || status == RoomStatus.OCCUPIED);

        if (r == null) {
            Label[] labels = {roomNumberLabel, roomTypeLabel, roomStatusLabel,
                    capacityLabel, viewLabel, priceLabel};

            for (Label label : labels) label.setText("—");

            messageLabel.setText("Select a room.");
            return;
        }

        roomNumberLabel.setText(String.valueOf(r.getRoomNumber()));
        roomTypeLabel.setText(getRoomType(r));
        roomStatusLabel.setText(getStatusName(status));
        capacityLabel.setText(String.valueOf(r.getMaxGuests()));
        viewLabel.setText(String.valueOf(r.getViewType()));
        priceLabel.setText(r.getBasePrice() + " EGP / night");

        if (cleaning)
            messageLabel.setText("Cleaning or maintenance required.");
        else if (maintenance)
            messageLabel.setText("Finish maintenance when the room is ready.");
        else if (available)
            messageLabel.setText("Room is available.");
        else
            messageLabel.setText("No manual status change allowed.");
    }

    @FXML
    private void handleMarkCleaned() {
        changeRoomStatus(RoomStatus.AVAILABLE);
    }

    @FXML
    private void handleMaintenance() {
        changeRoomStatus(RoomStatus.UNDER_MAINTAINANCE);
    }

    private void changeRoomStatus(RoomStatus newStatus) {
        Room selected = selectedRoom();
        if (selected == null) return;

        try {
            Room r = findRoom(selected);
            if (r == null) return;

            RoomStatus status = r.getStatus();

            if (status != selected.getStatus()) {
                showError("Room status has changed. Please select it again.");
                loadRooms();
                return;
            }

            boolean allowed = newStatus == RoomStatus.AVAILABLE
                    && (status == RoomStatus.UNDER_CLEANING || status == RoomStatus.UNDER_MAINTAINANCE)
                    || newStatus == RoomStatus.UNDER_MAINTAINANCE
                    && (status == RoomStatus.AVAILABLE || status == RoomStatus.UNDER_CLEANING);

            if (!allowed) return;

            roomManager.updateRoomStatus(r.getRoomId(), newStatus);
            success("Room Updated", "Room " + r.getRoomNumber()
                    + " status: " + getStatusName(newStatus));

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleAddRoom() {
        openRoomForm(null);
    }

    @FXML
    private void handleEditRoom() {
        if (!isAdmin()) return;
        Room r = selectedRoom();
        if (r != null) openRoomForm(r);
    }

    private void openRoomForm(Room selected) {
        if (!isAdmin()) return;

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/admin/room-form.fxml"));

            Scene scene = new Scene(loader.load(), 570, 650);
            RoomFormController controller = loader.getController();
            controller.setAdmin(currentAdmin);

            if (selected == null) {
                controller.setupAddMode();
            } else {
                Room r = findRoom(selected);
                if (r == null) return;
                controller.setupEditMode(r);
            }

            Stage stage = new Stage();
            stage.initOwner(roomsTable.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setTitle(selected == null ? "Add New Room" : "Edit Room");
            stage.setScene(scene);
            stage.setResizable(false);
            stage.centerOnScreen();
            stage.showAndWait();

            if (controller.isSaved()) loadRooms();

        } catch (Exception e) {
            e.printStackTrace();
            showError("Could not open the room form.");
        }
    }

    @FXML
    private void handleDeleteRoom() {
        if (!isAdmin()) return;

        Room selected = selectedRoom();
        if (selected == null) return;

        try {
            Room r = findRoom(selected);
            if (r == null) return;

            if (r.getStatus() == RoomStatus.OCCUPIED) {
                showError("Occupied rooms cannot be deleted.");
                loadRooms();
                return;
            }

            if (hasReservations(r)) {
                showError("This room cannot be deleted because it is linked to existing reservations.");
                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    roomsTable.getScene().getWindow(), "Confirm Room Deletion",
                    "Are you sure you want to delete Room " + r.getRoomNumber() + "?",
                    "Delete");

            if (!confirmed || !isAdmin()) return;

            r = findRoom(selected);
            if (r == null) return;

            if (r.getStatus() == RoomStatus.OCCUPIED || hasReservations(r)) {
                showError("The room can no longer be deleted.");
                loadRooms();
                return;
            }

            if (!roomManager.deleteRoom(r.getRoomId())) {
                showError("Could not delete the room.");
                return;
            }

            success("Room Deleted", "Room " + r.getRoomNumber() + " was deleted successfully.");

        } catch (Exception e) {
            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    private Room findRoom(Room selected) {
        Room r = roomManager.findRoomById(selected.getRoomId());
        if (r == null) {
            showError("Room not found.");
            loadRooms();
        }
        return r;
    }

    private boolean hasReservations(Room r) {
        for (Reservation reservation : reservationManager.findAllReservations())
            if (reservation.getRoom() != null
                    && reservation.getRoom().getRoomId() == r.getRoomId())
                return true;

        return false;
    }

    private String getRoomType(Room r) {
        if (r instanceof SingleRoom) return "Single";
        if (r instanceof DoubleRoom) return "Double";
        if (r instanceof SuiteRoom) return "Suite";
        if (r instanceof VIPRoom) return "VIP";
        return "Unknown";
    }

    private String getStatusName(RoomStatus status) {
        if (status == RoomStatus.AVAILABLE) return "Available";
        if (status == RoomStatus.OCCUPIED) return "Occupied";
        if (status == RoomStatus.UNDER_CLEANING) return "Under Cleaning";
        if (status == RoomStatus.UNDER_MAINTAINANCE) return "Maintenance";
        return "Unknown";
    }

    private void success(String title, String message) {
        loadRooms();
        CustomAlert.success(roomsTable.getScene().getWindow(), title, message, "OK");
    }

    private void showError(String message) {
        CustomAlert.error(
                roomsTable.getScene() == null ? null : roomsTable.getScene().getWindow(),
                "Error", message == null ? "An error occurred." : message);
    }
}
