package gui.controller.admin;

import com.hotel.enums.BedType;
import com.hotel.enums.RoomStatus;
import com.hotel.enums.ViewType;
import com.hotel.manager.RoomManager;
import com.hotel.model.*;
        import gui.utils.CustomAlert;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
        import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;

public class RoomFormController {

    private final RoomManager roomManager = new RoomManager();

    private Admin currentAdmin;
    private Room editingRoom;
    private boolean saved = false;

    @FXML private Label titleLabel, capacityLabel, statusLabel,
            messageLabel, featuresTitleLabel, butlerNoteLabel;

    @FXML private TextField roomIdField, roomNumberField,
            floorField, priceField;

    @FXML private TextArea descriptionField;

    @FXML private VBox floorSection, descriptionSection,
            singleFeatures, doubleFeatures, suiteFeatures, vipFeatures;

    @FXML private ToggleGroup roomTypeGroup, viewTypeGroup, bedTypeGroup;

    @FXML private ToggleButton singleButton, doubleButton,
            suiteButton, vipButton;

    @FXML private ToggleButton seaViewButton, gardenViewButton,
            poolViewButton, singleBedButton, kingBedButton;

    @FXML private HBox roomTypeSection, viewTypeSection;

    @FXML private CheckBox doubleBedBox, livingRoomBox, diningAreaBox,
            privatePoolBox, butlerServiceBox, vipLoungeBox;

    @FXML private ComboBox<Integer> numberOfRoomsBox;
    @FXML private Button saveButton;

    // ==================== INITIALIZATION ====================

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

        roomTypeGroup.selectedToggleProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue == null) {
                if (oldValue != null) {
                    oldValue.setSelected(true);
                }
                return;
            }

            updateFeatures();
        });

        ToggleGroup[] groups = {viewTypeGroup, bedTypeGroup};

        for (ToggleGroup group : groups) {
            group.selectedToggleProperty().addListener((obs, oldValue, newValue) -> {
                if (newValue == null && oldValue != null) {
                    oldValue.setSelected(true);
                }
            });
        }

        updateFeatures();
    }

    public void setAdmin(Admin admin) {
        currentAdmin = admin;
    }

    private boolean isAdmin() {
        return currentAdmin != null && currentAdmin.isLoggedIn();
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

        CheckBox[] boxes = {
                doubleBedBox, livingRoomBox, diningAreaBox,
                privatePoolBox, butlerServiceBox, vipLoungeBox
        };

        for (CheckBox box : boxes) {
            box.setSelected(false);
        }


        butlerServiceBox.setDisable(false);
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

        roomIdField.setText("#" + room.getRoomId());
        roomNumberField.setText(String.valueOf(room.getRoomNumber()));
        priceField.setText(room.getBasePrice().toPlainString());

        roomNumberField.setDisable(true);
        roomTypeSection.setDisable(true);
        viewTypeSection.setDisable(true);

        setSectionVisible(floorSection, false);
        setSectionVisible(descriptionSection, false);

        if (room.getViewType() == ViewType.SEAVIEW) {
            seaViewButton.setSelected(true);
        } else if (room.getViewType() == ViewType.GARDENVIEW) {
            gardenViewButton.setSelected(true);
        } else if (room.getViewType() == ViewType.POOLVIEW) {
            poolViewButton.setSelected(true);
        }

        if (room instanceof SingleRoom single) {
            singleButton.setSelected(true);

            if (single.getBedType() == BedType.KING) {
                kingBedButton.setSelected(true);
            } else {
                singleBedButton.setSelected(true);
            }

        } else if (room instanceof DoubleRoom doubleRoom) {
            doubleButton.setSelected(true);
            doubleBedBox.setSelected(doubleRoom.isDoubleBedAvailable());

        } else if (room instanceof SuiteRoom suite) {
            suiteButton.setSelected(true);
            numberOfRoomsBox.setValue(suite.getNumberOfRooms());
            livingRoomBox.setSelected(suite.hasLivingRoom());
            diningAreaBox.setSelected(suite.hasDiningArea());

        } else if (room instanceof VIPRoom vip) {
            vipButton.setSelected(true);
            privatePoolBox.setSelected(vip.hasPrivatePoolOrJacuzzi());
            vipLoungeBox.setSelected(vip.isHasVipLoungeAccess());

            boolean available = room.getStatus() == RoomStatus.AVAILABLE;

            butlerServiceBox.setSelected(available && vip.hasButlerService());
            butlerServiceBox.setDisable(!available);

            if (!available) {
                butlerNoteLabel.setText(
                        "Butler service can only be edited when the room is available.");
            }

            setSectionVisible(butlerNoteLabel, !available);
        }

        updateFeatures();

        capacityLabel.setText(room.getMaxGuests()
                + (room.getMaxGuests() == 1 ? " Guest" : " Guests"));

        displayStatus(room.getStatus());
        messageLabel.setText("");
    }

    // ==================== ROOM FEATURES ====================

    private void updateFeatures() {
        ToggleButton[] buttons = {
                singleButton, doubleButton, suiteButton, vipButton
        };

        VBox[] sections = {
                singleFeatures, doubleFeatures, suiteFeatures, vipFeatures
        };

        String[] types = {"Single", "Double", "Suite", "VIP"};
        String[] capacities = {"1 Guest", "2 Guests", "4 Guests", "3 Guests"};

        for (int i = 0; i < buttons.length; i++) {
            setSectionVisible(sections[i], false);
        }

        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i].isSelected()) {
                setSectionVisible(sections[i], true);
                featuresTitleLabel.setText("04 · " + types[i] + " Room Features");
                capacityLabel.setText(capacities[i]);
                break;
            }
        }
    }

    private ViewType getSelectedView() {
        if (seaViewButton.isSelected()) {
            return ViewType.SEAVIEW;
        }

        if (poolViewButton.isSelected()) {
            return ViewType.POOLVIEW;
        }


        return ViewType.GARDENVIEW;
    }

    private BedType getSelectedBedType() {
        return kingBedButton.isSelected() ? BedType.KING : BedType.SINGLE;
    }

    // ==================== ROOM STATUS ====================

    private void displayStatus(RoomStatus status) {
        String text, background, color;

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
        statusLabel.setStyle("-fx-background-color:" + background + ";"
                + "-fx-text-fill:" + color + ";");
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

            showError(e.getMessage() == null
                    ? "Could not save room." : e.getMessage());
        }
    }

    // ==================== ADD ROOM ====================

    private void addRoom(BigDecimal price) {
        int roomNumber = readPositiveInteger(roomNumberField, "Room Number");
        int floorNumber = readPositiveInteger(floorField, "Floor Number");

        String description = descriptionField.getText().trim();

        if (description.isEmpty()) {
            throw new IllegalArgumentException("Please enter a room description.");
        }

        if (description.length() > 255) {
            throw new IllegalArgumentException("Description cannot exceed 255 characters.");
        }

        for (Room room : roomManager.findAllRooms()) {
            if (room.getRoomNumber() == roomNumber) {
                throw new IllegalArgumentException("Room number already exists.");
            }
        }

        ViewType viewType = getSelectedView();
        RoomStatus status = RoomStatus.AVAILABLE;
        Room newRoom;

        if (singleButton.isSelected()) {
            newRoom = new SingleRoom(
                    0, roomNumber, floorNumber, price,
                    status, viewType, description,
                    getSelectedBedType()
            );

        } else if (doubleButton.isSelected()) {
            newRoom = new DoubleRoom(
                    0, roomNumber, floorNumber, price,
                    status, viewType, description,
                    doubleBedBox.isSelected()
            );


        } else if (suiteButton.isSelected()) {
            newRoom = new SuiteRoom(
                    0, roomNumber, floorNumber, price,
                    status, viewType, description,
                    numberOfRoomsBox.getValue(),
                    livingRoomBox.isSelected(),
                    diningAreaBox.isSelected()
            );

        } else if (vipButton.isSelected()) {
            newRoom = new VIPRoom(
                    0, roomNumber, floorNumber, price,
                    status, viewType, description,
                    privatePoolBox.isSelected(),
                    butlerServiceBox.isSelected(),
                    vipLoungeBox.isSelected()
            );

        } else {
            throw new IllegalArgumentException("Please select a room type.");
        }

        Room addedRoom = roomManager.addRoom(newRoom);

        if (addedRoom == null || addedRoom.getRoomId() <= 0) {
            throw new IllegalStateException("Room creation could not be confirmed.");
        }
    }

    // ==================== UPDATE ROOM ====================

    private void updateRoom(BigDecimal price) {
        Room room = roomManager.findRoomById(editingRoom.getRoomId());

        if (room == null) {
            throw new IllegalArgumentException("Room no longer exists.");
        }

        room.setBasePrice(price);

        if (room instanceof SingleRoom single) {
            single.setBedType(getSelectedBedType());

        } else if (room instanceof DoubleRoom doubleRoom) {
            doubleRoom.setDoubleBedAvailable(doubleBedBox.isSelected());

        } else if (room instanceof SuiteRoom suite) {
            suite.setNumberOfRooms(numberOfRoomsBox.getValue());
            suite.setHasLivingRoom(livingRoomBox.isSelected());
            suite.setHasDiningArea(diningAreaBox.isSelected());

        } else if (room instanceof VIPRoom vip) {
            vip.setHasPrivatePoolOrJacuzzi(privatePoolBox.isSelected());
            vip.setHasVipLoungeAccess(vipLoungeBox.isSelected());

            if (!butlerServiceBox.isDisabled()
                    && room.getStatus() == RoomStatus.AVAILABLE) {

                vip.setHasButlerService(butlerServiceBox.isSelected());
            }
        }

        if (roomManager.updateRoom(room) == null) {
            throw new IllegalStateException("Room update could not be confirmed.");
        }
    }

    // ==================== VALIDATION ====================

    private BigDecimal validatePrice() {
        BigDecimal price;

        try {
            price = new BigDecimal(priceField.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid room price.");
        }

        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Room price must be greater than zero.");
        }

        if (price.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Price cannot have more than two decimal places.");
        }

        if (price.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Room price exceeds the allowed limit.");
        }

        return price;
    }

    private int readPositiveInteger(TextField field, String fieldName) {
        int value;

        try {
            value = Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid integer.");
        }

        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }

        return value;
    }

    // ==================== HELPERS ====================

    private void setSectionVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void showError(String message) {
        messageLabel.setText(message);

        CustomAlert.error(
                saveButton.getScene() == null
                        ? null : saveButton.getScene().getWindow(),
                "Room Error",
                message
        );
    }

    @FXML
    private void handleCancel() {
        closeForm();
    }

    private void closeForm() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }
}