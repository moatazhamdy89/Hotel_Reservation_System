package gui.controller.guest;

import com.hotel.manager.RoomManager;
import com.hotel.model.*;
import gui.navigation.SceneManager;
import gui.utils.CustomAlert;
import gui.utils.RoomCardHelper;
import gui.utils.SidebarHelper;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public class GuestMainController {

    @FXML private DatePicker checkInPicker, checkOutPicker;
    @FXML private ComboBox<String> roomTypeCombo;
    @FXML private ComboBox<Integer> guestsCombo;
    @FXML private Button searchButton;
    @FXML private VBox roomsContainer;
    @FXML private Label statusLabel, welcomeLabel;
    @FXML private BorderPane guestRoot;

    private Node bookingPage;
    private SceneManager sceneManager;
    private Guest currentGuest;
    private boolean reservationInProgress;

    private final RoomManager roomManager = new RoomManager();
    private List<Room> allRooms = new ArrayList<>();

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("9999999999.99");

    public void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setGuest(Guest guest) {
        currentGuest = guest;
        welcomeLabel.setText(guest == null ? "Welcome!" :
                "Welcome, " + guest.getFirstName()
                        + " " + guest.getLastName() + "!");
    }

    @FXML
    private void initialize() {
        bookingPage = guestRoot.getCenter();

        roomTypeCombo.getItems().addAll(
                "All Types", "Single", "Double", "Suite", "VIP");
        roomTypeCombo.setValue("All Types");

        for (int i = 1; i <= 20; i++)
            guestsCombo.getItems().add(i);

        guestsCombo.setValue(2);
        checkInPicker.setValue(LocalDate.now().plusDays(1));
        checkOutPicker.setValue(LocalDate.now().plusDays(2));

        highlightNavigation("Book a Room");
        loadRooms();
    }

    private void loadRooms() {
        statusLabel.setText("Loading rooms from database...");

        setBusy(true);
        try {
            allRooms = roomManager.findAllRooms();
            showAllRooms();
        } catch (Exception e) {
            statusLabel.setText("Operation failed.");
            showReservationError("Operation failed.", e);
        } finally {
            setBusy(false);
        }
    }

    @FXML
    private void showAllRooms() {
        roomTypeCombo.setValue("All Types");

        statusLabel.setText("Browsing " + allRooms.size()
                + " rooms. Availability is checked when you reserve.");

        displayRooms(allRooms);
    }

    private void displayRooms(List<Room> rooms) {
        roomsContainer.getChildren().clear();

        if (rooms.isEmpty()) {
            roomsContainer.getChildren().add(new Label("No rooms found."));
            return;
        }

        List<Room> shuffled = new ArrayList<>(rooms);
        Collections.shuffle(shuffled);

        for (Room room : shuffled) {
            roomsContainer.getChildren().add(RoomCardHelper.createRoomCard(
                    room, button -> reserveType(room, button)));
        }
    }

    private Class<? extends Room> typeClass(String type) {
        switch (type) {
            case "Single": return SingleRoom.class;
            case "Double": return DoubleRoom.class;
            case "Suite": return SuiteRoom.class;
            case "VIP": return VIPRoom.class;
            default: return null;
        }
    }

    private boolean validDates() {
        LocalDate in = checkInPicker.getValue();
        LocalDate out = checkOutPicker.getValue();

        if (in == null || out == null
                || in.isBefore(LocalDate.now()) || !out.isAfter(in)) {
            new Alert(Alert.AlertType.WARNING,
                    "Select valid check-in and check-out dates.")
                    .showAndWait();
            return false;
        }
        return true;
    }

    private Room findRoom(String type, LocalDate in,
                          LocalDate out, int guests) {
        RoomSearchFilter filter = new RoomSearchFilter(
                typeClass(type), null,
                BigDecimal.ZERO, MAX_PRICE, guests);

        return roomManager.findMatchingRoom(filter, in, out);
    }

    @FXML
    private void findMatches() {
        if (reservationInProgress || !validDates()) return;

        String selected = roomTypeCombo.getValue();
        int guests = guestsCombo.getValue();
        LocalDate in = checkInPicker.getValue();
        LocalDate out = checkOutPicker.getValue();

        statusLabel.setText("Checking availability...");

        setBusy(true);
        try {
            List<Room> matches = new ArrayList<>();

            String[] types;
            if ("All Types".equals(selected)) {
                types = new String[]{"Single", "Double", "Suite", "VIP"};
            } else {
                types = new String[]{selected};
            }

            for (String type : types) {
                Room match = findRoom(type, in, out, guests);
                if (match != null) matches.add(match);
            }


            statusLabel.setText(matches.size()
                    + " matching room type(s) available.");
            displayRooms(matches);
        } catch (Exception e) {
            statusLabel.setText("Operation failed.");
            showReservationError("Operation failed.", e);
        } finally {
            setBusy(false);
        }
    }

    private void reserveType(Room room, Button reserveButton) {
        if (reservationInProgress) return;

        String type = RoomCardHelper.typeName(room);
        roomTypeCombo.setValue(type);

        if (!validDates()) return;

        Integer guests = guestsCombo.getValue();

        if (guests == null || guests <= 0) {
            new Alert(Alert.AlertType.WARNING,
                    "Select the number of guests.").showAndWait();
            return;
        }

        LocalDate in = checkInPicker.getValue();
        LocalDate out = checkOutPicker.getValue();

        reserveButton.setText("Checking...");
        statusLabel.setText("Finding an available " + type + " room...");

        Room matched;
        setBusy(true);
        try {
            matched = findRoom(type, in, out, guests);
        } catch (Exception e) {
            statusLabel.setText("Operation failed.");
            showReservationError("Operation failed.", e);
            return;
        } finally {
            setBusy(false);
            reserveButton.setText("Reserve");
        }

        if (matched == null) {
            statusLabel.setText("No matching " + type + " room available.");
            new Alert(Alert.AlertType.INFORMATION,
                    "No " + type + " room is available.")
                    .showAndWait();
            return;
        }

        statusLabel.setText(type + " room available.");
        openReservationDetails(matched, in, out, guests);
    }

    private void openReservationDetails(Room matched, LocalDate in,
                                        LocalDate out, int guests) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/reservation-details.fxml"));

            Node page = loader.load();
            ReservationDetailsController controller = loader.getController();

            controller.setPaymentContext(
                    guestRoot, currentGuest, () -> showMyReservations());

            controller.setReservationData(
                    matched, in, out, guests, () -> showBooking());

            guestRoot.setCenter(page);
            highlightNavigation("Book a Room");

        } catch (ClassCastException e) {
            showReservationError(
                    "Invalid reservation controller type.", e);

        } catch (Exception e) {
            showReservationError(
                    "Could not open reservation details.", e);
        }
    }

    @FXML
    private void showBooking() {
        guestRoot.setCenter(bookingPage);
        highlightNavigation("Book a Room");
    }

    @FXML
    private void showMyReservations() {
        openPage("my-reservations", "My Reservations",
                (MyReservationsController controller) -> controller.setGuestData(currentGuest, () -> showBooking()));
    }

    @FXML
    private void showMyInvoices() {
        openPage("my-invoices", "My Invoices",
                (MyInvoicesController controller) -> controller.setGuestData(currentGuest));
    }

    @FXML
    private void showEventHalls() {
        openPage("event-halls", "Events",
                (EventHallController controller) -> controller.setPageContext(guestRoot, currentGuest));
    }

    @FXML
    private void showServices() {
        openPage("services", "Services",
                (ServicesController controller) -> controller.setGuest(currentGuest));
    }

    @FXML
    private void showReviews() {
        openPage("reviews", "Reviews",
                (ReviewsController controller) -> controller.setGuest(currentGuest));
    }

    @FXML
    private void showMyProfile() {
        openPage("my-profile", "My Profile",
                (MyProfileController controller) -> controller.setGuest(currentGuest));
    }

    private <T> void openPage(String file, String title,
                              PageSetup<T> setup) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/guest/" + file + ".fxml"));

            Node page = loader.load();

            setup.setup(loader.getController());

            guestRoot.setCenter(page);
            highlightNavigation(title);

        } catch (ClassCastException e) {
            showReservationError(
                    "Invalid controller type for " + title + ".", e);

        } catch (Exception e) {
            showReservationError(
                    "Could not open " + title + ".", e);
        }
    }

    private interface PageSetup<T> {
        void setup(T controller);
    }

    private void setBusy(boolean busy) {
        reservationInProgress = busy;
        searchButton.setDisable(busy);
        roomsContainer.setDisable(busy);
    }

    private void showReservationError(String message, Throwable error) {
        if (error != null) error.printStackTrace();

        CustomAlert.error(guestRoot.getScene().getWindow(),
                "Something Went Wrong", message);
    }


    @FXML
    private void logout() {
        boolean confirmed = CustomAlert.confirm(
                guestRoot.getScene().getWindow(),
                "Confirm Logout",
                "Are you sure you want to log out of your account?",
                "Logout");

        if (confirmed) {
            if (currentGuest != null) {
                currentGuest.logout();
            }

            sceneManager.logout();
            currentGuest = null;
        }
    }


    private void highlightNavigation(String selectedPage) {
        for (Node node : guestRoot.getLeft()
                .lookupAll(".elite-nav-button")) {

            if (node instanceof Button button) {
                boolean active = button.getText().equals(selectedPage);

                button.getStyleClass().remove("elite-nav-active");

                if (active) {
                    button.getStyleClass().add("elite-nav-active");
                }

                updateSidebarIcon(button, active);
            }
        }
    }

    private void updateSidebarIcon(Button button, boolean active) {
        String fileName;
        switch (button.getText()) {
            case "Book a Room":
                fileName = active ? "rooms-active.png" : "rooms1.png";
                break;
            case "My Reservations":
                fileName = active ? "reservations-active.png" : "reservations.png";
                break;
            case "My Invoices":
                fileName = active ? "invoices-active.png" : "invoices1.png";
                break;
            case "Services":
                fileName = active ? "services-active.png" : "services.png";
                break;
            case "Events":
                fileName = active ? "events-active.png" : "events.png";
                break;
            case "Reviews":
                fileName = active ? "reviews-active.png" : "reviews.png";
                break;
            case "My Profile":
                fileName = active ? "my-profile-active.png" : "my-profile.png";
                break;
            case "Logout":
                fileName = active ? "logout-active.png" : "logout.png";
                break;
            default: fileName = null;
        }

        if (fileName == null) return;

        SidebarHelper.updateIcon(button, "/images/icons/sidebar-icons/" + fileName);
    }
}
