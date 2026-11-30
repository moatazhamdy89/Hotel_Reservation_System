
package gui.controller.receptionist;

import com.hotel.enums.RoomStatus;
import com.hotel.manager.RoomManager;
import com.hotel.manager.DashboardManager;
import com.hotel.model.*;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.ArrayList;
import java.util.List;
import gui.util.HotelAlert;

public class RoomsController {

    private final RoomManager roomManager = new RoomManager();

    private final DashboardManager dashboardManager =
            new DashboardManager();

    private List<Room> allRooms = new ArrayList<>();

    @FXML private Label totalRoomsCount;
    @FXML private Label availableRoomsCount;
    @FXML private Label occupiedRoomsCount;
    @FXML private Label cleaningRoomsCount;
    @FXML private Label maintenanceRoomsCount;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter;
    @FXML private ComboBox<String> statusFilter;

    @FXML private Label resultsLabel;

    @FXML private TableView<Room> roomsTable;

    @FXML private TableColumn<Room, String> numberColumn;
    @FXML private TableColumn<Room, String> typeColumn;
    @FXML private TableColumn<Room, String> capacityColumn;
    @FXML private TableColumn<Room, String> viewColumn;
    @FXML private TableColumn<Room, String> priceColumn;
    @FXML private TableColumn<Room, String> statusColumn;

    @FXML private Label roomNumberLabel;
    @FXML private Label roomTypeLabel;
    @FXML private Label roomStatusLabel;
    @FXML private Label capacityLabel;
    @FXML private Label viewLabel;
    @FXML private Label priceLabel;

    @FXML private Button markCleanedButton;
    @FXML private Button maintenanceButton;
    @FXML private Label messageLabel;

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

        showRoomDetails(null);

        loadRooms();
    }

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
                                setStyle("-fx-text-fill: #278050;"
                                        + "-fx-font-weight: bold;");
                                break;

                            case "Occupied":
                                setStyle("-fx-text-fill: #2878B5;"
                                        + "-fx-font-weight: bold;");
                                break;

                            case "Under Cleaning":
                                setStyle("-fx-text-fill: #B68A35;"
                                        + "-fx-font-weight: bold;");
                                break;

                            case "Maintenance":
                                setStyle("-fx-text-fill: #B94A48;"
                                        + "-fx-font-weight: bold;");
                                break;
                        }
                    }
                }
        );
    }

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

    private void loadRooms() {

        try {

            allRooms = roomManager.findAllRooms();

            totalRoomsCount.setText(
                    String.valueOf(allRooms.size())
            );

            availableRoomsCount.setText(
                    String.valueOf(
                            dashboardManager.calculateRoomsCountByStatus(
                                    RoomStatus.AVAILABLE
                            )
                    )
            );

            occupiedRoomsCount.setText(
                    String.valueOf(
                            dashboardManager.calculateRoomsCountByStatus(
                                    RoomStatus.OCCUPIED
                            )
                    )
            );

            cleaningRoomsCount.setText(
                    String.valueOf(
                            dashboardManager.calculateRoomsCountByStatus(
                                    RoomStatus.UNDER_CLEANING
                            )
                    )
            );

            maintenanceRoomsCount.setText(
                    String.valueOf(
                            dashboardManager.calculateRoomsCountByStatus(
                                    RoomStatus.UNDER_MAINTAINANCE
                            )
                    )
            );

            applyFilters();

        } catch (Exception e) {

            allRooms = new ArrayList<>();

            roomsTable.getItems().clear();

            totalRoomsCount.setText("—");
            availableRoomsCount.setText("—");
            occupiedRoomsCount.setText("—");
            cleaningRoomsCount.setText("—");
            maintenanceRoomsCount.setText("—");

            resultsLabel.setText("Unable to load rooms.");

            showRoomDetails(null);

            showError("Could not load rooms.");
        }
    }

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
                            || selectedType.equals(getRoomType(room));

            boolean matchesStatus =
                    selectedStatus == null
                            || selectedStatus.equals("All Statuses")
                            || selectedStatus.equals(
                            getStatusName(room.getStatus())
                    );

            if (matchesSearch && matchesType && matchesStatus) {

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

    private void showRoomDetails(Room room) {

        markCleanedButton.setDisable(true);
        markCleanedButton.setText("Mark as Cleaned");

        maintenanceButton.setDisable(true);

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

        roomTypeLabel.setText(getRoomType(room));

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

        if (status == RoomStatus.UNDER_CLEANING) {

            markCleanedButton.setDisable(false);
            maintenanceButton.setDisable(false);

            messageLabel.setText(
                    "Cleaning or maintenance required."
            );

        } else if (status == RoomStatus.UNDER_MAINTAINANCE) {

            markCleanedButton.setText("Finish Maintenance");
            markCleanedButton.setDisable(false);

            messageLabel.setText(
                    "Finish maintenance when the room is ready."
            );

        } else if (status == RoomStatus.AVAILABLE) {

            maintenanceButton.setDisable(false);

            messageLabel.setText("Room is available.");

        } else {

            messageLabel.setText("No manual action allowed.");
        }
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

            if (room.getStatus() != selected.getStatus()) {

                showError(
                        "Room status has changed. Please select it again."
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

            } else if (newStatus == RoomStatus.UNDER_MAINTAINANCE) {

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

            Alert alert = new Alert(
                    Alert.AlertType.INFORMATION
            );

            alert.setTitle("Room Updated");

            alert.setHeaderText(null);

            alert.setContentText(
                    "Room " + room.getRoomNumber()
                            + " status: "
                            + getStatusName(newStatus)
            );

            alert.showAndWait();

        } catch (Exception e) {

            showError(e.getMessage());
        }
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

        HotelAlert.error("Error", message);
    }
}
