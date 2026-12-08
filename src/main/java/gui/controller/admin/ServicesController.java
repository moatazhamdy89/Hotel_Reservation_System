package gui.controller.admin;

import com.hotel.manager.ServiceOrderManager;
import com.hotel.model.Service;
import com.hotel.model.ServiceOrder;
import com.hotel.model.ServiceOrderItem;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ServicesController {

    private final ServiceOrderManager manager = new ServiceOrderManager();

    private List<Service> allServices;
    private List<ServiceOrder> allOrders;

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    @FXML private TextField serviceSearchField, orderSearchField;
    @FXML private Label serviceResultsLabel, orderResultsLabel;

    @FXML private TableView<Service> servicesTable;
    @FXML private TableView<ServiceOrder> ordersTable;

    @FXML private TableColumn<Service, String> serviceIdColumn,
            serviceNameColumn, priceColumn, dayColumn,
            startTimeColumn, statusColumn;

    @FXML private TableColumn<ServiceOrder, String> orderIdColumn,
            reservationIdColumn, guestNameColumn,
            orderTimeColumn, totalAmountColumn;

    @FXML private Label serviceIdLabel, serviceNameLabel,
            statusLabel, dayLabel, startTimeLabel,
            priceLabel, descriptionLabel, serviceMessageLabel;

    @FXML private Label orderIdLabel, reservationIdLabel,
            guestNameLabel, orderTimeLabel,
            totalAmountLabel, bookedServicesLabel;

    @FXML
    private void initialize() {
        setupServicesTable();
        setupOrdersTable();

        servicesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, service) -> showServiceDetails(service));

        ordersTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, order) -> showOrderDetails(order));

        allServices = manager.findAvailableServices();
        allOrders = manager.findAllOrders();

        filterServices();
        filterOrders();

        serviceSearchField.textProperty().addListener(
                (obs, old, value) -> filterServices());

        orderSearchField.textProperty().addListener(
                (obs, old, value) -> filterOrders());
    }

    private void setupServicesTable() {
        serviceIdColumn.setCellValueFactory(c -> text(c.getValue().getServiceId()));
        serviceNameColumn.setCellValueFactory(c -> text(c.getValue().getServiceName()));
        priceColumn.setCellValueFactory(c -> text(c.getValue().getPrice()));
        dayColumn.setCellValueFactory(c -> text(c.getValue().getServiceDay()));
        startTimeColumn.setCellValueFactory(c -> text(c.getValue().getStartTime()));

        statusColumn.setCellValueFactory(c ->
                text(c.getValue().isAvailable() ? "Available" : "Unavailable"));

        statusColumn.setCellFactory(column -> new TableCell<Service, String>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);

                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    setStyle("-fx-font-weight: bold; -fx-text-fill: "
                            + ("Available".equals(status) ? "#278050;" : "#B94A48;"));
                }
            }
        });
    }

    private void filterServices() {
        String search = serviceSearchField.getText().trim().toLowerCase(Locale.ROOT);

        List<Service> filtered = new ArrayList<>();

        for (Service service : allServices) {
            if (String.valueOf(service.getServiceId()).contains(search)
                    || matches(service.getServiceName(), search))
                filtered.add(service);
        }

        servicesTable.getItems().setAll(filtered);
        servicesTable.sort();

        serviceResultsLabel.setText(filtered.size() + " services found");
    }

    private void showServiceDetails(Service service) {
        if (service == null) {
            resetLabels(serviceIdLabel, serviceNameLabel, statusLabel,
                    dayLabel, startTimeLabel, priceLabel, descriptionLabel);

            serviceMessageLabel.setText("Select a service.");
            return;
        }

        serviceIdLabel.setText(String.valueOf(service.getServiceId()));
        serviceNameLabel.setText(display(service.getServiceName()));
        statusLabel.setText(service.isAvailable() ? "Available" : "Unavailable");
        dayLabel.setText(display(service.getServiceDay()));
        startTimeLabel.setText(display(service.getStartTime()));
        priceLabel.setText(display(service.getPrice()) + " EGP");
        descriptionLabel.setText(display(service.getDescription()));
        serviceMessageLabel.setText("");
    }

    @FXML
    private void clearServiceSearch() {
        serviceSearchField.clear();
        servicesTable.getSelectionModel().clearSelection();
    }

    private void setupOrdersTable() {
        orderIdColumn.setCellValueFactory(c -> text(c.getValue().getOrderId()));
        reservationIdColumn.setCellValueFactory(c -> text(getReservationId(c.getValue())));
        guestNameColumn.setCellValueFactory(c -> text(getGuestName(c.getValue())));
        orderTimeColumn.setCellValueFactory(c -> text(getOrderTime(c.getValue())));
        totalAmountColumn.setCellValueFactory(c -> text(calculateOrderTotal(c.getValue())));
    }

    private void filterOrders() {
        String search = orderSearchField.getText().trim().toLowerCase(Locale.ROOT);

        List<ServiceOrder> filtered = new ArrayList<>();

        for (ServiceOrder order : allOrders) {
            if (String.valueOf(order.getOrderId()).contains(search)
                    || getReservationId(order).contains(search)
                    || matches(getGuestName(order), search))
                filtered.add(order);
        }

        ordersTable.getItems().setAll(filtered);
        ordersTable.sort();

        orderResultsLabel.setText(filtered.size() + " orders found");
    }

    private void showOrderDetails(ServiceOrder order) {
        if (order == null) {
            resetLabels(orderIdLabel, reservationIdLabel, guestNameLabel,
                    orderTimeLabel, totalAmountLabel, bookedServicesLabel);
            return;
        }

        orderIdLabel.setText(String.valueOf(order.getOrderId()));
        reservationIdLabel.setText(getReservationId(order));
        guestNameLabel.setText(getGuestName(order));
        orderTimeLabel.setText(getOrderTime(order));
        totalAmountLabel.setText(calculateOrderTotal(order) + " EGP");

        String services = "";

        for (ServiceOrderItem item : order.getItems()) {
            if (!services.isEmpty())
                services += ", ";

            services += item.getService().getServiceName()
                    + " × " + item.getQuantity();
        }

        bookedServicesLabel.setText(services.isEmpty() ? "—" : services);
    }

    @FXML
    private void clearOrderSearch() {
        orderSearchField.clear();
        ordersTable.getSelectionModel().clearSelection();
    }

    private String getReservationId(ServiceOrder order) {
        return order.getReservation() == null ? "—"
                : String.valueOf(order.getReservation().getReservationId());
    }

    private String getGuestName(ServiceOrder order) {
        if (order.getReservation() == null
                || order.getReservation().getGuest() == null)
            return "—";

        return order.getReservation().getGuest().getFirstName()
                + " " + order.getReservation().getGuest().getLastName();
    }

    private String getOrderTime(ServiceOrder order) {
        return order.getOrderTime() == null ? "—"
                : order.getOrderTime().format(formatter);
    }

    private BigDecimal calculateOrderTotal(ServiceOrder order) {
        BigDecimal total = BigDecimal.ZERO;

        for (ServiceOrderItem item : order.getItems())
            total = total.add(item.calculateTotal());

        return total;
    }

    private boolean matches(String value, String search) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(search);
    }

    private String display(Object value) {
        return value == null ? "—" : value.toString();
    }

    private ReadOnlyStringWrapper text(Object value) {
        return new ReadOnlyStringWrapper(display(value));
    }

    private void resetLabels(Label... labels) {
        for (Label label : labels)
            label.setText("—");
    }
}