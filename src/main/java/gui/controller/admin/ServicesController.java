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

    private final ServiceOrderManager manager = new ServiceOrderManager();

    @FXML private TextField serviceSearchField, orderSearchField;
    @FXML private Label serviceResultsLabel, orderResultsLabel;

    // Available Services
    @FXML private TableView<Service> servicesTable;
    @FXML private TableColumn<Service, String> serviceIdColumn, serviceNameColumn;
    @FXML private TableColumn<Service, String> priceColumn, dayColumn;
    @FXML private TableColumn<Service, String> startTimeColumn, statusColumn;

    // Service Details
    @FXML private Label serviceIdLabel, serviceNameLabel;
    @FXML private Label priceLabel, dayLabel, startTimeLabel;
    @FXML private Label statusLabel, descriptionLabel, serviceMessageLabel;

    // Service Orders
    @FXML private TableView<ServiceOrder> ordersTable;
    @FXML private TableColumn<ServiceOrder, String> orderIdColumn;
    @FXML private TableColumn<ServiceOrder, String> reservationIdColumn;
    @FXML private TableColumn<ServiceOrder, String> guestNameColumn;
    @FXML private TableColumn<ServiceOrder, String> orderTimeColumn;
    @FXML private TableColumn<ServiceOrder, String> totalAmountColumn;

    // Order Details
    @FXML private Label orderIdLabel, reservationIdLabel;
    @FXML private Label guestNameLabel, orderTimeLabel, totalAmountLabel;

    // Booked Services
    @FXML private TableView<ServiceOrderItem> itemsTable;
    @FXML private TableColumn<ServiceOrderItem, String> itemNameColumn;
    @FXML private TableColumn<ServiceOrderItem, String> itemDateColumn;
    @FXML private TableColumn<ServiceOrderItem, String> itemQuantityColumn;
    @FXML private TableColumn<ServiceOrderItem, String> itemTotalColumn;

    private FilteredList<Service> services;
    private FilteredList<ServiceOrder> orders;

    @FXML
    private void initialize() {
        setupServicesTable();
        setupOrdersTable();
        setupItemsTable();

        loadServices();
        loadOrders();

        servicesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> showServiceDetails(selected));

        ordersTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> showOrderDetails(selected));

        serviceSearchField.textProperty()
                .addListener((obs, old, value) -> filterServices());

        orderSearchField.textProperty()
                .addListener((obs, old, value) -> filterOrders());

        showServiceDetails(null);
        showOrderDetails(null);
    }

    // ==================== SERVICES ====================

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
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);

                setText(empty ?

                        null : item);
                setStyle("");

                if (!empty && item != null) {
                    if (item.equals("Available"))
                        setStyle("-fx-text-fill: #278050; -fx-font-weight: bold;");
                    else
                        setStyle("-fx-text-fill: #B94A48; -fx-font-weight: bold;");
                }
            }
        });
    }

    private void loadServices() {
        services = new FilteredList<>(
                FXCollections.observableArrayList(manager.findAvailableServices()));

        SortedList<Service> sorted = new SortedList<>(services);
        sorted.comparatorProperty().bind(servicesTable.comparatorProperty());

        servicesTable.setItems(sorted);
        serviceResultsLabel.setText(services.size() + " services found");
    }

    private void filterServices() {
        String search = serviceSearchField.getText()
                .trim().toLowerCase(Locale.ROOT);

        services.setPredicate(service ->
                matches(service.getServiceId(), search)
                        || matches(service.getServiceName(), search)
                        || matches(service.getServiceDay(), search));

        serviceResultsLabel.setText(services.size() + " services found");
    }

    @FXML
    private void clearServiceSearch() {
        serviceSearchField.clear();
        servicesTable.getSelectionModel().clearSelection();
    }

    private void showServiceDetails(Service service) {
        if (service == null) {
            serviceIdLabel.setText("—");
            serviceNameLabel.setText("—");
            priceLabel.setText("—");
            dayLabel.setText("—");
            startTimeLabel.setText("—");
            statusLabel.setText("—");
            descriptionLabel.setText("—");
            statusLabel.setStyle("");
            serviceMessageLabel.setText("Select a service.");
            return;
        }

        serviceIdLabel.setText(value(service.getServiceId()));
        serviceNameLabel.setText(value(service.getServiceName()));
        priceLabel.setText(value(service.getPrice()) + " EGP");
        dayLabel.setText(value(service.getServiceDay()));
        startTimeLabel.setText(value(service.getStartTime()));
        descriptionLabel.setText(value(service.getDescription()));

        statusLabel.setText(service.isAvailable()
                ? "Available" : "Unavailable");

        statusLabel.setStyle(service.isAvailable()
                ? "-fx-text-fill: #278050;"
                : "-fx-text-fill: #B94A48;");

        serviceMessageLabel.setText("");
    }

    // ==================== ORDERS ====================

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
        orders = new FilteredList<>(
                FXCollections.observableArrayList(manager.findAllOrders()));

        SortedList<ServiceOrder> sorted = new SortedList<>(orders);
        sorted.comparatorProperty().bind(ordersTable.comparatorProperty());

        ordersTable.setItems(sorted);
        orderResultsLabel.setText(orders.size() + " orders found");
    }

    private void filterOrders() {
        String search = orderSearchField.getText()
                .trim().toLowerCase(Locale.ROOT);

        orders.setPredicate(order ->
                matches(order.getOrderId(), search)
                        || matches(getReservationId(order), search)
                        || matches(getGuestName(order), search));

        orderResultsLabel.setText(orders.size() + " orders found");
    }

    @FXML
    private void clearOrderSearch() {

        orderSearchField.clear();
        ordersTable.getSelectionModel().clearSelection();
    }

    private void showOrderDetails(ServiceOrder order) {
        if (order == null) {
            orderIdLabel.setText("—");
            reservationIdLabel.setText("—");
            guestNameLabel.setText("—");
            orderTimeLabel.setText("—");
            totalAmountLabel.setText("—");

            itemsTable.setItems(FXCollections.observableArrayList());
            return;
        }

        orderIdLabel.setText(value(order.getOrderId()));
        reservationIdLabel.setText(getReservationId(order));
        guestNameLabel.setText(getGuestName(order));
        orderTimeLabel.setText(getOrderTime(order));
        totalAmountLabel.setText(calculateOrderTotal(order) + " EGP");

        itemsTable.setItems(
                FXCollections.observableArrayList(order.getItems()));
    }

    // ==================== BOOKED SERVICES ====================

    private void setupItemsTable() {
        itemNameColumn.setCellValueFactory(c ->
                text(c.getValue().getService().getServiceName()));

        itemDateColumn.setCellValueFactory(c ->
                text(c.getValue().getScheduledDate()));

        itemQuantityColumn.setCellValueFactory(c ->
                text(c.getValue().getQuantity()));

        itemTotalColumn.setCellValueFactory(c ->
                text(c.getValue().calculateTotal()));
    }

    // ==================== HELPERS ====================

    private String getReservationId(ServiceOrder order) {
        if (order.getReservation() == null)
            return "—";

        return value(order.getReservation().getReservationId());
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
        if (order.getOrderTime() == null)
            return "—";

        return order.getOrderTime().format(
                DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"));
    }

    private BigDecimal calculateOrderTotal(ServiceOrder order) {
        BigDecimal total = BigDecimal.ZERO;

        for (ServiceOrderItem item : order.getItems()) {
            total = total.add(item.calculateTotal());
        }

        return total;
    }

    private boolean matches(Object value, String search) {
        return value != null
                && value.toString().toLowerCase(Locale.ROOT).contains(search);
    }

    private String value(Object value) {
        return value == null ? "—" : value.toString();
    }

    private ReadOnlyStringWrapper text(Object value) {
        return new ReadOnlyStringWrapper(value(value));
    }
}