package gui.controller.guest.components;

import com.hotel.enums.EventBookingStatus;
import com.hotel.model.*;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.function.Consumer;

public class InvoiceCardController {
    @FXML private Label invoiceId, bookingId, title, fallback, status, settled;
    @FXML private Label detailTitle1, detailTitle2, detailTitle3, detailTitle4;
    @FXML private Label detailValue1, detailValue2, detailValue3, detailValue4;
    @FXML private Label priceTitle1, priceTitle2, priceTitle3, priceTitle4, priceTitle5, priceTitle6;
    @FXML private Label priceValue1, priceValue2, priceValue3, priceValue4, priceValue5, priceValue6;
    @FXML private VBox detail4;
    @FXML private HBox row1, row2, row3, row4, row5, row6;
    @FXML private ImageView image;
    @FXML private Button pay;
    private Invoice invoice;
    private Consumer<Invoice> onPay;
    private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private final DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("hh:mm a");

    public void setInvoice(Invoice invoice, Consumer<Invoice> onPay) {
        this.invoice = invoice;
        this.onPay = onPay;
        invoiceId.setText("Invoice #" + invoice.getInvoiceId());
        if (invoice instanceof RoomInvoice room) showRoom(room);
        else if (invoice instanceof EventInvoice event) showEvent(event);
        boolean paid = invoice.isPaid();
        boolean cancelled = invoice instanceof EventInvoice event
                && event.getEventBooking().getStatus() == EventBookingStatus.CANCELLED;
        status.setText(cancelled ? "CANCELLED" : paid ? "PAID" : "UNPAID");
        status.getStyleClass().add(paid ? "invoice-paid" : "invoice-unpaid");
        visible(settled, paid && !cancelled);
        visible(pay, !paid && !cancelled);
        if (invoice instanceof EventInvoice event && event.getEventBooking().getStatus() != EventBookingStatus.CONFIRMED)
            pay.setDisable(true);
    }

    private void showRoom(RoomInvoice roomInvoice) {
        Reservation reservation = roomInvoice.getReservation();
        Room room = reservation.getRoom();
        String type = room.getClass().getSimpleName().replace("Room", "");
        picture("/images/rooms/" + type.toLowerCase(Locale.ROOT) + ".jpg", type + " Room");
        bookingId.setText("Reservation #" + reservation.getReservationId());
        title.setText(type + " Room - " + room.getRoomNumber());
        detail(detailTitle1, detailValue1, "Check-in", reservation.getCheckInDate().format(dateFormat));
        detail(detailTitle2, detailValue2, "Check-out", reservation.getCheckOutDate().format(dateFormat));
        detail(detailTitle3, detailValue3, "Duration", reservation.calculateNights() + " Night(s)");
        detail(detailTitle4, detailValue4, "Services", serviceNames(roomInvoice));
        price(row1, priceTitle1, priceValue1, "Accommodation", reservation.calculateAccommodationCost(), "");
        price(row2, priceTitle2, priceValue2, "Services", roomInvoice.calculateServicesCost(), "");
        price(row3, priceTitle3, priceValue3, "Loyalty Discount", roomInvoice.getDiscountAmount().negate(), "");
        price(row4, priceTitle4, priceValue4, "Total Bill", roomInvoice.getTotalAmount(), "invoice-total-row");
        price(row5, priceTitle5, priceValue5, "Deposit Paid", reservation.getDepositAmount(), "");
        price(row6, priceTitle6, priceValue6, "Remaining Balance", roomInvoice.getRemainingAmount(), balanceStyle());
    }

    private void showEvent(EventInvoice eventInvoice) {
        EventBooking booking = eventInvoice.getEventBooking();
        EventHall hall = booking.getHall();
        String path = "/images/events/hall_" + hall.getHallId() + ".jpg";
        if (getClass().getResource(path) == null) path = "/images/events/default.jpg";
        picture(path, hall.getHallName());
        bookingId.setText("Event Booking #" + booking.getBookingId());
        title.setText(hall.getHallName());
        detail(detailTitle1, detailValue1, "Event Date", booking.getStartDateTime().format(dateFormat));
        detail(detailTitle2, detailValue2, "Start Time", booking.getStartDateTime().format(timeFormat));
        detail(detailTitle3, detailValue3, "End Time", booking.getEndDateTime().format(timeFormat));
        visible(detail4, false);
        BigDecimal deposit = booking.isDepositPaid() ? booking.getDepositAmount() : BigDecimal.ZERO;
        price(row1, priceTitle1, priceValue1, "Total Event Price", eventInvoice.getTotalAmount(), "invoice-total-row");
        price(row2, priceTitle2, priceValue2, "Deposit Paid (20%)", deposit, "");
        price(row3, priceTitle3, priceValue3, "Remaining Balance", eventInvoice.getRemainingAmount(), balanceStyle());
        visible(row4, false); visible(row5, false); visible(row6, false);
    }

    private void picture(String path, String text) {
        var url = getClass().getResource(path);
        image.setImage(url == null ? null : new Image(url.toExternalForm()));
        fallback.setText(text);
        visible(fallback, url == null);
        visible(image, url != null);
    }

    private void detail(Label heading, Label value, String name, String text) {
        heading.setText(name); value.setText(text);
    }

    private void price(HBox row, Label heading, Label value, String name, BigDecimal amount, String style) {
        heading.setText(name); value.setText(money(amount));
        if (!style.isEmpty()) row.getStyleClass().add(style);
    }

    private String serviceNames(RoomInvoice roomInvoice) {
        ServiceOrder order = roomInvoice.getServiceOrder();
        if (order == null || order.getItems().isEmpty()) return "No additional services";
        StringJoiner names = new StringJoiner(", ");
        for (ServiceOrderItem item : order.getItems())
            names.add(item.getService().getServiceName() + " x" + item.getQuantity());
        return names.toString();
    }

    private String balanceStyle() { return invoice.isPaid() ? "invoice-settled-row" : "invoice-balance-row"; }
    private String money(BigDecimal amount) { return String.format("%,.2f EGP", amount == null ? BigDecimal.ZERO : amount); }
    private void visible(Node node, boolean value) { node.setVisible(value); node.setManaged(value); }
    @FXML private void pay() { onPay.accept(invoice); }
}
