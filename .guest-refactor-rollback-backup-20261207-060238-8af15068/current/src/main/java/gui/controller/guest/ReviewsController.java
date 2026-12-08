
package gui.controller.guest;

import com.hotel.manager.ReservationManager;
import com.hotel.model.*;
import com.hotel.enums.ReservationStatus;
import gui.utils.CustomAlert;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import gui.controller.guest.components.ReviewCardController;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReviewsController {

    private Guest guest;
    private List<Review> reviews;
    private List<Reservation> stays;

    @FXML private ScrollPane page;
    @FXML private Label average, count, stars, status;
    @FXML private VBox distribution, cards, emptyReviews;
    @FXML private ProgressBar bar1, bar2, bar3, bar4, bar5;
    @FXML private Label votes1, votes2, votes3, votes4, votes5;
    @FXML private Button write;

    public void setGuest(Guest guest) {
        this.guest = guest;
        load();
    }

    private void load() {
        write.setDisable(true);
        cards.getChildren().setAll(emptyReviews);
        emptyReviews.setVisible(false);
        emptyReviews.setManaged(false);
        status.setText("Loading reviews...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                reviews = Review.findAllReviews();
                stays = new ReservationManager().findAllReservations();
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            showStatistics();
            showReviews();
        });

        task.setOnFailed(e -> status.setText("Could not load reviews."));

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void showStatistics() {
        int total = 0;
        int[] votes = new int[6];

        for (Review review : reviews) {
            total += review.getRating();
            votes[review.getRating()]++;
        }

        int n = reviews.size();
        double avg = n == 0 ? 0 : (double) total / n;

        average.setText(n == 0 ? "—" :
                String.format(Locale.US, "%.1f / 5", avg));

        count.setText(n + " hotel reviews");
        stars.setText(starText((int) Math.round(avg)));
        distribution.setVisible(true);
        distribution.setManaged(true);
        ProgressBar[] bars = {bar1, bar2, bar3, bar4, bar5};
        Label[] counts = {votes1, votes2, votes3, votes4, votes5};
        for (int i = 1; i <= 5; i++) {
            bars[i - 1].setProgress(n == 0 ? 0 : (double) votes[i] / n);
            counts[i - 1].setText(String.valueOf(votes[i]));
        }
    }
    private void showReviews() {
        List<Integer> reviewed = new ArrayList<>();
        List<Reservation> eligible = new ArrayList<>();

        for (Review review : reviews) {
            reviewed.add(review.getReservation().getReservationId());

            if (owns(review.getReservation()))
                cards.getChildren().add(createCard(review));
        }

        for (Reservation r : stays) {
            if (owns(r) && r.getStatus() == ReservationStatus.CHECKED_OUT
                    && !reviewed.contains(r.getReservationId())) {
                eligible.add(r);
            }
        }

        write.setDisable(eligible.isEmpty());
        write.setOnAction(e -> openEditor(eligible, null));

        status.setText(eligible.isEmpty()
                ? "Complete an unreviewed stay to write a review."
                : eligible.size() + " completed stays ready to review.");

        boolean empty = cards.getChildren().size() == 1;
        emptyReviews.setVisible(empty);
        emptyReviews.setManaged(empty);
    }

    private VBox createCard(Review review) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/fxml/guest/components/review-card.fxml"));
            VBox card = loader.load();
            ReviewCardController controller = loader.getController();
            controller.setReview(review, item -> openEditor(List.of(item.getReservation()), item));
            return card;
        } catch (Exception e) {
            throw new IllegalStateException("Could not load review card.", e);
        }
    }
    private void openEditor(List<Reservation> reservations, Review review) {
        FXMLLoader formLoader = new FXMLLoader(getClass().getResource(
                "/fxml/guest/components/review-form.fxml"));
        VBox form;
        try {
            form = formLoader.load();
        } catch (Exception e) {
            CustomAlert.error(page.getScene().getWindow(), "Error", "Could not open review form.");
            return;
        }
        ComboBox<String> reservation = (ComboBox<String>) formLoader.getNamespace().get("reservation");
        ComboBox<Integer> rating = (ComboBox<Integer>) formLoader.getNamespace().get("rating");
        TextArea comment = (TextArea) formLoader.getNamespace().get("comment");
        Button save = (Button) formLoader.getNamespace().get("save");
        for (Reservation r : reservations) {
            reservation.getItems().add("#" + r.getReservationId()
                    + " | " + r.getCheckInDate() + " - " + r.getCheckOutDate());
        }

        reservation.getSelectionModel().selectFirst();
        reservation.setDisable(review != null);

        rating.getItems().addAll(1, 2, 3, 4, 5);
        rating.setValue(review == null ? 5 : review.getRating());

        if (review != null && review.getComment() != null)
            comment.setText(review.getComment());

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(page.getScene().getWindow());
        dialog.setTitle(review == null ? "Write a Review" : "Edit Review");

        save.setText(review == null ? "Submit Review" : "Save Changes");
        save.setOnAction(e -> {
            int index = reservation.getSelectionModel().getSelectedIndex();

            if (index < 0)
                return;

            try {
                if (review == null)
                    Review.create(reservations.get(index), rating.getValue(), comment.getText());
                else
                    review.editReview(rating.getValue(), comment.getText());

                dialog.close();
                load();

                CustomAlert.success(page.getScene().getWindow(),
                        "Success", "Review saved successfully.", "OK");

            } catch (Exception ex) {
                CustomAlert.error(dialog.getDialogPane().getScene().getWindow(),
                        "Error", ex.getMessage());
            }
        });

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(
                getClass().getResource("/css/guest.css").toExternalForm());

        dialog.showAndWait();
    }

    private boolean owns(Reservation r) {
        return guest != null && r != null && r.getGuest() != null
                && r.getGuest().getUserID() == guest.getUserID();
    }

    private String starText(int n) {
        String result = "";

        for (int i = 1; i <= 5; i++)
            result += i <= n ? "★" : "☆";

        return result;
    }
}
