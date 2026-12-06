package gui.controller.admin;

import com.hotel.manager.ServiceOrderManager;
import com.hotel.model.Service;
import com.hotel.model.ServiceOrder;
import com.hotel.model.ServiceOrderItem;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ServicesController {

    @FXML private TextField serviceSearchField, orderSearchField;
    @FXML private Label serviceResultsLabel, orderResultsLabel;

    @FXML private TableView<Service> servicesTable;
    @FXML private TableView<ServiceOrder> ordersTable;

    @FXML private TableColumn<Service, String> serviceIdColumn;
    @FXML private TableColumn<Service, String> serviceNameColumn;
    @FXML private TableColumn<Service, String> priceColumn;
    @FXML private TableColumn<Service, String> dayColumn;
    @FXML private TableColumn<Service, String> startTimeColumn;
    @FXML private TableColumn<Service, String> statusColumn;

    @FXML private TableColumn<ServiceOrder, String> orderIdColumn;
    @FXML private TableColumn<ServiceOrder, String> reservationIdColumn;
    @FXML private TableColumn<ServiceOrder, String> guestNameColumn;
    @FXML private TableColumn<ServiceOrder, String> orderTimeColumn;
    @FXML private TableColumn<ServiceOrder, String> totalAmountColumn;

    @FXML private Label serviceIdLabel, serviceNameLabel;
    @FXML private Label statusLabel, dayLabel, startTimeLabel;
    @FXML private Label priceLabel, descriptionLabel, serviceMessageLabel;

    @FXML private Label orderIdLabel, reservationIdLabel;
    @FXML private Label guestNameLabel, orderTimeLabel;
    @FXML private Label totalAmountLabel, bookedServicesLabel;

    private final ServiceOrderManager manager = new ServiceOrderManager();

    private final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);

    @FXML
    private void initialize() {
        setupServicesTable();
        setupOrdersTable();

        servicesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, service) -> showServiceDetails(service));

        ordersTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, order) -> showOrderDetails(order));

        loadServices();
        loadOrders();
    }

    // ================= AVAILABLE SERVICES =================

    private void setupServicesTable() {
        serviceIdColumn.setCellValueFactory(c ->
                text(c.getValue().getServiceId()));

        serviceNameColumn.setCellValueFactory(c ->
                text(c.getValue().getServiceName()));

        priceColumn.setCellValueFactory(c ->
                text(c.getValue().getPrice()));

        dayColumn.setCellValueFactory(c ->
                text(c.getValue().getServiceDay()));

        startTimeColumn.setCellValueFactory(c ->
                text(c.getValue().getStartTime()));

        statusColumn.setCellValueFactory(c ->
                text(c.getValue().isAvailable() ? "Available" : "Unavailable"));

        statusColumn.setCellFactory(column -> new TableCell<>() {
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

    private void loadServices() {
        FilteredList<Service> services = new FilteredList<>(
                FXCollections.observableArrayList(
                        manager.findAvailableServices()));

        SortedList<Service> sorted = new SortedList<>(services);
        sorted.comparatorProperty().bind(servicesTable.comparatorProperty());
        servicesTable.setItems(sorted);

        serviceResultsLabel.setText(services.size() + " services found");

        serviceSearchField.textProperty().addListener((obs, old, value) -> {
            String search = value.trim().toLowerCase(Locale.ROOT);

            services.setPredicate(service ->
                    String.valueOf(service.getServiceId()).contains(search)
                            || matches(service.getServiceName(), search));

            serviceResultsLabel.setText(services.size() + " services found");
        });
    }

    private void showServiceDetails(Service service) {
        if (service == null) {
            serviceIdLabel.setText("—");
            serviceNameLabel.setText("—");
            statusLabel.setText("—");
            dayLabel.setText("—");
            startTimeLabel.setText("—");
            priceLabel.setText("—");
            descriptionLabel.setText("—");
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

    // ================= SERVICE ORDERS =================

    private void setupOrdersTable() {
        orderIdColumn.setCellValueFactory(c ->
                text(c.getValue().getOrderId()));

        reservationIdColumn.setCellValueFactory(c ->
                text(getReservationId(c.getValue())));

        guestNameColumn.setCellValueFactory(c ->
                text(getGuestName(c.getValue())));

        orderTimeColumn.setCellValueFactory(c ->
                text(getOrderTime(c.getValue())));

        totalAmountColumn.setCellValueFactory(c ->
                text(calculateOrderTotal(c.getValue())));
    }

    private void loadOrders() {
        FilteredList<ServiceOrder> orders = new FilteredList<>(
                FXCollections.observableArrayList(
                        manager.findAllOrders()));

        SortedList<ServiceOrder> sorted = new SortedList<>(orders);
        sorted.comparatorProperty().bind(ordersTable.comparatorProperty());
        ordersTable.setItems(sorted);

        orderResultsLabel.setText(orders.size() + " orders found");

        orderSearchField.textProperty().addListener((obs, old, value) -> {
            String search = value.trim().toLowerCase(Locale.ROOT);

            orders.setPredicate(order ->
                    String.valueOf(order.getOrderId()).contains(search)
                            || getReservationId(order).contains(search)
                            || matches(getGuestName(order), search));

            orderResultsLabel.setText(orders.size() + " orders found");
        });
    }

    private void showOrderDetails(ServiceOrder order) {
        if (order == null) {
            orderIdLabel.setText("—");
            reservationIdLabel.setText("—");
            guestNameLabel.setText("—");
            orderTimeLabel.setText("—");
            totalAmountLabel.setText("—");
            bookedServicesLabel.setText("—");
            return;
        }

        orderIdLabel.setText(String.valueOf(order.getOrderId()));
        reservationIdLabel.setText(getReservationId(order));
        guestNameLabel.setText(getGuestName(order));
        orderTimeLabel.setText(getOrderTime(order));
        totalAmountLabel.setText(calculateOrderTotal(order) + " EGP");

        StringBuilder services = new StringBuilder();

        for (ServiceOrderItem item : order.getItems()) {
            if (services.length() > 0) {
                services.append(", ");
            }

            services.append(item.getService().getServiceName())
                    .append(" × ")
                    .append(item.getQuantity());
        }

        bookedServicesLabel.setText(
                services.length() == 0 ? "—" : services.toString());
    }

    @FXML
    private void clearOrderSearch() {
        orderSearchField.clear();
        ordersTable.getSelectionModel().clearSelection();
    }

    // ================= HELPERS =================

    private String getReservationId(ServiceOrder order) {
        if (order.getReservation() == null) return "—";

        return String.valueOf(
                order.getReservation().getReservationId());
    }

    private String getGuestName(ServiceOrder order) {
        if (order.getReservation() == null
                || order.getReservation().getGuest() == null)
            return "—";

        return order.getReservation().getGuest().getFirstName()
                + " "
                + order.getReservation().getGuest().getLastName();
    }

    private String getOrderTime(ServiceOrder order) {
        return order.getOrderTime() == null ? "—"
                : order.getOrderTime().format(formatter);
    }

    private BigDecimal calculateOrderTotal(ServiceOrder order) {
        BigDecimal total = BigDecimal.ZERO;

        for (ServiceOrderItem item : order.getItems()) {
            total = total.add(item.calculateTotal());
        }

        return total;
    }

    private boolean matches(String value, String search) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(search);
    }

    private String display(Object value) {
        return value == null ? "—" : value.toString();
    }

    private ReadOnlyStringWrapper text(Object value) {
        return new ReadOnlyStringWrapper(display(value));
    }
}