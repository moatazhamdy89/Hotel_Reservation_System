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
    @FXML private Label paymentMessage, remainingNoteLabel;
    @FXML private Label pageTitle, summaryTitle, totalTitle, depositTitle;
    @FXML private Label invoiceIdLabel, reservationIdLabel;
    @FXML private Label accommodationCostLabel, servicesCostLabel, discountLabel;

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
        showNode(cashRadio, false);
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

    // Deposit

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

        setSummary(room, guest, checkIn, checkOut, roomType,
                selectedRoomImage, total, deposit, remaining);
        updatePaymentMode();
    }

    // Invoice

    public void setInvoiceData(RoomInvoice invoice, Runnable backAction) {
        this.invoice = invoice;
        this.backAction = backAction;

        Reservation reservation = invoice.getReservation();
        Room reservedRoom = reservation.getRoom();

        String type = reservedRoom.getClass().getSimpleName().replace("Room", "");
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
        boolean isInvoice = invoice != null;

        pageTitle.setText(isInvoice ? "Pay Invoice" : "Pay Deposit");
        summaryTitle.setText(isInvoice ? "Invoice Summary" : "Booking Summary");
        totalTitle.setText(isInvoice ? "Total Bill" : "Total Reservation Price");
        depositTitle.setText(isInvoice ? "Deposit Paid" : "Deposit Amount (Now)");

        remainingNoteLabel.setText(isInvoice
                ? "Pay the remaining balance to settle your invoice."
                : "The remaining balance will be paid after check-out.");

        backButton.setText(isInvoice
                ? "← Back to My Invoices"
                : "← Back to Reservation Details");

        showNode(invoiceInfo, isInvoice);
        showNode(invoiceCharges, isInvoice);
        showNode(cashRadio, isInvoice);

        cardRadio.setSelected(true);
        updatePaymentForm();
        updatePayButton();
        payDepositButton.setDisable(isInvoice && invoice.isPaid());
    }

    private void updatePayButton() {
        payDepositButton.setText(invoice != null
                ? "Pay Now (" + money(remaining) + ")"
                : "Pay Deposit (" + money(deposit) + ")");
    }

    public void setOnPaymentSuccess(Runnable action) {
        onPaymentSuccess = action;
    }

    // Payment

    private void handlePayment() {
        if (processingPayment || paymentCompleted) return;

        paymentMessage.setText("");

        if (cardRadio.isSelected()) {
            if (validateCard())
                processPayment(PaymentMethod.VISA);

        } else if (instapayRadio.isSelected()) {
            if (validateInstaPay())
                processPayment(PaymentMethod.INSTAPAY);

        } else if (invoice != null && cashRadio.isSelected()) {
            if (cashConfirmation.isSelected())
                processPayment(PaymentMethod.CASH);
            else
                showError("Please confirm the cash payment.");

        } else {
            showError("Please select a valid payment method.");
        }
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
                return invoice == null ? saveReservation() : settleInvoice(method);
            }
        };

        task.setOnSucceeded(e -> {
            processingPayment = false;
            paymentCompleted = true;

            String title = invoice == null
                    ? "Reservation Confirmed" : "Invoice Paid";

            payDepositButton.setText(title);

            if (invoice != null)
                remainingLabel.setText(money(BigDecimal.ZERO));

            paymentMessage.setStyle("-fx-text-fill: #287A45;");
            paymentMessage.setText("Payment completed successfully.");

            CustomAlert.success(payDepositButton.getScene().getWindow(),
                    title + "!",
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
            CustomAlert.error(payDepositButton.getScene().getWindow(),
                    "Payment Failed", message);
        });

        Thread thread = new Thread(task, "hotel-payment");
        thread.setDaemon(true);
        thread.start();
    }

    private String saveReservation() {
        Reservation reservation = new Reservation(
                checkIn, checkOut, accommodation, guest, room);

        if (reservation.calculateAccommodationCost().compareTo(total) != 0
                || reservation.getDepositAmount().compareTo(deposit) != 0)
            throw new IllegalStateException("Reservation prices have changed.");

        reservation.payDeposit();

        if (!reservationManager.addReservation(reservation))
            throw new IllegalStateException(
                    "This room is no longer available for the selected dates.");

        return "Your demo deposit payment was successful."
                + "\n\nReservation ID: #" + reservation.getReservationId()
                + "\nDeposit Paid: " + money(reservation.getDepositAmount())
                + "\nStatus: " + reservation.getStatus();
    }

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

        Invoice paid = invoiceManager.payInvoice(savedInvoice.getInvoiceId(), method);

        return "Your demo invoice payment was successful."
                + "\n\nInvoice ID: #" + paid.getInvoiceId()
                + "\nAmount Paid: " + money(remaining)
                + "\nRemaining Balance: " + money(paid.getRemainingAmount())
                + "\nStatus: PAID";
    }

    // Validation

    private boolean validateCard() {
        if (!cardNumberField.getText().matches("[0-9]{16}"))
            return invalid(cardNumberField, "Card number must contain exactly 16 digits.");

        if (!isValidExpiry(expiryField.getText()))
            return invalid(expiryField, "Enter a valid expiration date (MM/YY).");

        if (!cvvField.getText().matches("[0-9]{3}"))
            return invalid(cvvField, "CVV must contain exactly 3 digits.");

        return true;
    }

    private boolean isValidExpiry(String expiry) {
        if (!expiry.matches("(0[1-9]|1[0-2])/[0-9]{2}")) return false;

        String[] parts = expiry.split("/");
        YearMonth date = YearMonth.of(
                2000 + Integer.parseInt(parts[1]),
                Integer.parseInt(parts[0]));

        return !date.isBefore(YearMonth.now());
    }

    private boolean validateInstaPay() {
        String account = instapayAccountField.getText().trim();

        if (account.matches("01[0125][0-9]{8}")
                || account.matches("[a-zA-Z0-9._-]+@instapay"))
            return true;

        return invalid(instapayAccountField,
                "Enter a valid mobile number or InstaPay address.");
    }

    private boolean invalid(TextField field, String message) {
        showError(message);
        field.requestFocus();
        return false;
    }

    // Helpers

    private String paymentMethodName(PaymentMethod method) {
        switch (method) {
            case VISA: return "Credit / Debit Card";
            case INSTAPAY: return "InstaPay";
            case CASH: return "Cash";
            default: return method.name();
        }
    }

    private String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " EGP";
    }

    private void restrict(TextField field, String pattern) {
        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches(pattern) ? change : null));
    }

    private void updatePaymentForm() {
        showNode(cardForm, cardRadio.isSelected());
        showNode(instapayForm, instapayRadio.isSelected());
        showNode(cashForm, invoice != null && cashRadio.isSelected());
    }

    private void showNode(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void setPaymentControlsDisabled(boolean disabled) {
        Node[] controls = {
                payDepositButton, backButton,
                cardRadio, instapayRadio, cashRadio,
                cardForm, instapayForm, cashForm
        };

        for (Node control : controls)
            control.setDisable(disabled);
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