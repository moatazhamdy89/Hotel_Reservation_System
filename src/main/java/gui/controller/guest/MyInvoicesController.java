
package gui.controller.guest;

import com.hotel.manager.InvoiceManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import com.hotel.enums.EventBookingStatus;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import gui.utils.CustomAlert;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MyInvoicesController {

    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private ComboBox<String> statusCombo;
    @FXML private Button searchButton;

    @FXML private VBox invoicesContainer;
    @FXML private VBox loadingContainer, emptyContainer;

    @FXML private Label invoiceCountLabel;
    @FXML private Label emptyMessageLabel, errorLabel;

    private final InvoiceManager invoiceManager =
            new InvoiceManager();

    private Guest currentGuest;

    private List<Invoice> invoices = new ArrayList<>();

    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final DateTimeFormatter timeFormat =
            DateTimeFormatter.ofPattern("hh:mm a");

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

        Task<List<Invoice>> task = new Task<>() {

            @Override
            protected List<Invoice> call() {

                List<Invoice> result = new ArrayList<>();

                for (Invoice invoice :
                        invoiceManager.findAllInvoices()) {

                    // Room Invoice
                    if (invoice instanceof RoomInvoice roomInvoice) {

                        Reservation reservation =
                                roomInvoice.getReservation();

                        if (reservation.getGuest().getUserID() == guestId
                                && reservation.getStatus()
                                == ReservationStatus.CHECKED_OUT) {

                            result.add(roomInvoice);
                        }
                    }

                    // Event Invoice
                    else if (invoice instanceof EventInvoice eventInvoice) {

                        EventBooking booking =
                                eventInvoice.getEventBooking();

                        if (booking.getGuest() != null
                                && booking.getGuest().getUserID() == guestId) {

                            result.add(eventInvoice);
                        }
                    }
                }

                result.sort(
                        Comparator.comparingInt(
                                Invoice::getInvoiceId).reversed()
                );

                return result;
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

    private boolean matchesFilters(Invoice invoice) {

        LocalDate invoiceDate;

        if (invoice instanceof RoomInvoice roomInvoice) {

            invoiceDate = roomInvoice.getReservation()
                    .getCheckOutDate();

        } else if (invoice instanceof EventInvoice eventInvoice) {

            invoiceDate = eventInvoice.getEventBooking()
                    .getStartDateTime().toLocalDate();

        } else {

            return false;
        }

        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();

        if (from != null && invoiceDate.isBefore(from))
            return false;

        if (to != null && invoiceDate.isAfter(to))
            return false;

        return switch (statusCombo.getValue()) {

            case "Paid" -> invoice.isPaid();

            case "Unpaid" -> !invoice.isPaid();

            default -> true;
        };
    }

    // ================= DISPLAY INVOICES =================

    private void displayInvoices() {

        invoicesContainer.getChildren().clear();

        int count = 0;

        for (Invoice invoice : invoices) {

            if (!matchesFilters(invoice))
                continue;

            if (invoice instanceof RoomInvoice roomInvoice) {

                invoicesContainer.getChildren().add(
                        createRoomCard(roomInvoice)
                );

                count++;

            } else if (invoice instanceof EventInvoice eventInvoice) {

                invoicesContainer.getChildren().add(
                        createEventCard(eventInvoice)
                );

                count++;
            }
        }

        invoiceCountLabel.setText(
                count + " invoice(s) found");

        setVisible(emptyContainer, count == 0);

        emptyMessageLabel.setText(invoices.isEmpty()
                ? "Your invoices will appear here."
                : "No invoices match your selected filters.");
    }

    // ================= ROOM INVOICE CARD =================

    private HBox createRoomCard(RoomInvoice invoice) {

        Reservation reservation = invoice.getReservation();

        Room room = reservation.getRoom();

        String type = room.getClass().getSimpleName()
                .replace("Room", "");

        StackPane picture = createPicture(
                "/images/rooms/"
                        + type.toLowerCase(Locale.ROOT) + ".jpg",
                type + " Room"
        );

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
                        invoice.isPaid()
                                ? "invoice-settled-row"
                                : "invoice-balance-row")
        );

        return createCard(
                picture, details, bill, createActions(invoice)
        );
    }

    // ================= EVENT INVOICE CARD =================

    private HBox createEventCard(EventInvoice invoice) {

        EventBooking booking = invoice.getEventBooking();

        EventHall hall = booking.getHall();

        String imagePath =
                "/images/events/hall_" + hall.getHallId() + ".jpg";

        if (getClass().getResource(imagePath) == null) {

            imagePath = "/images/events/default.jpg";
        }

        StackPane picture = createPicture(
                imagePath, hall.getHallName()
        );

        VBox details = new VBox(8,

                label("Invoice #" + invoice.getInvoiceId(),
                        "invoice-id"),

                label("Event Booking #" + booking.getBookingId(),
                        "invoice-date"),

                label(hall.getHallName(),
                        "invoice-room-title"),

                detail("Event Date",
                        booking.getStartDateTime().format(dateFormat)),

                detail("Start Time",
                        booking.getStartDateTime().format(timeFormat)),

                detail("End Time",
                        booking.getEndDateTime().format(timeFormat))
        );

        BigDecimal paidDeposit = booking.isDepositPaid()
                ? booking.getDepositAmount()
                : BigDecimal.ZERO;

        VBox bill = new VBox(7,

                priceRow("Total Event Price",
                        invoice.getTotalAmount(),
                        "invoice-total-row"),

                priceRow("Deposit Paid (20%)",
                        paidDeposit, ""),

                priceRow("Remaining Balance",
                        invoice.getRemainingAmount(),
                        invoice.isPaid()
                                ? "invoice-settled-row"
                                : "invoice-balance-row")
        );

        return createCard(
                picture, details, bill, createActions(invoice)
        );
    }

    // ================= SHARED INVOICE CARD =================

    private HBox createCard(
            StackPane picture,
            VBox details,
            VBox bill,
            VBox actions) {

        details.setPrefWidth(190);
        HBox.setHgrow(details, Priority.ALWAYS);

        bill.setPrefWidth(260);
        bill.getStyleClass().add("invoice-bill-summary");

        HBox.setHgrow(bill, Priority.ALWAYS);

        HBox card = new HBox(
                15, picture, details, bill, actions);

        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("invoice-card");

        return card;
    }

    // ================= INVOICE IMAGE =================

    private StackPane createPicture(
            String imagePath, String fallback) {

        StackPane picture = new StackPane();

        picture.setMinSize(125, 160);
        picture.setPrefSize(125, 160);
        picture.setMaxSize(125, 160);

        picture.getStyleClass().add("invoice-room-image");

        var url = getClass().getResource(imagePath);

        if (url != null) {

            ImageView image = new ImageView(
                    new Image(url.toExternalForm()));

            image.setFitWidth(125);
            image.setFitHeight(160);
            image.setPreserveRatio(false);

            picture.getChildren().add(image);

        } else {

            picture.getChildren().add(new Label(fallback));
        }

        return picture;
    }

    // ================= PAYMENT STATUS =================

    private VBox createActions(Invoice invoice) {

        boolean paid = invoice.isPaid();

        boolean cancelled =
                invoice instanceof EventInvoice eventInvoice
                        && eventInvoice.getEventBooking().getStatus()
                        == EventBookingStatus.CANCELLED;

        Label status = label(
                cancelled ? "CANCELLED" : paid ? "PAID" : "UNPAID",
                "invoice-status"
        );

        status.getStyleClass().add(
                paid ? "invoice-paid" : "invoice-unpaid"
        );

        VBox actions = new VBox(15, status);

        actions.setAlignment(Pos.CENTER);
        actions.setMinWidth(110);

        if (cancelled) {
            return actions;
        }

        if (paid) {

            actions.getChildren().add(
                    label("Fully Settled", "invoice-detail-value")
            );

        } else {

            Button payButton = new Button("Pay Invoice");

            payButton.getStyleClass().add("pay-invoice-button");

            payButton.setOnAction(e -> payInvoice(invoice));

            if (invoice instanceof EventInvoice eventInvoice
                    && eventInvoice.getEventBooking().getStatus()
                    != EventBookingStatus.CONFIRMED) {

                payButton.setDisable(true);
            }

            actions.getChildren().add(payButton);
        }

        return actions;
    }

    // ================= SERVICES =================

    private String serviceNames(RoomInvoice invoice) {

        ServiceOrder order = invoice.getServiceOrder();

        if (order == null || order.getItems().isEmpty()) {

            return "No additional services";
        }

        StringJoiner names = new StringJoiner(", ");

        for (var item : order.getItems()) {

            names.add(
                    item.getService().getServiceName()
                            + " x" + item.getQuantity()
            );
        }

        return names.toString();
    }

    // ================= PAYMENT =================

    private void payInvoice(Invoice invoice) {

        if (invoice.isPaid()) return;

        if (invoice instanceof EventInvoice eventInvoice
                && eventInvoice.getEventBooking().getStatus()
                != EventBookingStatus.CONFIRMED) {

            return;
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/guest/payment.fxml"));

            Node page = loader.load();

            BorderPane guestRoot = (BorderPane)
                    invoicesContainer.getScene().getRoot();

            Node invoicesPage = guestRoot.getCenter();

            Runnable returnToInvoices = () -> {

                guestRoot.setCenter(invoicesPage);
                loadInvoices();
            };

            PaymentController controller =
                    loader.getController();

            // Room Invoice Payment
            if (invoice instanceof RoomInvoice roomInvoice) {

                controller.setInvoiceData(
                        roomInvoice, returnToInvoices);

            }

            // Event Invoice Payment
            else if (invoice instanceof EventInvoice eventInvoice) {

                controller.setEventInvoiceData(
                        eventInvoice, returnToInvoices);

            } else {

                return;
            }

            controller.setOnPaymentSuccess(returnToInvoices);

            guestRoot.setCenter(page);

        } catch (Exception e) {

            e.printStackTrace();

            CustomAlert.error(
                    invoicesContainer.getScene().getWindow(),
                    "Payment Error",
                    "Could not open the payment page."
            );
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

                label(value, "invoice-detail-value")
        );
    }

    private HBox priceRow(
            String title, BigDecimal amount, String style) {

        Region spacer = new Region();

        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(8,

                label(title, "invoice-price-title"),

                spacer,

                label(money(amount), "invoice-price-value")
        );

        row.setAlignment(Pos.CENTER_LEFT);

        if (!style.isEmpty()) {

            row.getStyleClass().add(style);
        }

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
