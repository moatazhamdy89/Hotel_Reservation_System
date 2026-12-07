package gui.controller.guest;

import com.hotel.model.*;
import com.hotel.manager.*;
import com.hotel.enums.*;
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
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.*;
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
    @FXML private Label roomTitleLabel, roomNumberTitleLabel;
    @FXML private Label checkInTitleLabel, checkOutTitleLabel, nightsTitleLabel;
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
    private final EventBookingManager eventManager = new EventBookingManager();

    private Room room;
    private Accommodation accommodation;
    private Guest guest;
    private Invoice invoice;
    private EventBooking eventBooking;

    private LocalDate checkIn, checkOut;
    private BigDecimal total, deposit, remaining;

    private boolean processingPayment, paymentCompleted;

    private Runnable backAction, onPaymentSuccess;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final DateTimeFormatter timeFormatter =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    @FXML
    public void initialize() {

        var logo = getClass().getResource("/images/instapay-logo.png");

        if (logo != null)
            instapayLogo.setImage(new Image(logo.toExternalForm()));
        else
            showNode(instapayLogo, false);

        cardRadio.setSelected(true);
        showNode(cashRadio, false);

        paymentMethodGroup.selectedToggleProperty().addListener((obs, old, next) -> {
            clearFields();
            paymentMessage.setText("");
            updatePaymentForm();
        });

        restrict(cardNumberField, "[0-9]{0,16}");
        restrict(cvvField, "[0-9]{0,3}");
        restrict(expiryField, "[0-9]{0,2}(/[0-9]{0,2})?");

        payDepositButton.setDisable(true);
        payDepositButton.setOnAction(e -> handlePayment());

        backButton.setOnAction(e -> {
            clearFields();
            if (backAction != null)
                backAction.run();
        });
    }

    // ROOM DEPOSIT

    public void setPaymentData(
            Room room, Accommodation accommodation,
            LocalDate checkIn, LocalDate checkOut,
            int guests, Guest guest, String roomType,
            Image image, BigDecimal total,
            BigDecimal deposit, BigDecimal remaining,
            Runnable backAction) {

        this.invoice = null;
        this.eventBooking = null;
        this.accommodation = accommodation;
        this.backAction = backAction;

        this.processingPayment = false;
        this.paymentCompleted = false;

        setSummary(room, guest, checkIn, checkOut,
                roomType, image, total, deposit, remaining);

        paymentMessage.setText("");
        clearFields();

        updatePaymentMode();
    }

    // EVENT DEPOSIT

    public void setEventPaymentData(EventBooking booking, Runnable backAction) {

        this.eventBooking = booking;
        this.invoice = null;
        this.backAction = backAction;
        this.guest = booking.getGuest();

        this.processingPayment = false;
        this.paymentCompleted = false;

        EventHall hall = booking.getHall();

        total = hall.getRentalPrice();
        deposit = booking.getDepositAmount();
        remaining = total.subtract(deposit);

        var url = getClass().getResource(
                "/images/events/hall_" + hall.getHallId() + ".jpg");

        if (url == null)
            url = getClass().getResource("/images/events/default.jpg");

        roomImage.setImage(url == null ? null : new Image(url.toExternalForm()));

        guestNameLabel.setText(
                guest.getFirstName() + " " + guest.getLastName());

        roomTypeLabel.setText(hall.getHallName());
        roomNumberLabel.setText("#" + booking.getBookingId());

        checkInLabel.setText(booking.getStartDateTime().format(formatter));
        checkOutLabel.setText(booking.getStartDateTime().format(timeFormatter));
        nightsLabel.setText(booking.getEndDateTime().format(timeFormatter));

        totalPriceLabel.setText(money(total));
        depositLabel.setText(money(deposit));
        remainingLabel.setText(money(remaining));

        paymentMessage.setText("");
        clearFields();

        updatePaymentMode();
    }

    // EVENT INVOICE

    public void setEventInvoiceData(EventInvoice invoice, Runnable backAction) {
        setEventPaymentData(invoice.getEventBooking(), backAction);
        this.invoice = invoice;
        total = invoice.getTotalAmount();
        remaining = invoice.getRemainingAmount();
        deposit = eventBooking.isDepositPaid()
                ? eventBooking.getDepositAmount() : BigDecimal.ZERO;
        totalPriceLabel.setText(money(total));
        depositLabel.setText(money(deposit));
        remainingLabel.setText(money(remaining));
        invoiceIdLabel.setText("Invoice #" + invoice.getInvoiceId());
        reservationIdLabel.setText("Booking #" + eventBooking.getBookingId());
        updatePaymentMode();
    }

    // ROOM INVOICE

    public void setInvoiceData(RoomInvoice invoice, Runnable backAction) {

        this.invoice = invoice;
        this.eventBooking = null;
        this.backAction = backAction;

        this.processingPayment = false;
        this.paymentCompleted = false;

        Reservation reservation = invoice.getReservation();
        Room reservedRoom = reservation.getRoom();

        String type = reservedRoom.getClass()
                .getSimpleName().replace("Room", "");

        var url = getClass().getResource(
                "/images/rooms/" + type.toLowerCase(Locale.ROOT) + ".jpg");

        Image image = url == null ? null : new Image(url.toExternalForm());

        setSummary(
                reservedRoom,
                reservation.getGuest(),
                reservation.getCheckInDate(),
                reservation.getCheckOutDate(),
                type + " Room",
                image,
                invoice.getTotalAmount(),
                reservation.getDepositAmount(),
                invoice.getRemainingAmount()
        );

        invoiceIdLabel.setText("Invoice #" + invoice.getInvoiceId());
        reservationIdLabel.setText(
                "Reservation #" + reservation.getReservationId());

        accommodationCostLabel.setText(
                money(reservation.calculateAccommodationCost()));

        servicesCostLabel.setText(
                money(invoice.calculateServicesCost()));

        discountLabel.setText(
                money(invoice.getDiscountAmount().negate()));

        paymentMessage.setText("");
        clearFields();

        updatePaymentMode();
    }

    private void setSummary(
            Room room, Guest guest,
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

        guestNameLabel.setText(
                guest.getFirstName() + " " + guest.getLastName());

        roomTypeLabel.setText(roomType);
        roomNumberLabel.setText(String.valueOf(room.getRoomNumber()));

        checkInLabel.setText(checkIn.format(formatter));
        checkOutLabel.setText(checkOut.format(formatter));

        nightsLabel.setText(
                ChronoUnit.DAYS.between(checkIn, checkOut) + " Nights");

        totalPriceLabel.setText(money(total));
        depositLabel.setText(money(deposit));
        remainingLabel.setText(money(remaining));
    }

    // PAYMENT DISPLAY

    private void updatePaymentMode() {

        boolean isInvoice = invoice != null;
        boolean isEvent = eventBooking != null;

        roomTitleLabel.setText(isEvent ? "Event Hall" : "Room");
        roomNumberTitleLabel.setText(isEvent ? "Booking ID" : "Room Number");
        checkInTitleLabel.setText(isEvent ? "Event Date" : "Check-in");
        checkOutTitleLabel.setText(isEvent ? "Start Time" : "Check-out");
        nightsTitleLabel.setText(isEvent ? "End Time" : "Nights");

        pageTitle.setText(isInvoice ? "Pay Invoice" :
                isEvent ? "Pay Event Deposit" : "Pay Deposit");

        summaryTitle.setText(isInvoice ? "Invoice Summary" :
                isEvent ? "Event Booking Summary" : "Booking Summary");

        totalTitle.setText(isInvoice ? "Total Bill" :
                isEvent ? "Total Event Price" : "Total Reservation Price");

        depositTitle.setText(isInvoice ? "Deposit Paid" :
                isEvent ? "Deposit Amount (20%)" : "Deposit Amount (Now)");

        remainingNoteLabel.setText(isInvoice
                ? "Pay the remaining balance to settle your invoice."
                : isEvent
                ? "The remaining event balance can be paid later from your invoice."
                : "The remaining balance will be paid after check-out.");

        backButton.setText(isInvoice ? "← Back to My Invoices" :
                isEvent ? "← Back to Event Halls" :
                        "← Back to Reservation Details");

        showNode(invoiceInfo, isInvoice);
        showNode(invoiceCharges, isInvoice && !isEvent);

        // Cash is available only for room invoices.
        showNode(cashRadio, isInvoice && !isEvent);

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

    // PAYMENT

    private void handlePayment() {

        if (processingPayment || paymentCompleted)
            return;

        paymentMessage.setText("");

        if (cardRadio.isSelected()) {

            if (validateCard())
                processPayment(PaymentMethod.VISA);

        } else if (instapayRadio.isSelected()) {

            if (validateInstaPay())
                processPayment(PaymentMethod.INSTAPAY);

        } else if (invoice instanceof RoomInvoice && cashRadio.isSelected()) {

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
        clearFields();

        Task<String> task = new Task<>() {

            @Override
            protected String call() {

                if (eventBooking != null && invoice == null)
                    return saveEventDeposit();

                return invoice == null
                        ? saveReservation()
                        : settleInvoice(method);
            }
        };

        task.setOnSucceeded(e -> {

            processingPayment = false;
            paymentCompleted = true;

            String title = invoice != null
                    ? "Invoice Paid"
                    : eventBooking != null
                    ? "Event Booking Confirmed"
                    : "Reservation Confirmed";

            payDepositButton.setText(title);

            if (invoice != null)
                remainingLabel.setText(money(BigDecimal.ZERO));

            paymentMessage.setStyle("-fx-text-fill: #287A45;");
            paymentMessage.setText("Payment completed successfully.");

            CustomAlert.success(
                    payDepositButton.getScene().getWindow(),
                    title + "!",
                    task.getValue() + "\nPayment Method: " +
                            paymentMethodName(method) +
                            "\n\nThank you for choosing Elite Hotel!",
                    "Done"
            );

            if (onPaymentSuccess != null)
                onPaymentSuccess.run();
        });

        task.setOnFailed(e -> {

            processingPayment = false;
            setPaymentControlsDisabled(false);
            updatePayButton();

            Throwable error = task.getException();

            if (error != null)
                error.printStackTrace();

            String message = error instanceof IllegalStateException
                    ? error.getMessage()
                    : "Could not complete the payment. Please try again.";

            showError(message);

            CustomAlert.error(
                    payDepositButton.getScene().getWindow(),
                    "Payment Failed",
                    message
            );
        });

        Thread thread = new Thread(task, "hotel-payment");
        thread.setDaemon(true);
        thread.start();
    }

    // EVENT PAYMENT

    private String saveEventDeposit() {

        EventBooking latest = eventManager.findBookingById(
                eventBooking.getBookingId());

        if (latest == null)
            throw new IllegalStateException("Event booking not found.");

        if (latest.getGuest() == null ||
                latest.getGuest().getUserID() != guest.getUserID()) {

            throw new IllegalStateException(
                    "This booking does not belong to your account.");
        }

        if (latest.getStatus() != EventBookingStatus.PENDING)
            throw new IllegalStateException(
                    "This booking is no longer pending.");

        if (latest.getDepositAmount().compareTo(deposit) != 0)
            throw new IllegalStateException(
                    "Deposit amount has changed.");

        // payDeposit already pays the deposit, confirms the booking,
        // and creates the EventInvoice inside EventBookingManager.
        EventBooking confirmed = eventManager.payDeposit(
                latest.getBookingId());

        if (confirmed == null ||
                confirmed.getStatus() != EventBookingStatus.CONFIRMED ||
                !confirmed.isDepositPaid()) {

            throw new IllegalStateException(
                    "Could not confirm the event booking.");
        }

        return "Your event deposit payment was successful.\n\n" +
                "Booking ID: #" + confirmed.getBookingId() +
                "\nEvent Hall: " + confirmed.getHall().getHallName() +
                "\nDeposit Paid: " + money(deposit) +
                "\nStatus: " + confirmed.getStatus();
    }

    // ROOM RESERVATION PAYMENT

    private String saveReservation() {

        Reservation reservation = new Reservation(
                checkIn, checkOut, accommodation, guest, room);

        if (reservation.calculateAccommodationCost().compareTo(total) != 0 ||
                reservation.getDepositAmount().compareTo(deposit) != 0) {

            throw new IllegalStateException(
                    "Reservation prices have changed.");
        }

        reservation.payDeposit();

        if (!reservationManager.addReservation(reservation))
            throw new IllegalStateException(
                    "This room is no longer available.");

        return "Your deposit payment was successful.\n\nReservation ID: #" +
                reservation.getReservationId() +
                "\nDeposit Paid: " +
                money(reservation.getDepositAmount()) +
                "\nStatus: " + reservation.getStatus();
    }

    // ROOM INVOICE PAYMENT

    private String settleInvoice(PaymentMethod method) {

        Invoice latest = invoiceManager.findInvoiceById(
                invoice.getInvoiceId());

        if (latest == null || ((invoice instanceof EventInvoice) != (latest instanceof EventInvoice)))
            throw new IllegalStateException("Invoice not found.");

        Guest owner;
        if (latest instanceof RoomInvoice roomInvoice) {
            owner = roomInvoice.getReservation().getGuest();
        } else if (latest instanceof EventInvoice eventInvoice) {
            EventBooking booking = eventInvoice.getEventBooking();
            if (booking.getStatus() != EventBookingStatus.CONFIRMED)
                throw new IllegalStateException("Event booking is not confirmed.");
            owner = booking.getGuest();
        } else {
            throw new IllegalStateException("Unsupported invoice type.");
        }

        if (owner == null || owner.getUserID() != guest.getUserID()) {

            throw new IllegalStateException(
                    "This invoice does not belong to your account.");
        }

        if (latest.isPaid())
            throw new IllegalStateException(
                    "This invoice is already paid.");

        if (latest.getRemainingAmount().compareTo(remaining) != 0)
            throw new IllegalStateException(
                    "Invoice balance has changed.");

        Invoice paid = invoiceManager.payInvoice(
                latest.getInvoiceId(), method);

        return "Your invoice payment was successful.\n\nInvoice ID: #" +
                paid.getInvoiceId() +
                "\nAmount Paid: " + money(remaining) +
                "\nStatus: PAID";
    }

    // VALIDATION

    private boolean validateCard() {

        if (!cardNumberField.getText().matches("[0-9]{16}"))
            return invalid(
                    cardNumberField,
                    "Card number must contain 16 digits.");

        if (!expiryField.getText().matches("(0[1-9]|1[0-2])/[0-9]{2}"))
            return invalid(
                    expiryField,
                    "Enter a valid expiration date (MM/YY).");

        String[] parts = expiryField.getText().split("/");

        YearMonth expiry = YearMonth.of(
                2000 + Integer.parseInt(parts[1]),
                Integer.parseInt(parts[0]));

        if (expiry.isBefore(YearMonth.now()))
            return invalid(expiryField, "Card has expired.");

        if (!cvvField.getText().matches("[0-9]{3}"))
            return invalid(
                    cvvField,
                    "CVV must contain 3 digits.");

        return true;
    }

    private boolean validateInstaPay() {

        String account = instapayAccountField.getText().trim();

        if (account.matches("01[0125][0-9]{8}") ||
                account.matches("[a-zA-Z0-9._-]+@instapay")) {

            return true;
        }

        return invalid(
                instapayAccountField,
                "Enter a valid mobile number or InstaPay address.");
    }

    private boolean invalid(TextField field, String message) {

        showError(message);
        field.requestFocus();

        return false;
    }

    // HELPERS

    private String paymentMethodName(PaymentMethod method) {

        return switch (method) {
            case VISA -> "Credit / Debit Card";
            case INSTAPAY -> "InstaPay";
            case CASH -> "Cash";
        };
    }

    private String money(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.00",
                DecimalFormatSymbols.getInstance(Locale.US));
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount) + " EGP";
    }

    private void restrict(TextField field, String pattern) {

        field.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches(pattern)
                        ? change : null));
    }

    private void updatePaymentForm() {

        showNode(cardForm, cardRadio.isSelected());
        showNode(instapayForm, instapayRadio.isSelected());
        showNode(cashForm,
                invoice instanceof RoomInvoice && cashRadio.isSelected());
    }

    private void showNode(Node node, boolean visible) {

        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void setPaymentControlsDisabled(boolean disabled) {

        Node[] controls = {
                payDepositButton, backButton, cardRadio,
                instapayRadio, cashRadio, cardForm,
                instapayForm, cashForm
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
