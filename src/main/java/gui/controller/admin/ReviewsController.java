package gui.controller.admin;

import com.hotel.model.Review;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class ReviewsController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> ratingFilter;

    @FXML private TableView<Review> reviewsTable;

    @FXML private TableColumn<Review, String> guestNameColumn;
    @FXML private TableColumn<Review, Integer> ratingColumn;
    @FXML private TableColumn<Review, String> commentColumn;
    @FXML private TableColumn<Review, String> dateColumn;

    private final ObservableList<Review> reviews =
            FXCollections.observableArrayList();

    private FilteredList<Review> filteredReviews;

    @FXML
    public void initialize() {

        guestNameColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        getGuestName(data.getValue())
                ));

        ratingColumn.setCellValueFactory(data ->
                new SimpleIntegerProperty(
                        data.getValue().getRating()
                ).asObject());

        commentColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getComment()
                ));

        dateColumn.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().getDate().toString()
                ));

        ratingFilter.getItems().setAll(
                "All Ratings",
                "5 Stars",
                "4 Stars",
                "3 Stars",
                "2 Stars",
                "1 Star"
        );

        ratingFilter.setValue("All Ratings");

        filteredReviews = new FilteredList<>(reviews, r -> true);

        reviewsTable.setItems(filteredReviews);

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters()
        );

        ratingFilter.valueProperty().addListener(
                (obs, oldValue, newValue) -> applyFilters()
        );

        loadReviews();
    }

    private void loadReviews() {
        try {
            reviews.setAll(Review.findAllReviews());

        } catch (Exception e) {
            reviewsTable.setPlaceholder(
                    new Label("Failed to load reviews.")
            );

            e.printStackTrace();
        }
    }

    private String getGuestName(Review review) {

        return review.getReservation().getGuest().getFirstName()
                + " "
                + review.getReservation().getGuest().getLastName();
    }

    private void applyFilters() {

        String search = searchField.getText().trim().toLowerCase();

        String selectedRating = ratingFilter.getValue();

        filteredReviews.setPredicate(review -> {

            boolean matchesSearch = getGuestName(review)
                    .toLowerCase().contains(search);

            boolean matchesRating =
                    selectedRating == null
                            || selectedRating.equals("All Ratings")
                            || review.getRating() ==
                            Character.getNumericValue(selectedRating.charAt(0));

            return matchesSearch && matchesRating;
        });
    }
}