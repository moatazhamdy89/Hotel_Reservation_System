package gui.controller.guest;

import com.hotel.model.*;
import com.hotel.repository.HibernateRepository;
import gui.utils.CustomAlert;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.net.URL;

public class ReservationDetailsController {

    @FXML private ImageView roomImage;

    @FXML private Label roomTitle;
    @FXML private Label roomInfo;
    @FXML private Label roomDescription;

    @FXML private FlowPane amenitiesContainer;

    @FXML private Label checkInLabel;
    @FXML private Label checkOutLabel;
    @FXML private Label nightsLabel;
    @FXML private Label guestsLabel;
    @FXML private Label roomTypeLabel;

    @FXML private RadioButton breakfastRadio;
    @FXML private RadioButton halfBoardRadio;
    @FXML private RadioButton fullBoardRadio;

    @FXML private Label roomPriceLabel;
    @FXML private Label accommodationPriceLabel;
    @FXML private Label priceNightsLabel;
    @FXML private Label totalLabel;
    @FXML private Label depositLabel;
    @FXML private Label remainingLabel;

    @FXML private Button payDepositButton;

    private Room room;
    private LocalDate checkIn;
    private LocalDate checkOut;

    private int guests;
    private long nights;

    private Accommodation selectedAccommodation;

    private Runnable backAction;

    private BorderPane guestRoot;
    private Guest guest;

    private BigDecimal totalAmount;
    private BigDecimal depositAmount;
    private BigDecimal remainingAmount;

    private final ToggleGroup accommodationGroup =
            new ToggleGroup();

    private final HibernateRepository repository =
            new HibernateRepository();
    private Runnable onPaymentSuccess;


    @FXML
    private void initialize() {

        payDepositButton.setDisable(true);

        breakfastRadio.setToggleGroup(accommodationGroup);
        halfBoardRadio.setToggleGroup(accommodationGroup);
        fullBoardRadio.setToggleGroup(accommodationGroup);

        breakfastRadio.setDisable(true);
        halfBoardRadio.setDisable(true);
        fullBoardRadio.setDisable(true);

        accommodationGroup.selectedToggleProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (newValue != null) {

                        selectedAccommodation =
                                (Accommodation) newValue.getUserData();

                        updatePrices();
                    }
                });
    }


    // PAYMENT CONTEXT

    public void setPaymentContext(BorderPane guestRoot,
                                  Guest guest,
                                  Runnable onPaymentSuccess) {

        this.guestRoot = guestRoot;
        this.guest = guest;
        this.onPaymentSuccess = onPaymentSuccess;
    }


    // RECEIVE RESERVATION DATA

    public void setReservationData(
            Room room,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            Runnable backAction) {

        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.backAction = backAction;

        this.nights = ChronoUnit.DAYS.between(
                checkIn, checkOut
        );

        displayRoomDetails();

        displayReservationDetails();

        loadAccommodations();
    }


    // ROOM DETAILS

    private void displayRoomDetails() {

        String type = getRoomType();

        roomTitle.setText(type + " Room");

        roomInfo.setText(
                "Up to " + room.getMaxGuests()
                        + " Guests  |  "
                        + room.getViewType()
        );

        String description = room.getDescription();

        roomDescription.setText(
                description == null || description.isBlank()
                        ? "No description available."
                        : description
        );

        String path =
                "/images/rooms/"
                        + type.toLowerCase()
                        + ".jpg";

        URL url = getClass().getResource(path);

        if (url != null) {

            roomImage.setImage(
                    new Image(url.toExternalForm())
            );
        }

        displayAmenities();
    }


    // ROOM TYPE

    private String getRoomType() {

        if (room instanceof SingleRoom) return "Single";

        if (room instanceof DoubleRoom) return "Double";

        if (room instanceof SuiteRoom) return "Suite";

        if (room instanceof VIPRoom) return "VIP";

        return "Unknown";
    }


    // ROOM AMENITIES

    private void displayAmenities() {

        amenitiesContainer.getChildren().clear();

        addAmenity(
                "♙",
                "Up to " + room.getMaxGuests() + " Guests"
        );

        addAmenity(
                "▣",
                String.valueOf(room.getViewType())
                        .replace("_", " ")
        );

        if (room instanceof SingleRoom single) {

            addAmenity(
                    "▰",
                    single.getBedType() + " Bed"
            );
        }

        if (room instanceof DoubleRoom doubleRoom) {

            if (doubleRoom.isDoubleBedAvailable()) {

                addAmenity("▰", "Double Bed");
            }

            if (doubleRoom.canAddExtraBed()) {

                addAmenity("+", "Extra Bed");
            }
        }

        if (room instanceof SuiteRoom suite) {

            addAmenity(
                    "▣",
                    suite.getNumberOfRooms() + " Rooms"
            );

            if (suite.hasLivingRoom()) {

                addAmenity("▤", "Living Room");
            }

            if (suite.hasDiningArea()) {

                addAmenity("♨", "Dining Area");
            }
        }

        if (room instanceof VIPRoom vip) {

            if (vip.hasPrivatePoolOrJacuzzi()) {

                addAmenity("≈", "Pool / Jacuzzi");
            }

            if (vip.hasButlerService()) {

                addAmenity("♙", "Butler Service");
            }
        }
    }


    private void addAmenity(
            String symbol,
            String text) {

        Label icon = new Label(symbol);

        icon.getStyleClass().add("amenity-icon");

        Label title = new Label(text);

        title.setWrapText(true);

        title.getStyleClass().add("amenity-text");

        VBox tile = new VBox(6, icon, title);

        tile.setPrefSize(105, 75);

        tile.getStyleClass().add("amenity-tile");

        amenitiesContainer.getChildren().add(tile);
    }


    // RESERVATION DETAILS

    private void displayReservationDetails() {

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "dd MMM yyyy",
                        java.util.Locale.ENGLISH
                );

        checkInLabel.setText(
                checkIn.format(formatter)
        );

        checkOutLabel.setText(
                checkOut.format(formatter)
        );

        nightsLabel.setText(nights + " Nights");

        guestsLabel.setText(guests + " Guests");

        roomTypeLabel.setText(
                getRoomType() + " Room"
        );

        priceNightsLabel.setText(
                String.valueOf(nights)
        );

        roomPriceLabel.setText(
                money(room.getBasePrice())
        );

        accommodationPriceLabel.setText("Loading...");

        totalLabel.setText("—");

        depositLabel.setText("—");

        remainingLabel.setText("—");
    }


    // LOAD ACCOMMODATIONS FROM DATABASE

    private void loadAccommodations() {

        Task<List<Accommodation>> task = new Task<>() {

            @Override
            protected List<Accommodation> call() {

                return repository.findAll(
                        Accommodation.class
                );
            }
        };

        task.setOnSucceeded(event -> {

            List<Accommodation> accommodations =
                    task.getValue();

            for (Accommodation accommodation
                    : accommodations) {

                RadioButton radio = switch (
                        accommodation.getType()) {

                    case BREAKFAST -> breakfastRadio;

                    case HALF_BOARD -> halfBoardRadio;

                    case FULL_BOARD -> fullBoardRadio;
                };

                radio.setUserData(accommodation);

                radio.setDisable(false);

                radio.setText(
                        radio.getText()
                                + " - "
                                + money(
                                accommodation.getPricePerNight()
                        )
                                + " / night"
                );
            }

            if (!breakfastRadio.isDisabled()) {

                breakfastRadio.setSelected(true);

            } else if (!halfBoardRadio.isDisabled()) {

                halfBoardRadio.setSelected(true);

            } else if (!fullBoardRadio.isDisabled()) {

                fullBoardRadio.setSelected(true);

            } else {

                accommodationPriceLabel.setText(
                        "Unavailable"
                );

                new Alert(
                        Alert.AlertType.WARNING,
                        "No accommodation options available."
                ).showAndWait();
            }
        });

        task.setOnFailed(event -> {

            accommodationPriceLabel.setText(
                    "Unavailable"
            );

            payDepositButton.setDisable(true);

            new Alert(
                    Alert.AlertType.ERROR,
                    "Could not load accommodation options."
            ).showAndWait();

            task.getException().printStackTrace();
        });

        Thread thread = new Thread(
                task, "load-accommodations"
        );

        thread.setDaemon(true);

        thread.start();
    }


    // PRICE SUMMARY

    private void updatePrices() {

        if (selectedAccommodation == null
                || room == null
                || guest == null
                || room.getBasePrice() == null
                || selectedAccommodation.getPricePerNight() == null
                || nights <= 0) {

            payDepositButton.setDisable(true);
            return;
        }

        try {

            // Temporary reservation for price calculation

            Reservation reservation = new Reservation(
                    checkIn,
                    checkOut,
                    selectedAccommodation,
                    guest,
                    room
            );

            // Use existing Backend methods

            totalAmount =
                    reservation.calculateAccommodationCost();

            depositAmount =
                    reservation.getDepositAmount();

            remainingAmount =
                    totalAmount.subtract(depositAmount);

            // Display prices

            roomPriceLabel.setText(
                    money(room.getBasePrice())
            );

            accommodationPriceLabel.setText(
                    money(selectedAccommodation.getPricePerNight())
            );

            totalLabel.setText(
                    money(totalAmount)
            );

            depositLabel.setText(
                    money(depositAmount)
            );

            remainingLabel.setText(
                    money(remainingAmount)
            );

            payDepositButton.setDisable(false);

        } catch (RuntimeException e) {

            totalAmount = null;
            depositAmount = null;
            remainingAmount = null;

            totalLabel.setText("Unavailable");
            depositLabel.setText("Unavailable");
            remainingLabel.setText("Unavailable");

            payDepositButton.setDisable(true);

            e.printStackTrace();
        }
    }


    // MONEY FORMAT

    private String money(BigDecimal amount) {

        if (amount == null) return "Unavailable";

        return amount
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString() + " EGP";
    }


    // BACK BUTTON

    @FXML
    private void goBack() {

        if (backAction != null) {

            backAction.run();
        }
    }


    // PAY DEPOSIT BUTTON

    @FXML
    private void payDeposit() {

        if (selectedAccommodation == null
                || totalAmount == null
                || depositAmount == null
                || remainingAmount == null) {

            return;
        }

        try {

            if (guestRoot == null || guest == null) {

                throw new IllegalStateException(
                        "Guest payment context is missing."
                );
            }

            // Keep the current reservation page

            Node reservationPage =
                    guestRoot.getCenter();

            // Load Payment FXML

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/guest/payment.fxml"
                    )
            );

            Node paymentPage = loader.load();

            PaymentController controller =
                    loader.getController();
            controller.setOnPaymentSuccess(onPaymentSuccess);

            // Send all reservation information

            controller.setPaymentData(

                    room,

                    selectedAccommodation,

                    checkIn,

                    checkOut,

                    guests,

                    guest,

                    getRoomType() + " Room",

                    roomImage.getImage(),

                    totalAmount,

                    depositAmount,

                    remainingAmount,

                    () -> guestRoot.setCenter(
                            reservationPage
                    )
            );

            // Display Payment Screen

            guestRoot.setCenter(paymentPage);

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            CustomAlert.error(
                    payDepositButton.getScene().getWindow(),
                    "Payment Error",
                    "Could not open the payment screen."
            );
        }
    }
}