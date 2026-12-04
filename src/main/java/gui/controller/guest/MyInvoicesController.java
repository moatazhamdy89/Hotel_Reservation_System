package gui.controller.guest;

import com.hotel.manager.InvoiceManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.fxml.FXMLLoader;
import gui.utils.CustomAlert;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class MyInvoicesController {

    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private ComboBox<String> statusCombo;
    @FXML private Button searchButton;
    @FXML private VBox invoicesContainer, loadingContainer, emptyContainer;
    @FXML private Label invoiceCountLabel, emptyMessageLabel, errorLabel;

    private final InvoiceManager invoiceManager = new InvoiceManager();

    private Guest currentGuest;
    private List<RoomInvoice> invoices = new ArrayList<>();

    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    @FXML
    private void initialize() {
        statusCombo.getItems().addAll(
                "All Invoices", "Paid", "Unpaid");

        statusCombo.setValue("All Invoices");
        searchButton.setOnAction(e -> loadInvoices());
    }

    public void setGuestData(Guest guest) {
        currentGuest = guest;
        loadInvoices();
    }

    // ================= LOAD INVOICES =================

    private void loadInvoices() {
        if (currentGuest == null) return;

        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();

        if (from != null && to != null && from.isAfter(to)) {
            showError("Please select a valid date range.");
            return;
        }

        setVisible(errorLabel, false);
        setVisible(emptyContainer, false);
        setVisible(loadingContainer, true);

        searchButton.setDisable(true);
        invoicesContainer.getChildren().clear();

        int guestId = currentGuest.getUserID();

        Task<List<RoomInvoice>> task = new Task<>() {
            @Override
            protected List<RoomInvoice> call() {
                return invoiceManager.findAllInvoices().stream()
                        .filter(RoomInvoice.class::isInstance)
                        .map(RoomInvoice.class::cast)
                        .filter(invoice ->
                                invoice.getReservation()
                                        .getGuest().getUserID() == guestId)
                        .filter(invoice ->
                                invoice.getReservation().getStatus()
                                        == ReservationStatus.CHECKED_OUT)
                        .sorted(Comparator.comparingInt(
                                RoomInvoice::getInvoiceId).reversed())
                        .toList();
            }
        };

        task.setOnSucceeded(e -> {
            invoices = task.getValue();
            setVisible(loadingContainer, false);
            searchButton.setDisable(false);
            displayInvoices();
        });

        task.setOnFailed(e -> {
            setVisible(loadingContainer, false);
            searchButton.setDisable(false);
            showError("Could not load your invoices.");
            task.getException().printStackTrace();
        });

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    // ================= FILTERS =================

    private boolean matchesFilters(RoomInvoice invoice) {
        LocalDate checkout = invoice.getReservation().getCheckOutDate();
        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();

        if (from != null && checkout.isBefore(from)) return false;
        if (to != null && checkout.isAfter(to)) return false;

        return switch (statusCombo.getValue()) {
            case "Paid" -> invoice.isPaid();
            case "Unpaid" -> !invoice.isPaid();
            default -> true;
        };
    }

    private void displayInvoices() {
        invoicesContainer.getChildren().clear();

        List<RoomInvoice> filtered = invoices.stream()
                .filter(this::matchesFilters)
                .toList();

        invoiceCountLabel.setText(
                filtered.size() + " invoice(s) found");

        setVisible(emptyContainer, filtered.isEmpty());

        emptyMessageLabel.setText(invoices.isEmpty()
                ? "Your invoices will appear here after checkout."
                : "No invoices match your selected filters.");

        filtered.forEach(invoice ->
                invoicesContainer.getChildren().add(createCard(invoice)));
    }

    // ================= INVOICE CARD =================

    private HBox createCard(RoomInvoice invoice) {
        Reservation reservation = invoice.getReservation();
        Room room = reservation.getRoom();

        String type = room.getClass().getSimpleName()
                .replace("Room", "");

        boolean paid = invoice.isPaid();

        // Room image
        StackPane picture = new StackPane();
        picture.setMinSize(125, 160);
        picture.setPrefSize(125, 160);
        picture.setMaxSize(125, 160);
        picture.getStyleClass().add("invoice-room-image");

        var url = getClass().getResource("/images/rooms/"
                + type.toLowerCase(Locale.ROOT) + ".jpg");

        if (url != null) {
            ImageView image = new ImageView(
                    new Image(url.toExternalForm()));

            image.setFitWidth(125);
            image.setFitHeight(160);
            image.setPreserveRatio(false);

            picture.getChildren().add(image);
        } else {
            picture.getChildren().add(new Label(type + " Room"));
        }

        // Reservation information
        VBox details = new VBox(8,
                label("Invoice #" + invoice.getInvoiceId(),
                        "invoice-id"),

                label("Reservation #" + reservation.getReservationId(),
                        "invoice-date"),

                label(type + " Room - " + room.getRoomNumber(),
                        "invoice-room-title"),

                detail("Check-in",
                        reservation.getCheckInDate().format(dateFormat)),

                detail("Check-out",
                        reservation.getCheckOutDate().format(dateFormat)),

                detail("Duration",
                        reservation.calculateNights() + " Night(s)"),

                detail("Services", serviceNames(invoice))
        );

        details.setPrefWidth(190);
        HBox.setHgrow(details, Priority.ALWAYS);

        // Existing backend calculations
        VBox bill = new VBox(7,
                priceRow("Accommodation",
                        reservation.calculateAccommodationCost(), ""),

                priceRow("Services",
                        invoice.calculateServicesCost(), ""),

                priceRow("Loyalty Discount",
                        invoice.getDiscountAmount().negate(), ""),

                priceRow("Total Bill",
                        invoice.getTotalAmount(), "invoice-total-row"),

                priceRow("Deposit Paid",
                        reservation.getDepositAmount(), ""),

                priceRow("Remaining Balance",
                        invoice.getRemainingAmount(),
                        paid ? "invoice-settled-row" : "invoice-balance-row")
        );

        bill.setPrefWidth(260);
        bill.getStyleClass().add("invoice-bill-summary");
        HBox.setHgrow(bill, Priority.ALWAYS);

        // Payment status
        Label status = label(paid ? "PAID" : "UNPAID",
                "invoice-status");

        status.getStyleClass().add(
                paid ? "invoice-paid" : "invoice-unpaid");

        VBox actions = new VBox(15, status);
        actions.setAlignment(Pos.CENTER);
        actions.setMinWidth(110);

        if (!paid) {
            Button payButton = new Button("Pay Invoice");
            payButton.getStyleClass().add("pay-invoice-button");
            payButton.setOnAction(e -> payInvoice(invoice));

            actions.getChildren().add(payButton);
        } else {
            actions.getChildren().add(
                    label("Fully Settled", "invoice-detail-value"));
        }

        HBox card = new HBox(15, picture, details, bill, actions);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("invoice-card");

        return card;
    }

    // ================= SERVICES =================

    private String serviceNames(RoomInvoice invoice) {
        ServiceOrder order = invoice.getServiceOrder();

        if (order == null || order.getItems().isEmpty())
            return "No additional services";

        return order.getItems().stream()
                .map(item -> item.getService().getServiceName()
                        + " x" + item.getQuantity())
                .collect(Collectors.joining(", "));
    }

    // ================= PAYMENT =================

    private void payInvoice(RoomInvoice invoice) {
        if (invoice.isPaid()) return;

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/guest/payment.fxml"));

            Node page = loader.load();

            BorderPane guestRoot = (BorderPane)
                    invoicesContainer.getScene().getRoot();

            Node invoicesPage = guestRoot.getCenter();

            Runnable returnToInvoices = () -> {
                guestRoot.setCenter(invoicesPage);
                loadInvoices();
            };

            PaymentController controller = loader.getController();

            controller.setInvoiceData(invoice, returnToInvoices);
            controller.setOnPaymentSuccess(returnToInvoices);

            guestRoot.setCenter(page);

        } catch (Exception e) {
            e.printStackTrace();

            CustomAlert.error(
                    invoicesContainer.getScene().getWindow(),
                    "Payment Error",
                    "Could not open the payment page.");
        }
    }

    // ================= UI HELPERS =================

    private Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }

    private VBox detail(String title, String value) {
        return new VBox(2,
                label(title, "invoice-detail-title"),
                label(value, "invoice-detail-value"));
    }

    private HBox priceRow(String title, BigDecimal amount,
                          String style) {

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8,
                label(title, "invoice-price-title"),
                spacer,
                label(money(amount), "invoice-price-value"));

        row.setAlignment(Pos.CENTER_LEFT);

        if (!style.isEmpty())
            row.getStyleClass().add(style);

        return row;
    }

    private String money(BigDecimal amount) {
        return String.format("%,.2f EGP",
                amount == null ? BigDecimal.ZERO : amount);
    }

    private void setVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        setVisible(errorLabel, true);
    }
}