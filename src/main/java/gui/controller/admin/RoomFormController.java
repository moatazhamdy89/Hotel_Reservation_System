package gui.controller.admin;

import com.hotel.enums.BedType;
import com.hotel.enums.RoomStatus;
import com.hotel.enums.ViewType;

import com.hotel.manager.RoomManager;
import com.hotel.model.*;

import gui.utils.CustomAlert;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;

public class RoomFormController {

    private final RoomManager roomManager =
            new RoomManager();

    private Admin currentAdmin;

    private Room editingRoom;

    private boolean saved = false;


    // ==================== GENERAL INFORMATION ====================

    @FXML private Label titleLabel;
    @FXML private Label capacityLabel;
    @FXML private Label statusLabel;
    @FXML private Label messageLabel;
    @FXML private Label featuresTitleLabel;

    @FXML private TextField roomIdField;
    @FXML private TextField roomNumberField;
    @FXML private TextField floorField;
    @FXML private TextField priceField;

    @FXML private TextArea descriptionField;

    @FXML private VBox floorSection;
    @FXML private VBox descriptionSection;


    // ==================== ROOM TYPES ====================

    @FXML private ToggleGroup roomTypeGroup;

    @FXML private ToggleButton singleButton;
    @FXML private ToggleButton doubleButton;
    @FXML private ToggleButton suiteButton;
    @FXML private ToggleButton vipButton;

    @FXML private HBox roomTypeSection;


    // ==================== ROOM VIEWS ====================

    @FXML private ToggleGroup viewTypeGroup;

    @FXML private ToggleButton seaViewButton;
    @FXML private ToggleButton gardenViewButton;
    @FXML private ToggleButton poolViewButton;

    @FXML private HBox viewTypeSection;


    // ==================== FEATURE SECTIONS ====================

    @FXML private VBox singleFeatures;
    @FXML private VBox doubleFeatures;
    @FXML private VBox suiteFeatures;
    @FXML private VBox vipFeatures;


    // ==================== SINGLE FEATURES ====================

    @FXML private ToggleGroup bedTypeGroup;

    @FXML private ToggleButton singleBedButton;
    @FXML private ToggleButton kingBedButton;


    // ==================== DOUBLE FEATURES ====================

    @FXML private CheckBox doubleBedBox;


    // ==================== SUITE FEATURES ====================

    @FXML private ComboBox<Integer> numberOfRoomsBox;

    @FXML private CheckBox livingRoomBox;
    @FXML private CheckBox diningAreaBox;


    // ==================== VIP FEATURES ====================

    @FXML private CheckBox privatePoolBox;
    @FXML private CheckBox butlerServiceBox;
    @FXML private CheckBox vipLoungeBox;

    @FXML private Label butlerNoteLabel;


    // ==================== ACTIONS ====================

    @FXML private Button saveButton;


    // ==================== INITIALIZE ====================

    @FXML
    private void initialize() {

        numberOfRoomsBox.getItems().addAll(1, 2, 3);

        numberOfRoomsBox.setValue(2);

        singleButton.setSelected(true);

        gardenViewButton.setSelected(true);

        singleBedButton.setSelected(true);

        roomIdField.setEditable(false);

        roomIdField.setText("Auto Generated");

        statusLabel.setText("Available");


        // Prevent deselecting all room types.

        roomTypeGroup.selectedToggleProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue == null) {

                        if (oldValue != null) {

                            oldValue.setSelected(true);
                        }

                        return;
                    }

                    updateFeatures();
                });


        // Prevent deselecting all room views.

        viewTypeGroup.selectedToggleProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue == null && oldValue != null) {

                        oldValue.setSelected(true);
                    }
                });


        // Prevent deselecting all bed types.

        bedTypeGroup.selectedToggleProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue == null && oldValue != null) {

                        oldValue.setSelected(true);
                    }
                });

        updateFeatures();
    }


    // ==================== ADMIN ====================

    public void setAdmin(Admin admin) {

        this.currentAdmin = admin;
    }

    private boolean isAdmin() {

        return currentAdmin != null
                && currentAdmin.isLoggedIn();
    }

    public boolean isSaved() {

        return saved;
    }


    // ==================== ADD MODE ====================

    public void setupAddMode() {

        editingRoom = null;

        saved = false;

        titleLabel.setText("Add New Room");

        saveButton.setText("+ Add Room");

        roomIdField.setText("Auto Generated");

        roomNumberField.clear();

        floorField.clear();

        priceField.clear();

        descriptionField.clear();

        roomNumberField.setDisable(false);

        roomTypeSection.setDisable(false);

        viewTypeSection.setDisable(false);

        setSectionVisible(floorSection, true);

        setSectionVisible(descriptionSection, true);

        singleButton.setSelected(true);

        gardenViewButton.setSelected(true);

        singleBedButton.setSelected(true);

        numberOfRoomsBox.setValue(2);

        doubleBedBox.setSelected(false);

        livingRoomBox.setSelected(false);

        diningAreaBox.setSelected(false);

        privatePoolBox.setSelected(false);

        butlerServiceBox.setSelected(false);

        butlerServiceBox.setDisable(false);

        vipLoungeBox.setSelected(false);

        setSectionVisible(butlerNoteLabel, false);

        displayStatus(RoomStatus.AVAILABLE);

        messageLabel.setText("");

        updateFeatures();
    }


    // ==================== EDIT MODE ====================

    public void setupEditMode(Room room) {

        if (room == null) {

            return;
        }

        editingRoom = room;

        saved = false;

        titleLabel.setText("Edit Room");

        saveButton.setText("Save Changes");

        roomIdField.setText(
                "#" + room.getRoomId()
        );

        roomNumberField.setText(
                String.valueOf(room.getRoomNumber())
        );

        priceField.setText(
                room.getBasePrice().toPlainString()
        );


        // Room type and number cannot be changed
        // using the existing backend methods.

        roomNumberField.setDisable(true);

        roomTypeSection.setDisable(true);

        viewTypeSection.setDisable(true);


        // No existing getters/setters for these fields.

        setSectionVisible(floorSection, false);

        setSectionVisible(descriptionSection, false);


        // Set the current room view.

        if (room.getViewType() == ViewType.SEAVIEW) {

            seaViewButton.setSelected(true);

        } else if (room.getViewType() == ViewType.GARDENVIEW) {

            gardenViewButton.setSelected(true);

        } else if (room.getViewType() == ViewType.POOLVIEW) {

            poolViewButton.setSelected(true);
        }


        // Set the current room type and features.

        if (room instanceof SingleRoom single) {

            singleButton.setSelected(true);

            if (single.getBedType() == BedType.KING) {

                kingBedButton.setSelected(true);

            } else {

                singleBedButton.setSelected(true);
            }

        } else if (room instanceof DoubleRoom doubleRoom) {

            doubleButton.setSelected(true);

            doubleBedBox.setSelected(
                    doubleRoom.isDoubleBedAvailable()
            );

        } else if (room instanceof SuiteRoom suite) {

            suiteButton.setSelected(true);

            numberOfRoomsBox.setValue(
                    suite.getNumberOfRooms()
            );

            livingRoomBox.setSelected(
                    suite.hasLivingRoom()
            );

            diningAreaBox.setSelected(
                    suite.hasDiningArea()
            );

        } else if (room instanceof VIPRoom vip) {

            vipButton.setSelected(true);

            privatePoolBox.setSelected(
                    vip.hasPrivatePoolOrJacuzzi()
            );

            vipLoungeBox.setSelected(
                    vip.isHasVipLoungeAccess()
            );

            if (room.getStatus() == RoomStatus.AVAILABLE) {

                butlerServiceBox.setSelected(
                        vip.hasButlerService()
                );

                butlerServiceBox.setDisable(false);

                setSectionVisible(butlerNoteLabel, false);

            } else {

                butlerServiceBox.setSelected(false);

                butlerServiceBox.setDisable(true);

                butlerNoteLabel.setText(
                        "Butler service can only be edited "
                                + "when the room is available."
                );

                setSectionVisible(butlerNoteLabel, true);
            }
        }

        updateFeatures();

        capacityLabel.setText(
                room.getMaxGuests()
                        + (room.getMaxGuests() == 1
                        ? " Guest"
                        : " Guests")
        );

        displayStatus(room.getStatus());

        messageLabel.setText("");
    }


    // ==================== UPDATE FEATURES ====================

    private void updateFeatures() {

        setSectionVisible(singleFeatures, false);

        setSectionVisible(doubleFeatures, false);

        setSectionVisible(suiteFeatures, false);

        setSectionVisible(vipFeatures, false);


        if (singleButton.isSelected()) {

            setSectionVisible(singleFeatures, true);

            featuresTitleLabel.setText(
                    "04 · Single Room Features"
            );

            capacityLabel.setText("1 Guest");

        } else if (doubleButton.isSelected()) {

            setSectionVisible(doubleFeatures, true);

            featuresTitleLabel.setText(
                    "04 · Double Room Features"
            );

            capacityLabel.setText("2 Guests");

        } else if (suiteButton.isSelected()) {

            setSectionVisible(suiteFeatures, true);

            featuresTitleLabel.setText(
                    "04 · Suite Room Features"
            );

            capacityLabel.setText("4 Guests");

        } else if (vipButton.isSelected()) {

            setSectionVisible(vipFeatures, true);

            featuresTitleLabel.setText(
                    "04 · VIP Room Features"
            );

            capacityLabel.setText("3 Guests");
        }
    }


    // ==================== SELECTED VIEW ====================

    private ViewType getSelectedView() {

        if (seaViewButton.isSelected()) {

            return ViewType.SEAVIEW;
        }

        if (poolViewButton.isSelected()) {

            return ViewType.POOLVIEW;
        }

        return ViewType.GARDENVIEW;
    }


    // ==================== SELECTED BED ====================

    private BedType getSelectedBedType() {

        if (kingBedButton.isSelected()) {

            return BedType.KING;
        }

        return BedType.SINGLE;
    }


    // ==================== DISPLAY STATUS ====================

    private void displayStatus(RoomStatus status) {

        String text;

        String background;

        String color;

        switch (status) {

            case AVAILABLE:

                text = "Available";

                background = "#E6F2E9";

                color = "#278050";

                break;

            case OCCUPIED:

                text = "Occupied";

                background = "#E5EEF8";

                color = "#2878B5";

                break;

            case UNDER_CLEANING:

                text = "Under Cleaning";

                background = "#FFF0D2";

                color = "#B17B25";

                break;

            case UNDER_MAINTAINANCE:

                text = "Maintenance";

                background = "#F5E5E1";

                color = "#B94A48";

                break;

            default:

                text = status.name();

                background = "#F1EEE7";

                color = "#102344";
        }

        statusLabel.setText(text);

        statusLabel.setStyle(
                "-fx-background-color:" + background + ";"
                        + "-fx-text-fill:" + color + ";"
        );
    }


    // ==================== SAVE ====================

    @FXML
    private void handleSave() {

        if (!isAdmin()) {

            showError("Only administrators can manage rooms.");

            return;
        }

        messageLabel.setText("");

        try {

            BigDecimal price = validatePrice();

            boolean adding = editingRoom == null;

            if (adding) {

                addRoom(price);

            } else {

                updateRoom(price);
            }

            saved = true;

            CustomAlert.success(
                    saveButton.getScene().getWindow(),
                    adding ? "Room Added" : "Room Updated",
                    adding
                            ? "The new room has been added successfully."
                            : "Room information has been updated successfully.",
                    "OK"
            );

            closeForm();

        } catch (Exception e) {

            e.printStackTrace();

            showError(
                    e.getMessage() == null
                            ? "Could not save room."
                            : e.getMessage()
            );
        }
    }


    // ==================== ADD ROOM ====================

    private void addRoom(BigDecimal price) {

        int roomNumber = readPositiveInteger(
                roomNumberField,
                "Room Number"
        );

        int floorNumber = readPositiveInteger(
                floorField,
                "Floor Number"
        );

        String description =
                descriptionField.getText().trim();

        if (description.isEmpty()) {

            throw new IllegalArgumentException(
                    "Please enter a room description."
            );
        }

        if (description.length() > 255) {

            throw new IllegalArgumentException(
                    "Description cannot exceed 255 characters."
            );
        }


        // Check duplicate room numbers.

        for (Room room : roomManager.findAllRooms()) {

            if (room.getRoomNumber() == roomNumber) {

                throw new IllegalArgumentException(
                        "Room number already exists."
                );
            }
        }

        ViewType viewType = getSelectedView();

        Room newRoom;


        // ID is generated by Hibernate and MySQL.
        // Zero represents the unsaved room ID.

        if (singleButton.isSelected()) {

            newRoom = new SingleRoom(
                    0,
                    roomNumber,
                    floorNumber,
                    price,
                    RoomStatus.AVAILABLE,
                    viewType,
                    description,
                    getSelectedBedType()
            );

        } else if (doubleButton.isSelected()) {

            newRoom = new DoubleRoom(
                    0,
                    roomNumber,
                    floorNumber,
                    price,
                    RoomStatus.AVAILABLE,
                    viewType,
                    description,
                    doubleBedBox.isSelected()
            );

        } else if (suiteButton.isSelected()) {

            newRoom = new SuiteRoom(
                    0,
                    roomNumber,
                    floorNumber,
                    price,
                    RoomStatus.AVAILABLE,
                    viewType,
                    description,
                    numberOfRoomsBox.getValue(),
                    livingRoomBox.isSelected(),
                    diningAreaBox.isSelected()
            );

        } else if (vipButton.isSelected()) {

            newRoom = new VIPRoom(
                    0,
                    roomNumber,
                    floorNumber,
                    price,
                    RoomStatus.AVAILABLE,
                    viewType,
                    description,
                    privatePoolBox.isSelected(),
                    butlerServiceBox.isSelected(),
                    vipLoungeBox.isSelected()
            );

        } else {

            throw new IllegalArgumentException(
                    "Please select a room type."
            );
        }

        Room addedRoom = roomManager.addRoom(newRoom);

        if (addedRoom == null || addedRoom.getRoomId() <= 0) {

            throw new IllegalStateException(
                    "Room creation could not be confirmed."
            );
        }
    }


    // ==================== UPDATE ROOM ====================

    private void updateRoom(BigDecimal price) {

        Room room = roomManager.findRoomById(
                editingRoom.getRoomId()
        );

        if (room == null) {

            throw new IllegalArgumentException(
                    "Room no longer exists."
            );
        }

        room.setBasePrice(price);


        if (room instanceof SingleRoom single) {

            single.setBedType(
                    getSelectedBedType()
            );

        } else if (room instanceof DoubleRoom doubleRoom) {

            doubleRoom.setDoubleBedAvailable(
                    doubleBedBox.isSelected()
            );

        } else if (room instanceof SuiteRoom suite) {

            suite.setNumberOfRooms(
                    numberOfRoomsBox.getValue()
            );

            suite.setHasLivingRoom(
                    livingRoomBox.isSelected()
            );

            suite.setHasDiningArea(
                    diningAreaBox.isSelected()
            );

        } else if (room instanceof VIPRoom vip) {

            vip.setHasPrivatePoolOrJacuzzi(
                    privatePoolBox.isSelected()
            );

            vip.setHasVipLoungeAccess(
                    vipLoungeBox.isSelected()
            );

            if (!butlerServiceBox.isDisabled()
                    && room.getStatus() == RoomStatus.AVAILABLE) {

                vip.setHasButlerService(
                        butlerServiceBox.isSelected()
                );
            }
        }

        Room updatedRoom = roomManager.updateRoom(room);

        if (updatedRoom == null) {

            throw new IllegalStateException(
                    "Room update could not be confirmed."
            );
        }
    }


    // ==================== VALIDATION ====================

    private BigDecimal validatePrice() {

        String text = priceField.getText().trim();

        BigDecimal price;

        try {

            price = new BigDecimal(text);

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Please enter a valid room price."
            );
        }

        if (price.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Room price must be greater than zero."
            );
        }

        if (price.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Price cannot have more than two decimal places."
            );
        }

        if (price.compareTo(
                new BigDecimal("99999999.99")
        ) > 0) {

            throw new IllegalArgumentException(
                    "Room price exceeds the allowed limit."
            );
        }

        return price;
    }


    private int readPositiveInteger(
            TextField field,
            String fieldName) {

        int value;

        try {

            value = Integer.parseInt(
                    field.getText().trim()
            );

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    fieldName + " must be a valid integer."
            );
        }

        if (value <= 0) {

            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero."
            );
        }

        return value;
    }


    // ==================== HELPERS ====================

    private void setSectionVisible(
            javafx.scene.Node node,
            boolean visible) {

        node.setVisible(visible);

        node.setManaged(visible);
    }

    private void showError(String message) {

        messageLabel.setText(message);

        CustomAlert.error(
                saveButton.getScene() == null
                        ? null
                        : saveButton.getScene().getWindow(),
                "Room Error",
                message
        );
    }


    // ==================== CANCEL ====================

    @FXML
    private void handleCancel() {

        closeForm();
    }

    private void closeForm() {

        Stage stage = (Stage)
                saveButton.getScene().getWindow();

        stage.close();
    }
}