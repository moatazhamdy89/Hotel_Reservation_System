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

    @FXML private TableColumn<Review, String> guestNameColumn,
            commentColumn, dateColumn;

    @FXML private TableColumn<Review, Integer> ratingColumn;

    private final ObservableList<Review> reviews =
            FXCollections.observableArrayList();

    private FilteredList<Review> filteredReviews;

    @FXML
    public void initialize() {
        guestNameColumn.setCellValueFactory(d ->
                new SimpleStringProperty(getGuestName(d.getValue())));

        ratingColumn.setCellValueFactory(d ->
                new SimpleIntegerProperty(d.getValue().getRating()).asObject());

        commentColumn.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getComment()));

        dateColumn.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getDate().toString()));

        ratingFilter.getItems().setAll(
                "All Ratings", "5 Stars", "4 Stars",
                "3 Stars", "2 Stars", "1 Star");

        ratingFilter.setValue("All Ratings");

        filteredReviews = new FilteredList<>(reviews, r -> true);
        reviewsTable.setItems(filteredReviews);

        searchField.textProperty().addListener(
                (obs, old, value) -> applyFilters());

        ratingFilter.valueProperty().addListener(
                (obs, old, value) -> applyFilters());

        loadReviews();
    }

    private void loadReviews() {
        try {
            reviews.setAll(Review.findAllReviews());

        } catch (Exception e) {
            reviewsTable.setPlaceholder(new Label("Failed to load reviews."));
            e.printStackTrace();
        }
    }

    private String getGuestName(Review review) {
        return review.getReservation().getGuest().getFirstName()
                + " " + review.getReservation().getGuest().getLastName();
    }

    private void applyFilters() {
        String search = searchField.getText().trim().toLowerCase();
        String rating = ratingFilter.getValue();

        filteredReviews.setPredicate(review -> {
            boolean matchesSearch =
                    getGuestName(review).toLowerCase().contains(search);

            boolean matchesRating = rating == null
                    || rating.equals("All Ratings")
                    || review.getRating() == Character.getNumericValue(rating.charAt(0));

            return matchesSearch && matchesRating;
        });
    }
}