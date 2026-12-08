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
            totalAmountLabel, remainingAmountLabel,
            paymentStatusLabel, paymentMethodLabel, messageLabel;

    @FXML private HBox paymentActions;
    @FXML private ComboBox<PaymentMethod> paymentMethodBox;
    @FXML private Button payButton;

    // ==================== INITIALIZATION ====================

    @FXML
    private void initialize() {
        setupTable();
        setupFilters();

        paymentMethodBox.getItems().addAll(PaymentMethod.values());
        paymentActions.setVisible(false);
        paymentActions.setManaged(false);

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        invoicesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldValue, newValue) -> showInvoiceDetails(newValue));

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

    // ==================== TABLE ====================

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

                if (empty || status == null) {
                    return;
                }

                setText(status);
                String color = status.equals("Paid") ? "#278050" : "#B68A35";
                setStyle("-fx-text-fill: " + color + ";-fx-font-weight: bold;");
            }
        });
    }

    // ==================== FILTERS ====================

    private void setupFilters() {
        typeFilter.getItems().addAll("All Types", "Room", "Event");
        typeFilter.setValue("All Types");

        statusFilter.getItems().addAll("All Statuses", "Paid", "Unpaid");
        statusFilter.setValue("All Statuses");
    }

    @FXML
    private void applyFilters() {
        String search = searchField.getText().trim();
        String type = typeFilter.getValue();
        String status = statusFilter.getValue();
        List<Invoice> results = new ArrayList<>();

        for (Invoice invoice : allInvoices) {
            String id = "#" + invoice.getInvoiceId();

            boolean matchesSearch = id.contains(search);

            boolean matchesType = type == null
                    || type.equals("All Types")
                    || type.equals(getInvoiceType(invoice));

            boolean matchesStatus = status == null
                    || status.equals("All Statuses")
                    || status.equals(getPaymentStatus(invoice));

            if (matchesSearch && matchesType && matchesStatus) {
                results.add(invoice);
            }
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

    // ==================== LOAD INVOICES ====================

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

    // ==================== INVOICE DETAILS ====================

    private void showInvoiceDetails(Invoice invoice) {
        payButton.setDisable(true);
        paymentMethodBox.setDisable(true);
        paymentMethodBox.setValue(null);

        if (invoice == null) {
            Label[] labels = {
                    invoiceIdLabel, guestNameLabel, bookingIdLabel,
                    totalAmountLabel, remainingAmountLabel,
                    paymentStatusLabel, paymentMethodLabel
            };

            for (Label label : labels) {
                label.setText("—");
            }

            messageLabel.setText("Select an invoice.");
            return;
        }

        invoiceIdLabel.setText("#" + invoice.getInvoiceId());
        guestNameLabel.setText(getGuestName(invoice));
        totalAmountLabel.setText(invoice.getTotalAmount() + " EGP");
        remainingAmountLabel.setText(invoice.getRemainingAmount() + " EGP");
        paymentStatusLabel.setText(getPaymentStatus(invoice));

        paymentMethodLabel.setText(invoice.getPaymentMethod() == null
                ? "—" : invoice.getPaymentMethod().toString());

        if (invoice instanceof RoomInvoice roomInvoice) {
            bookingIdLabel.setText("#" + roomInvoice.getReservation().getReservationId());
        } else if (invoice instanceof EventInvoice eventInvoice) {
            bookingIdLabel.setText("#" + eventInvoice.getEventBooking().getBookingId());
        } else {
            bookingIdLabel.setText("—");
        }

        if (!canPay()) {
            messageLabel.setText("");
            return;
        }

        if (invoice.isPaid()) {
            paymentMethodBox.setValue(invoice.getPaymentMethod());
            messageLabel.setText("This invoice is already paid.");
            return;
        }

        if (invoice instanceof EventInvoice eventInvoice
                && eventInvoice.getEventBooking().getStatus() != EventBookingStatus.CONFIRMED) {
            messageLabel.setText("Only confirmed event bookings can be paid.");
            return;
        }

        if (invoice instanceof RoomInvoice || invoice instanceof EventInvoice) {
            payButton.setDisable(false);
            paymentMethodBox.setDisable(false);
            messageLabel.setText("Select a payment method.");
        } else {
            messageLabel.setText("Unsupported invoice type.");
        }
    }

    // ==================== PAYMENT ====================

    @FXML
    private void handlePayment() {
        if (!canPay()) {
            showError("You are not allowed to make payments.");
            return;
        }

        Invoice selected = invoicesTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        PaymentMethod method = paymentMethodBox.getValue();

        if (method == null) {
            showError("Please select a payment method.");
            return;
        }

        try {
            Invoice invoice = invoiceManager.findInvoiceById(selected.getInvoiceId());

            if (!(invoice instanceof RoomInvoice) && !(invoice instanceof EventInvoice)) {
                showError("Invoice not found.");
                return;
            }

            if (invoice.isPaid()) {
                showError("Invoice already paid.");
                loadInvoices();
                return;
            }

            boolean confirmed = CustomAlert.confirm(
                    invoicesTable.getScene().getWindow(),
                    "Confirm Payment",
                    "Invoice ID: " + invoice.getInvoiceId()
                            + "\nType: " + getInvoiceType(invoice)
                            + "\nAmount: " + invoice.getRemainingAmount() + " EGP"
                            + "\nPayment Method: " + method,
                    "Pay Invoice"
            );

            if (!confirmed || !canPay()) {
                return;
            }

            invoiceManager.payInvoice(invoice.getInvoiceId(), method);
            loadInvoices();

            CustomAlert.success(
                    invoicesTable.getScene().getWindow(),
                    "Payment Successful",
                    "Invoice #" + invoice.getInvoiceId() + " paid successfully.",
                    "OK"
            );

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    // ==================== HELPERS ====================

    private String getInvoiceType(Invoice invoice) {
        if (invoice instanceof RoomInvoice) {
            return "Room";
        }

        if (invoice instanceof EventInvoice) {
            return "Event";
        }

        return "Unknown";
    }

    private String getGuestName(Invoice invoice) {
        Guest guest;

        if (invoice instanceof RoomInvoice roomInvoice) {
            guest = roomInvoice.getReservation().getGuest();
        } else if (invoice instanceof EventInvoice eventInvoice) {
            guest = eventInvoice.getEventBooking().getGuest();
        } else {
            return "—";
        }

        return guest.getFirstName() + " " + guest.getLastName();
    }

    private String getPaymentStatus(Invoice invoice) {
        return invoice.isPaid() ? "Paid" : "Unpaid";
    }

    private void showError(String message) {
        CustomAlert.error(
                invoicesTable.getScene() == null
                        ? null : invoicesTable.getScene().getWindow(),
                "Error",
                message == null ? "An error occurred." : message
        );
    }
}