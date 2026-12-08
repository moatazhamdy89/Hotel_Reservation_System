
package gui.controller.shared;

import com.hotel.enums.PaymentMethod;
import com.hotel.enums.EventBookingStatus;
import com.hotel.manager.InvoiceManager;
import com.hotel.model.*;
import gui.utils.CustomAlert;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import java.util.ArrayList;
import java.util.List;

public class InvoicesController {

    private final InvoiceManager invoiceManager = new InvoiceManager();
    private List<Invoice> allInvoices = new ArrayList<>();
    private User currentUser;

    @FXML private Label subtitleLabel, resultsLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter, statusFilter;
    @FXML private TableView<Invoice> invoicesTable;
    @FXML private TableColumn<Invoice, String> idColumn, typeColumn,
            guestColumn, totalColumn, remainingColumn, statusColumn;
    @FXML private Label invoiceIdLabel, guestNameLabel, bookingIdLabel,
            totalAmountLabel, remainingAmountLabel, paymentStatusLabel,
            paymentMethodLabel, messageLabel;
    @FXML private HBox paymentActions;
    @FXML private ComboBox<PaymentMethod> paymentMethodBox;
    @FXML private Button payButton;

    @FXML
    private void initialize() {
        setupTable();
        typeFilter.getItems().addAll("All Types", "Room", "Event");
        typeFilter.setValue("All Types");
        statusFilter.getItems().addAll("All Statuses", "Paid", "Unpaid");
        statusFilter.setValue("All Statuses");
        paymentMethodBox.getItems().addAll(PaymentMethod.values());
        paymentActions.setVisible(false);
        paymentActions.setManaged(false);

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        invoicesTable.getSelectionModel().selectedItemProperty()
                .addListener((o, a, b) -> showInvoiceDetails(b));

        showInvoiceDetails(null);
        loadInvoices();
    }

    public void setUser(User user) {
        currentUser = user;
        boolean allowed = canPay();
        paymentActions.setVisible(allowed);
        paymentActions.setManaged(allowed);
        subtitleLabel.setText(allowed
                ? "View hotel invoices and manage payments."
                : "View hotel invoices and payment records.");
        showInvoiceDetails(invoicesTable.getSelectionModel().getSelectedItem());
    }

    private boolean canPay() {
        return currentUser instanceof Receptionist && currentUser.isLoggedIn();
    }

    private void setupTable() {
        idColumn.setCellValueFactory(d -> new SimpleStringProperty("#" + d.getValue().getInvoiceId()));
        typeColumn.setCellValueFactory(d -> new SimpleStringProperty(getInvoiceType(d.getValue())));
        guestColumn.setCellValueFactory(d -> new SimpleStringProperty(getGuestName(d.getValue())));
        totalColumn.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTotalAmount().toString()));
        remainingColumn.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRemainingAmount().toString()));
        statusColumn.setCellValueFactory(d -> new SimpleStringProperty(getPaymentStatus(d.getValue())));

        statusColumn.setCellFactory(column -> new TableCell<Invoice, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                setText(null);
                setStyle("");
                if (empty || status == null) return;
                setText(status);
                setStyle("-fx-text-fill: " + (status.equals("Paid") ? "#278050" : "#B68A35")
                        + ";-fx-font-weight: bold;");
            }
        });
    }

    @FXML
    private void applyFilters() {
        String search = searchField.getText().trim();
        String type = typeFilter.getValue();
        String status = statusFilter.getValue();
        List<Invoice> results = new ArrayList<>();

        for (Invoice i : allInvoices) {
            if (("#" + i.getInvoiceId()).contains(search)
                    && (type == null || type.equals("All Types") || type.equals(getInvoiceType(i)))
                    && (status == null || status.equals("All Statuses") || status.equals(getPaymentStatus(i))))
                results.add(i);
        }

        invoicesTable.getSelectionModel().clearSelection();
        invoicesTable.setItems(FXCollections.observableArrayList(results));
        resultsLabel.setText(results.size() + " invoices found");
        showInvoiceDetails(null);
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        typeFilter.setValue("All Types");
        statusFilter.setValue("All Statuses");
        applyFilters();
    }

    private void loadInvoices() {
        try {
            allInvoices = invoiceManager.findAllInvoices();
            applyFilters();
        } catch (Exception e) {
            allInvoices = new ArrayList<>();
            invoicesTable.getSelectionModel().clearSelection();
            invoicesTable.getItems().clear();
            resultsLabel.setText("Unable to load invoices.");
            showInvoiceDetails(null);
            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    @FXML
    private void refresh() {
        loadInvoices();
    }

    private void showInvoiceDetails(Invoice i) {
        payButton.setDisable(true);
        paymentMethodBox.setDisable(true);
        paymentMethodBox.setValue(null);

        if (i == null) {
            Label[] labels = {invoiceIdLabel, guestNameLabel, bookingIdLabel,
                    totalAmountLabel, remainingAmountLabel, paymentStatusLabel, paymentMethodLabel};
            for (Label label : labels) label.setText("—");
            messageLabel.setText("Select an invoice.");
            return;
        }

        invoiceIdLabel.setText("#" + i.getInvoiceId());
        guestNameLabel.setText(getGuestName(i));
        bookingIdLabel.setText(getBookingId(i));
        totalAmountLabel.setText(i.getTotalAmount() + " EGP");
        remainingAmountLabel.setText(i.getRemainingAmount() + " EGP");
        paymentStatusLabel.setText(getPaymentStatus(i));
        paymentMethodLabel.setText(i.getPaymentMethod() == null ? "—" : i.getPaymentMethod().toString());

        if (!canPay()) {
            messageLabel.setText("");
        } else if (i.isPaid()) {
            paymentMethodBox.setValue(i.getPaymentMethod());
            messageLabel.setText("This invoice is already paid.");
        } else if (i instanceof EventInvoice
                && ((EventInvoice) i).getEventBooking().getStatus() != EventBookingStatus.CONFIRMED) {
            messageLabel.setText("Only confirmed event bookings can be paid.");
        } else if (i instanceof RoomInvoice || i instanceof EventInvoice) {
            payButton.setDisable(false);
            paymentMethodBox.setDisable(false);
            messageLabel.setText("Select a payment method.");
        } else {
            messageLabel.setText("Unsupported invoice type.");
        }
    }

    @FXML
    private void handlePayment() {
        if (!canPay()) {
            showError("You are not allowed to make payments.");
            return;
        }

        Invoice selected = invoicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        PaymentMethod method = paymentMethodBox.getValue();
        if (method == null) {
            showError("Please select a payment method.");
            return;
        }

        try {
            Invoice i = invoiceManager.findInvoiceById(selected.getInvoiceId());

            if (!(i instanceof RoomInvoice) && !(i instanceof EventInvoice)) {
                showError("Invoice not found.");
                return;
            }

            if (i.isPaid()) {
                showError("Invoice already paid.");
                loadInvoices();
                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    invoicesTable.getScene().getWindow(), "Confirm Payment",
                    "Invoice ID: " + i.getInvoiceId()
                            + "\nType: " + getInvoiceType(i)
                            + "\nAmount: " + i.getRemainingAmount() + " EGP"
                            + "\nPayment Method: " + method, "Pay Invoice");

            if (!confirmed || !canPay()) return;

            invoiceManager.payInvoice(i.getInvoiceId(), method);
            loadInvoices();

            CustomAlert.success(invoicesTable.getScene().getWindow(),
                    "Payment Successful",
                    "Invoice #" + i.getInvoiceId() + " paid successfully.", "OK");

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private String getInvoiceType(Invoice i) {
        return i instanceof RoomInvoice ? "Room"
                : i instanceof EventInvoice ? "Event" : "Unknown";
    }

    private String getBookingId(Invoice i) {
        if (i instanceof RoomInvoice)
            return "#" + ((RoomInvoice) i).getReservation().getReservationId();
        if (i instanceof EventInvoice)
            return "#" + ((EventInvoice) i).getEventBooking().getBookingId();
        return "—";
    }

    private String getGuestName(Invoice i) {
        Guest guest;
        if (i instanceof RoomInvoice)
            guest = ((RoomInvoice) i).getReservation().getGuest();
        else if (i instanceof EventInvoice)
            guest = ((EventInvoice) i).getEventBooking().getGuest();
        else return "—";

        return guest.getFirstName() + " " + guest.getLastName();
    }

    private String getPaymentStatus(Invoice i) {
        return i.isPaid() ? "Paid" : "Unpaid";
    }

    private void showError(String message) {
        CustomAlert.error(
                invoicesTable.getScene() == null ? null : invoicesTable.getScene().getWindow(),
                "Error", message == null ? "An error occurred." : message);
    }
}
