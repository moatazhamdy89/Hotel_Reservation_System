package gui.controller.guest.components;

import com.hotel.model.Review;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import java.util.function.Consumer;

public class ReviewCardController {
    @FXML private Label rating, date, title, comment;
    private Review review;
    private Consumer<Review> onEdit;

    public void setReview(Review review, Consumer<Review> onEdit) {
        this.review = review;
        this.onEdit = onEdit;
        String stars = "";
        for (int i = 1; i <= 5; i++) stars += i <= review.getRating() ? "★" : "☆";
        rating.setText(stars);
        date.setText(String.valueOf(review.getDate()));
        title.setText("Reservation #" + review.getReservation().getReservationId());
        comment.setText(review.getComment() == null ? "No comment provided." : review.getComment());
    }

    @FXML private void edit() { onEdit.accept(review); }
}
