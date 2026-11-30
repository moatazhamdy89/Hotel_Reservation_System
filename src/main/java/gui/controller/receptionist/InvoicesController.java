
package gui.controller.receptionist;

import com.hotel.enums.PaymentMethod;
import com.hotel.manager.InvoiceManager;
import com.hotel.manager.DashboardManager;
import com.hotel.model.Invoice;
import com.hotel.model.RoomInvoice;
import com.hotel.model.EventInvoice;
import com.hotel.model.Guest;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import gui.util.HotelAlert;

import java.util.ArrayList;
import java.util.List;

public class InvoicesController {

    private final InvoiceManager invoiceManager =
            new InvoiceManager();

    private final DashboardManager dashboardManager =
            new DashboardManager();

    private List<Invoice> allInvoices = new ArrayList<>();

    @FXML private Label totalInvoicesCount;
    @FXML private Label unpaidInvoicesCount;
    @FXML private Label totalRevenueLabel;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter;
    @FXML private ComboBox<String> statusFilter;

    @FXML private Label resultsLabel;

    @FXML private TableView<Invoice> invoicesTable;

    @FXML private TableColumn<Invoice, String> idColumn;
    @FXML private TableColumn<Invoice, String> typeColumn;
    @FXML private TableColumn<Invoice, String> guestColumn;
    @FXML private TableColumn<Invoice, String> totalColumn;
    @FXML private TableColumn<Invoice, String> remainingColumn;
    @FXML private TableColumn<Invoice, String> statusColumn;

    @FXML private Label invoiceIdLabel;
    @FXML private Label guestNameLabel;
    @FXML private Label bookingIdLabel;
    @FXML private Label totalAmountLabel;
    @FXML private Label remainingAmountLabel;
    @FXML private Label paymentStatusLabel;

    @FXML private ComboBox<PaymentMethod> paymentMethodBox;

    @FXML private Button payButton;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {

        setupTable();
        setupFilters();

        paymentMethodBox.getItems().addAll(
                PaymentMethod.values());

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters());

        invoicesTable.getSelectionModel()
                .selectedItemProperty().addListener(
                        (obs, oldValue, newValue) ->
                                showInvoiceDetails(newValue));

        showInvoiceDetails(null);

        loadInvoices();
    }

    private void setupTable() {

        idColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        "#" + data.getValue().getInvoiceId()));

        typeColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getInvoiceType(data.getValue())));

        guestColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getGuestName(data.getValue())));

        totalColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getTotalAmount().toString()));

        remainingColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getRemainingAmount().toString()));

        statusColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getPaymentStatus(data.getValue())));

        statusColumn.setCellFactory(column ->
                new TableCell<Invoice, String>() {

                    @Override
                    protected void updateItem(
                            String status, boolean empty) {

                        super.updateItem(status, empty);

                        setText(null);
                        setStyle("");

                        if (empty || status == null) {
                            return;
                        }

                        setText(status);

                        if (status.equals("Paid")) {

                            setStyle("-fx-text-fill: #278050;"
                                    + "-fx-font-weight: bold;");

                        } else {

                            setStyle("-fx-text-fill: #B68A35;"
                                    + "-fx-font-weight: bold;");
                        }
                    }
                });
    }

    private void setupFilters() {

        typeFilter.getItems().addAll(
                "All Types",
                "Room",
                "Event"
        );

        typeFilter.setValue("All Types");

        statusFilter.getItems().addAll(
                "All Statuses",
                "Paid",
                "Unpaid"
        );

        statusFilter.setValue("All Statuses");
    }

    private void loadInvoices() {

        try {

            allInvoices = invoiceManager.findAllInvoices();

            totalInvoicesCount.setText(
                    String.valueOf(allInvoices.size()));

            unpaidInvoicesCount.setText(
                    String.valueOf(
                            dashboardManager.calculatePendingInvoicesCount()));

            totalRevenueLabel.setText(
                    dashboardManager.calculateTotalRevenue().toString());

            applyFilters();

        } catch (Exception e) {

            allInvoices = new ArrayList<>();

            invoicesTable.getSelectionModel().clearSelection();
            invoicesTable.getItems().clear();

            totalInvoicesCount.setText("—");
            unpaidInvoicesCount.setText("—");
            totalRevenueLabel.setText("—");

            resultsLabel.setText("Unable to load invoices.");

            showInvoiceDetails(null);

            showError(e.getMessage());
        }
    }

    @FXML
    private void applyFilters() {

        String search = searchField.getText().trim();

        String type = typeFilter.getValue();

        String status = statusFilter.getValue();

        List<Invoice> results = new ArrayList<>();

        for (Invoice invoice : allInvoices) {

            String id = "#" + invoice.getInvoiceId();

            if (!id.contains(search)) {
                continue;
            }

            if (type != null
                    && !type.equals("All Types")
                    && !type.equals(getInvoiceType(invoice))) {

                continue;
            }

            if (status != null
                    && !status.equals("All Statuses")
                    && !status.equals(getPaymentStatus(invoice))) {

                continue;
            }

            results.add(invoice);
        }

        invoicesTable.getSelectionModel().clearSelection();

        invoicesTable.setItems(
                FXCollections.observableArrayList(results));

        resultsLabel.setText(
                results.size() + " invoices found");

        showInvoiceDetails(null);
    }

    @FXML
    private void clearFilters() {

        searchField.clear();

        typeFilter.setValue("All Types");

        statusFilter.setValue("All Statuses");

        applyFilters();
    }

    @FXML
    private void refresh() {

        loadInvoices();
    }

    private void showInvoiceDetails(Invoice invoice) {

        payButton.setDisable(true);

        paymentMethodBox.setDisable(true);

        paymentMethodBox.setValue(null);

        if (invoice == null) {

            invoiceIdLabel.setText("—");
            guestNameLabel.setText("—");
            bookingIdLabel.setText("—");
            totalAmountLabel.setText("—");
            remainingAmountLabel.setText("—");
            paymentStatusLabel.setText("—");

            messageLabel.setText("Select an invoice.");

            return;
        }

        invoiceIdLabel.setText(
                "#" + invoice.getInvoiceId());

        guestNameLabel.setText(
                getGuestName(invoice));

        totalAmountLabel.setText(
                invoice.getTotalAmount() + " EGP");

        remainingAmountLabel.setText(
                invoice.getRemainingAmount() + " EGP");

        paymentStatusLabel.setText(
                getPaymentStatus(invoice));

        if (invoice instanceof RoomInvoice) {

            RoomInvoice roomInvoice = (RoomInvoice) invoice;

            bookingIdLabel.setText(
                    "#" + roomInvoice.getReservation()
                            .getReservationId());

        } else if (invoice instanceof EventInvoice) {

            EventInvoice eventInvoice = (EventInvoice) invoice;

            bookingIdLabel.setText(
                    "#" + eventInvoice.getEventBooking()
                            .getBookingId());

        } else {

            bookingIdLabel.setText("—");
        }

        if (invoice.isPaid()) {

            paymentMethodBox.setValue(
                    invoice.getPaymentMethod());

            messageLabel.setText(
                    "This invoice is already paid.");

        } else if (invoice instanceof RoomInvoice) {

            payButton.setDisable(false);

            paymentMethodBox.setDisable(false);

            messageLabel.setText(
                    "Select a payment method.");

        } else {

            messageLabel.setText(
                    "Only room invoices can be paid here.");
        }
    }


    @FXML
    private void handlePayment() {

        Invoice selected = invoicesTable
                .getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        PaymentMethod method = paymentMethodBox.getValue();

        if (method == null) {

            showError("Please select a payment method.");

            return;
        }

        try {

            Invoice invoice = invoiceManager.findInvoiceById(
                    selected.getInvoiceId());

            if (!(invoice instanceof RoomInvoice)) {

                showError("Room invoice not found.");

                return;
            }

            if (invoice.isPaid()) {

                showError("Invoice already paid.");

                loadInvoices();

                return;
            }

            boolean confirmed = HotelAlert.confirm(
                    "Confirm Payment",
                    "Invoice ID: " + invoice.getInvoiceId()
                            + "\nAmount: "
                            + invoice.getRemainingAmount()
                            + " EGP"
                            + "\nPayment Method: " + method
            );

            if (!confirmed) {
                return;
            }

            invoiceManager.payInvoice(
                    invoice.getInvoiceId(), method);

            loadInvoices();

            messageLabel.setText(
                    "Payment completed successfully.");

            HotelAlert.success(
                    "Payment Successful",
                    "Invoice #" + invoice.getInvoiceId()
                            + " paid successfully."
            );

        } catch (Exception e) {

            showError(e.getMessage());
        }
    }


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

        if (invoice instanceof RoomInvoice) {

            RoomInvoice roomInvoice = (RoomInvoice) invoice;

            guest = roomInvoice.getReservation().getGuest();

        } else if (invoice instanceof EventInvoice) {

            EventInvoice eventInvoice = (EventInvoice) invoice;

            guest = eventInvoice.getEventBooking().getGuest();

        } else {

            return "—";
        }

        return guest.getFirstName() + " " + guest.getLastName();
    }

    private String getPaymentStatus(Invoice invoice) {

        if (invoice.isPaid()) {
            return "Paid";
        }

        return "Unpaid";
    }

    private void showError(String message) {

        HotelAlert.error("Error", message);
    }
}
