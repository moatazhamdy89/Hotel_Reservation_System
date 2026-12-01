package gui.controller.guest;

import com.hotel.model.*;
import com.hotel.manager.ReservationManager;
import com.hotel.manager.InvoiceManager;
import com.hotel.enums.PaymentMethod;
import gui.utils.CustomAlert;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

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

    @FXML private Label pageTitle, summaryTitle, totalTitle, depositTitle;
    @FXML private Label invoiceIdLabel, reservationIdLabel;
    @FXML private Label accommodationCostLabel, servicesCostLabel, discountLabel;
    @FXML private Label remainingNoteLabel;

    @FXML private ToggleGroup paymentMethodGroup;
    @FXML private RadioButton cardRadio, instapayRadio, cashRadio;
    @FXML private VBox cardForm, instapayForm, cashForm;
    @FXML private VBox invoiceInfo, invoiceCharges;

    @FXML private TextField cardNumberField, expiryField, instapayAccountField;
    @FXML private PasswordField cvvField;
    @FXML private CheckBox cashConfirmation;
    @FXML private Button payDepositButton, backButton;

    private final ReservationManager reservationManager = new ReservationManager();
    private final InvoiceManager invoiceManager = new InvoiceManager();

    private Room room;
    private Accommodation accommodation;
    private Guest guest;
    private RoomInvoice invoice;

    private LocalDate checkIn, checkOut;
    private BigDecimal total, deposit, remaining;

    private boolean processingPayment, paymentCompleted;
    private Runnable backAction, onPaymentSuccess;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    @FXML
    public void initialize() {
        var logo = getClass().getResource("/images/instapay-logo.png");

        if (logo != null)
            instapayLogo.setImage(new Image(logo.toExternalForm()));
        else
            showNode(instapayLogo, false);

        cardRadio.setSelected(true);
        updatePaymentForm();

        paymentMethodGroup.selectedToggleProperty().addListener((obs, old, next) -> {
            paymentMessage.setText("");
            clearFields();
            updatePaymentForm();
        });

        restrict(cardNumberField, "[0-9]{0,16}");
        restrict(cvvField, "[0-9]{0,3}");
        restrict(expiryField, "[0-9]{0,2}(/[0-9]{0,2})?");

        payDepositButton.setDisable(true);
        payDepositButton.setOnAction(e -> handlePayment());

        backButton.setOnAction(e -> {
            clearFields();
            if (backAction != null) backAction.run();
        });
    }

    // ================= DEPOSIT MODE =================

    public void setPaymentData(
            Room room, Accommodation accommodation,
            LocalDate checkIn, LocalDate checkOut,
            int guests, Guest guest, String roomType,
            Image selectedRoomImage, BigDecimal total,
            BigDecimal deposit, BigDecimal remaining,
            Runnable backAction) {

        this.invoice = null;
        this.accommodation = accommodation;
        this.backAction = backAction;

        setSummary(room, guest, checkIn, checkOut,
                roomType, selectedRoomImage, total, deposit, remaining);

        updatePaymentMode();
    }

    // ================= INVOICE MODE =================

    public void setInvoiceData(RoomInvoice invoice, Runnable backAction) {
        this.invoice = invoice;
        this.backAction = backAction;

        Reservation reservation = invoice.getReservation();
        Room reservedRoom = reservation.getRoom();

        String type = reservedRoom.getClass().getSimpleName()
                .replace("Room", "");

        var url = getClass().getResource("/images/rooms/"
                + type.toLowerCase(Locale.ROOT) + ".jpg");

        Image image = url == null ? null : new Image(url.toExternalForm());

        setSummary(reservedRoom, reservation.getGuest(),
                reservation.getCheckInDate(), reservation.getCheckOutDate(),
                type + " Room", image, invoice.getTotalAmount(),
                reservation.getDepositAmount(), invoice.getRemainingAmount());

        invoiceIdLabel.setText("Invoice #" + invoice.getInvoiceId());
        reservationIdLabel.setText("Reservation #" + reservation.getReservationId());

        accommodationCostLabel.setText(money(reservation.calculateAccommodationCost()));
        servicesCostLabel.setText(money(invoice.calculateServicesCost()));
        discountLabel.setText(money(invoice.getDiscountAmount().negate()));

        updatePaymentMode();
    }

    // ================= SHARED SUMMARY =================

    private void setSummary(Room room, Guest guest,
                            LocalDate checkIn, LocalDate checkOut,
                            String roomType, Image image,
                            BigDecimal total, BigDecimal deposit,
                            BigDecimal remaining) {

        this.room = room;
        this.guest = guest;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.total = total;
        this.deposit = deposit;
        this.remaining = remaining;

        roomImage.setImage(image);
        guestNameLabel.setText(guest.getFirstName() + " " + guest.getLastName());
        roomTypeLabel.setText(roomType);
        roomNumberLabel.setText(String.valueOf(room.getRoomNumber()));

        checkInLabel.setText(checkIn.format(formatter));
        checkOutLabel.setText(checkOut.format(formatter));
        nightsLabel.setText(ChronoUnit.DAYS.between(checkIn, checkOut) + " Nights");

        totalPriceLabel.setText(money(total));
        depositLabel.setText(money(deposit));
        remainingLabel.setText(money(remaining));
    }

    private void updatePaymentMode() {
        boolean invoiceMode = invoice != null;

        pageTitle.setText(invoiceMode ? "Pay Invoice" : "Pay Deposit");
        summaryTitle.setText(invoiceMode ? "Invoice Summary" : "Booking Summary");

        totalTitle.setText(invoiceMode ? "Total Bill" : "Total Reservation Price");
        depositTitle.setText(invoiceMode ? "Deposit Paid" : "Deposit Amount (Now)");

        remainingNoteLabel.setText(invoiceMode
                ? "Pay the remaining balance to settle your invoice."
                : "The remaining balance will be paid after check-out.");

        backButton.setText(invoiceMode
                ? "← Back to My Invoices"
                : "← Back to Reservation Details");

        showNode(invoiceInfo, invoiceMode);
        showNode(invoiceCharges, invoiceMode);

        updatePayButton();
        payDepositButton.setDisable(invoiceMode && invoice.isPaid());
    }

    private void updatePayButton() {
        payDepositButton.setText(invoice != null
                ? "Pay Now (" + money(remaining) + ")"
                : "Pay Deposit (" + money(deposit) + ")");
    }

    public void setOnPaymentSuccess(Runnable onPaymentSuccess) {
        this.onPaymentSuccess = onPaymentSuccess;
    }

    // ================= PAYMENT =================

    private void handlePayment() {
        if (processingPayment || paymentCompleted) return;

        paymentMessage.setText("");

        PaymentMethod method;
        boolean valid;

        if (cardRadio.isSelected()) {
            method = PaymentMethod.VISA;
            valid = validateCard();
        } else if (instapayRadio.isSelected()) {
            method = PaymentMethod.INSTAPAY;
            valid = validateInstaPay();
        } else {
            method = PaymentMethod.CASH;
            valid = cashRadio.isSelected() && validateCash();
        }

        if (valid) processPayment(method);
    }

    private void processPayment(PaymentMethod method) {
        processingPayment = true;
        setPaymentControlsDisabled(true);

        payDepositButton.setText("Processing...");
        paymentMessage.setText("");
        clearFields();

        Task<String> task = new Task<>() {
            @Override
            protected String call() {
                return invoice != null
                        ? settleInvoice(method)
                        : saveReservation();
            }
        };

        task.setOnSucceeded(e -> {
            processingPayment = false;
            paymentCompleted = true;

            payDepositButton.setText(invoice != null
                    ? "Invoice Paid" : "Reservation Confirmed");

            if (invoice != null)
                remainingLabel.setText(money(BigDecimal.ZERO));

            paymentMessage.setStyle("-fx-text-fill: #287A45;");
            paymentMessage.setText("Payment completed successfully.");

            CustomAlert.success(
                    payDepositButton.getScene().getWindow(),
                    invoice != null ? "Invoice Paid!" : "Reservation Confirmed!",
                    task.getValue()
                            + "\nPayment Method: " + paymentMethodName(method)
                            + "\n\nThank you for choosing Elite Hotel!",
                    "Done");

            if (onPaymentSuccess != null) onPaymentSuccess.run();
        });

        task.setOnFailed(e -> {
            processingPayment = false;
            setPaymentControlsDisabled(false);
            updatePayButton();

            Throwable error = task.getException();
            if (error != null) error.printStackTrace();

            String message = error instanceof IllegalStateException
                    ? error.getMessage()
                    : "Could not complete the payment. Please try again.";

            showError(message);

            CustomAlert.error(
                    payDepositButton.getScene().getWindow(),
                    "Payment Failed", message);
        });

        Thread thread = new Thread(task, "hotel-payment");
        thread.setDaemon(true);
        thread.start();
    }

    // ================= SAVE RESERVATION =================

    private String saveReservation() {
        Reservation reservation = new Reservation(
                checkIn, checkOut, accommodation, guest, room);

        if (reservation.calculateAccommodationCost().compareTo(total) != 0
                || reservation.getDepositAmount().compareTo(deposit) != 0) {
            throw new IllegalStateException("Reservation prices have changed.");
        }

        reservation.payDeposit();

        if (!reservationManager.addReservation(reservation)) {
            throw new IllegalStateException(
                    "This room is no longer available for the selected dates.");
        }

        return "Your demo deposit payment was successful."
                + "\n\nReservation ID: #" + reservation.getReservationId()
                + "\nDeposit Paid: " + money(reservation.getDepositAmount())
                + "\nStatus: " + reservation.getStatus();
    }

    // ================= PAY EXISTING INVOICE =================

    private String settleInvoice(PaymentMethod method) {
        Invoice latest = invoiceManager.findInvoiceById(invoice.getInvoiceId());

        if (!(latest instanceof RoomInvoice savedInvoice))
            throw new IllegalStateException("Invoice not found.");

        if (savedInvoice.getReservation().getGuest().getUserID() != guest.getUserID())
            throw new IllegalStateException("This invoice does not belong to your account.");

        if (savedInvoice.isPaid())
            throw new IllegalStateException("This invoice is already paid.");

        if (savedInvoice.getRemainingAmount().compareTo(remaining) != 0)
            throw new IllegalStateException("Invoice balance has changed. Please reopen it.");

        Invoice paidInvoice = invoiceManager.payInvoice(
                savedInvoice.getInvoiceId(), method);

        return "Your demo invoice payment was successful."
                + "\n\nInvoice ID: #" + paidInvoice.getInvoiceId()
                + "\nAmount Paid: " + money(remaining)
                + "\nRemaining Balance: " + money(paidInvoice.getRemainingAmount())
                + "\nStatus: PAID";
    }

    // ================= VALIDATION =================

    private boolean validateCard() {
        if (!cardNumberField.getText().matches("[0-9]{16}")) {
            showError("Card number must contain exactly 16 digits.");
            cardNumberField.requestFocus();
            return false;
        }

        if (!isValidExpiry(expiryField.getText())) {
            showError("Enter a valid expiration date (MM/YY).");
            expiryField.requestFocus();
            return false;
        }

        if (!cvvField.getText().matches("[0-9]{3}")) {
            showError("CVV must contain exactly 3 digits.");
            cvvField.requestFocus();
            return false;
        }

        return true;
    }

    private boolean isValidExpiry(String expiry) {
        if (!expiry.matches("(0[1-9]|1[0-2])/[0-9]{2}"))
            return false;

        String[] parts = expiry.split("/");

        YearMonth date = YearMonth.of(
                2000 + Integer.parseInt(parts[1]),
                Integer.parseInt(parts[0]));

        return !date.isBefore(YearMonth.now());
    }

    private boolean validateInstaPay() {
        String account = instapayAccountField.getText().trim();

        boolean valid = account.matches("01[0125][0-9]{8}")
                || account.matches("[a-zA-Z0-9._-]+@instapay");

        if (!valid) {
            showError("Enter a valid mobile number or InstaPay address.");
            instapayAccountField.requestFocus();
        }

        return valid;
    }

    private boolean validateCash() {
        if (!cashConfirmation.isSelected()) {
            showError("Please confirm the cash payment.");
            return false;
        }

        return true;
    }

    // ================= SHARED HELPERS =================

    private String paymentMethodName(PaymentMethod method) {
        return switch (method) {
            case VISA -> "Credit / Debit Card";
            case INSTAPAY -> "InstaPay";
            case CASH -> "Cash";
        };
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP)
                .toPlainString() + " EGP";
    }

    private void restrict(TextField field, String pattern) {
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches(pattern) ? change : null));
    }

    private void updatePaymentForm() {
        showNode(cardForm, cardRadio.isSelected());
        showNode(instapayForm, instapayRadio.isSelected());
        showNode(cashForm, cashRadio.isSelected());
    }

    private void showNode(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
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

    private void showError(String message) {
        paymentMessage.setStyle("-fx-text-fill: #B3261E;");
        paymentMessage.setText(message);
    }

    private void clearFields() {
        cardNumberField.clear();
        expiryField.clear();
        cvvField.clear();
        instapayAccountField.clear();
        cashConfirmation.setSelected(false);
    }
}