package gui.controller.guest;

import com.hotel.model.Room;
import com.hotel.model.Accommodation;
import com.hotel.model.Guest;

import com.hotel.model.Reservation;
import com.hotel.manager.ReservationManager;

import gui.utils.CustomAlert;

import javafx.concurrent.Task;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public class PaymentController {

    @FXML private ImageView roomImage, instapayLogo;

    @FXML private Label guestNameLabel, roomTypeLabel, roomNumberLabel;
    @FXML private Label checkInLabel, checkOutLabel, nightsLabel;
    @FXML private Label totalPriceLabel, depositLabel, remainingLabel;
    @FXML private Label paymentMessage;

    @FXML private ToggleGroup paymentMethodGroup;

    @FXML private RadioButton cardRadio, instapayRadio, cashRadio;

    @FXML private VBox cardForm, instapayForm, cashForm;

    @FXML private TextField cardNumberField, expiryField;
    @FXML private TextField instapayAccountField;

    @FXML private PasswordField cvvField;

    @FXML private CheckBox cashConfirmation;

    @FXML private Button payDepositButton, backButton;

    private Room room;
    private Accommodation accommodation;
    private Guest guest;
    private final ReservationManager reservationManager =
            new ReservationManager();

    private boolean processingPayment = false;

    private boolean reservationCompleted = false;

    private LocalDate checkIn, checkOut;

    private int guests;

    private BigDecimal total, deposit, remaining;

    private Runnable backAction;
    private Runnable onPaymentSuccess;


    @FXML
    public void initialize() {

        URL logo = getClass().getResource(
                "/images/instapay-logo.png"
        );

        if (logo != null) {

            instapayLogo.setImage(
                    new Image(logo.toExternalForm())
            );

        } else {

            instapayLogo.setVisible(false);
            instapayLogo.setManaged(false);
        }

        cardRadio.setSelected(true);

        updatePaymentForm();

        paymentMethodGroup.selectedToggleProperty()
                .addListener((obs, old, next) -> {

                    paymentMessage.setText("");

                    clearFields();

                    updatePaymentForm();
                });

        restrict(cardNumberField, "[0-9]{0,16}");

        restrict(cvvField, "[0-9]{0,3}");

        restrict(expiryField,
                "[0-9]{0,2}(/[0-9]{0,2})?");

        payDepositButton.setDisable(true);

        payDepositButton.setOnAction(
                e -> handlePayment()
        );

        backButton.setOnAction(e -> {

            clearFields();

            if (backAction != null) {
                backAction.run();
            }
        });
    }


    // RECEIVE RESERVATION DATA

    public void setPaymentData(
            Room room,
            Accommodation accommodation,
            LocalDate checkIn,
            LocalDate checkOut,
            int guests,
            Guest guest,
            String roomType,
            Image selectedRoomImage,
            BigDecimal total,
            BigDecimal deposit,
            BigDecimal remaining,
            Runnable backAction) {

        this.room = room;
        this.accommodation = accommodation;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.guests = guests;
        this.guest = guest;

        this.total = total;
        this.deposit = deposit;
        this.remaining = remaining;

        this.backAction = backAction;

        roomImage.setImage(selectedRoomImage);

        guestNameLabel.setText(
                guest.getFirstName() + " "
                        + guest.getLastName()
        );

        roomTypeLabel.setText(roomType);

        roomNumberLabel.setText(
                String.valueOf(room.getRoomNumber())
        );

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "dd MMM yyyy",
                        Locale.ENGLISH
                );

        checkInLabel.setText(
                checkIn.format(formatter)
        );

        checkOutLabel.setText(
                checkOut.format(formatter)
        );

        nightsLabel.setText(
                ChronoUnit.DAYS.between(
                        checkIn, checkOut
                ) + " Nights"
        );

        totalPriceLabel.setText(money(total));

        depositLabel.setText(money(deposit));

        remainingLabel.setText(money(remaining));

        payDepositButton.setText(
                "Pay Deposit (" + money(deposit) + ")"
        );

        payDepositButton.setDisable(false);
    }

    public void setOnPaymentSuccess(Runnable onPaymentSuccess) {
        this.onPaymentSuccess = onPaymentSuccess;
    }
    // MONEY FORMAT

    private String money(BigDecimal amount) {

        return amount
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString() + " EGP";
    }


    // INPUT RESTRICTIONS

    private void restrict(
            TextField field,
            String pattern) {

        field.setTextFormatter(
                new TextFormatter<String>(change ->

                        change.getControlNewText()
                                .matches(pattern)
                                ? change
                                : null
                )
        );
    }


    // PAYMENT METHOD FORMS

    private void updatePaymentForm() {

        showForm(cardForm, cardRadio.isSelected());

        showForm(instapayForm, instapayRadio.isSelected());

        showForm(cashForm, cashRadio.isSelected());
    }


    private void showForm(VBox form, boolean show) {

        form.setVisible(show);

        form.setManaged(show);
    }


    // HANDLE PAYMENT

    private void handlePayment() {

        if (processingPayment || reservationCompleted) {
            return;
        }

        paymentMessage.setText("");

        boolean valid;

        if (cardRadio.isSelected()) {

            valid = validateCard();

        } else if (instapayRadio.isSelected()) {

            valid = validateInstaPay();

        } else {

            valid = cashRadio.isSelected()
                    && validateCash();
        }

        if (!valid) {
            return;
        }

        saveReservation();
    }


    // CARD VALIDATION

    private boolean validateCard() {

        if (!cardNumberField.getText()
                .matches("[0-9]{16}")) {

            showError(
                    "Card number must contain exactly 16 digits."
            );

            cardNumberField.requestFocus();

            return false;
        }

        if (!isValidExpiry(expiryField.getText())) {

            showError(
                    "Enter a valid expiration date (MM/YY)."
            );

            expiryField.requestFocus();

            return false;
        }

        if (!cvvField.getText().matches("[0-9]{3}")) {

            showError(
                    "CVV must contain exactly 3 digits."
            );

            cvvField.requestFocus();

            return false;
        }

        return true;
    }

    private void saveReservation() {

        String paymentMethod;

        if (cardRadio.isSelected()) {

            paymentMethod = "Credit / Debit Card";

        } else if (instapayRadio.isSelected()) {

            paymentMethod = "InstaPay";

        } else {

            paymentMethod = "Cash";
        }

        processingPayment = true;

        setPaymentControlsDisabled(true);

        payDepositButton.setText("Processing...");

        paymentMessage.setText("");

        clearFields();

        Task<Reservation> task = new Task<>() {

            @Override
            protected Reservation call() {

                // Create a new reservation

                Reservation reservation =
                        new Reservation(
                                checkIn,
                                checkOut,
                                accommodation,
                                guest,
                                room
                        );

                // Verify the displayed prices

                if (reservation.calculateAccommodationCost()
                        .compareTo(total) != 0
                        || reservation.getDepositAmount()
                        .compareTo(deposit) != 0) {

                    throw new IllegalStateException(
                            "Reservation prices have changed."
                    );
                }

                // Simulate deposit payment

                reservation.payDeposit();

                // Check availability and save

                boolean saved =
                        reservationManager.addReservation(
                                reservation
                        );

                if (!saved) {

                    throw new IllegalStateException(
                            "This room is no longer available "
                                    + "for the selected dates."
                    );
                }

                return reservation;
            }
        };


        // Reservation saved successfully

        task.setOnSucceeded(event -> {

            processingPayment = false;

            reservationCompleted = true;

            Reservation reservation = task.getValue();

            payDepositButton.setText(
                    "Reservation Confirmed"
            );

            paymentMessage.setStyle(
                    "-fx-text-fill: #287A45;"
            );

            paymentMessage.setText(
                    "Your reservation has been confirmed."
            );

            CustomAlert.success(


                    payDepositButton.getScene().getWindow(),

                    "Reservation Confirmed!",

                    "Your demo deposit payment was successful."

                            + "\n\nReservation ID: #"
                            + reservation.getReservationId()

                            + "\nDeposit Paid: "
                            + money(reservation.getDepositAmount())

                            + "\nPayment Method: "
                            + paymentMethod

                            + "\nStatus: "
                            + reservation.getStatus()

                            + "\n\nThank you for choosing Elite Hotel!",

                    "Done"
            );
            if (onPaymentSuccess != null)
                onPaymentSuccess.run();

        });


        // Reservation failed

        task.setOnFailed(event -> {

            processingPayment = false;

            setPaymentControlsDisabled(false);

            payDepositButton.setText(
                    "Pay Deposit (" + money(deposit) + ")"
            );

            Throwable error = task.getException();

            if (error != null) {
                error.printStackTrace();
            }

            String message =
                    error instanceof IllegalStateException
                            ? error.getMessage()
                            : "Could not complete the reservation. "
                            + "Please try again.";

            showError(message);

            CustomAlert.error(

                    payDepositButton.getScene().getWindow(),

                    "Reservation Failed",

                    message
            );
        });


        // Run database operations in background

        Thread thread = new Thread(
                task,
                "save-reservation"
        );

        thread.setDaemon(true);

        thread.start();
    }

    private void setPaymentControlsDisabled(boolean disabled) {

        payDepositButton.setDisable(disabled);

        backButton.setDisable(disabled);

        cardRadio.setDisable(disabled);

        instapayRadio.setDisable(disabled);

        cashRadio.setDisable(disabled);

        cardForm.setDisable(disabled);

        instapayForm.setDisable(disabled);

        cashForm.setDisable(disabled);
    }


    // EXPIRATION DATE VALIDATION

    private boolean isValidExpiry(String expiry) {

        if (!expiry.matches(
                "(0[1-9]|1[0-2])/[0-9]{2}")) {

            return false;
        }

        String[] parts = expiry.split("/");

        int month = Integer.parseInt(parts[0]);

        int year = 2000 + Integer.parseInt(parts[1]);

        YearMonth expirationDate =
                YearMonth.of(year, month);

        return !expirationDate.isBefore(
                YearMonth.now()
        );
    }


    // INSTAPAY VALIDATION

    private boolean validateInstaPay() {

        String account = instapayAccountField
                .getText()
                .trim();

        boolean validPhone =
                account.matches("01[0125][0-9]{8}");

        boolean validIPA =
                account.matches(
                        "[a-zA-Z0-9._-]+@instapay"
                );

        if (!validPhone && !validIPA) {

            showError(
                    "Enter a valid mobile number or InstaPay address."
            );

            instapayAccountField.requestFocus();

            return false;
        }

        return true;
    }


    // CASH VALIDATION

    private boolean validateCash() {

        if (!cashConfirmation.isSelected()) {

            showError(
                    "Please confirm the cash deposit."
            );

            return false;
        }

        return true;
    }


    // ERROR MESSAGE

    private void showError(String message) {

        paymentMessage.setStyle(
                "-fx-text-fill: #B3261E;"
        );

        paymentMessage.setText(message);
    }


    // CLEAR PAYMENT DATA

    private void clearFields() {

        cardNumberField.clear();

        expiryField.clear();

        cvvField.clear();

        instapayAccountField.clear();

        cashConfirmation.setSelected(false);
    }
}