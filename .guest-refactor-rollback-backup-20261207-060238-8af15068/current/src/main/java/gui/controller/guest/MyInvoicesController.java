
package gui.controller.guest;
import com.hotel.manager.InvoiceManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import com.hotel.enums.EventBookingStatus;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import gui.controller.guest.components.InvoiceCardController;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import gui.utils.CustomAlert;
import java.time.LocalDate;
import java.util.*;
public class MyInvoicesController {
    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private ComboBox<String> statusCombo;
    @FXML private Button searchButton;
    @FXML private VBox invoicesContainer;
    @FXML private VBox loadingContainer, emptyContainer;
    @FXML private Label invoiceCountLabel;
    @FXML private Label emptyMessageLabel, errorLabel;
    private final InvoiceManager invoiceManager = new InvoiceManager();
    private Guest currentGuest;
    private List<Invoice> invoices = new ArrayList<>();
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
                    if (invoice instanceof RoomInvoice roomInvoice) {
                        Reservation reservation =
                                roomInvoice.getReservation();
                        if (reservation.getGuest().getUserID() == guestId
                                && reservation.getStatus()
                                == ReservationStatus.CHECKED_OUT) {
                            result.add(roomInvoice);
                        }
                    }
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
        String status = statusCombo.getValue();
        if ("Paid".equals(status)) return invoice.isPaid();
        if ("Unpaid".equals(status)) return !invoice.isPaid();
        return true;
    }

    private void displayInvoices() {
        invoicesContainer.getChildren().clear();
        for (Invoice invoice : invoices) {
            if (!matchesFilters(invoice))
                continue;
            if (invoice instanceof RoomInvoice roomInvoice) {
                invoicesContainer.getChildren().add(
                        createCard(roomInvoice)
                );
            } else if (invoice instanceof EventInvoice eventInvoice) {
                invoicesContainer.getChildren().add(
                        createCard(eventInvoice)
                );
            }
        }
        int count = invoicesContainer.getChildren().size();
        invoiceCountLabel.setText(
                count + " invoice(s) found");
        setVisible(emptyContainer, count == 0);
        emptyMessageLabel.setText(invoices.isEmpty()
                ? "Your invoices will appear here."
                : "No invoices match your selected filters.");
    }

    private Node createCard(Invoice invoice) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/components/invoice-card.fxml"));
            Node card = loader.load();
            InvoiceCardController controller = loader.getController();
            controller.setInvoice(invoice, this::payInvoice);
            return card;
        } catch (Exception e) {
            throw new IllegalStateException("Could not load invoice card.", e);
        }
    }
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
            if (invoice instanceof RoomInvoice roomInvoice) {
                controller.setInvoiceData(
                        roomInvoice, returnToInvoices);
            }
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

    private void setVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        setVisible(errorLabel, true);
    }
}
