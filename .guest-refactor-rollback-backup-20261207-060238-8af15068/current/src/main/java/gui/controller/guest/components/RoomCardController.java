package gui.controller.guest.components;

import com.hotel.model.Room;
import gui.utils.RoomCardHelper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.util.Locale;
import java.util.function.Consumer;

public class RoomCardController {
    @FXML private Label roomTitle, description, details, price, imageFallback;
    @FXML private ImageView roomImage;
    @FXML private Button reserveButton;
    private Consumer<Button> onReserve;

    public void setRoom(Room room, Consumer<Button> onReserve) {
        this.onReserve = onReserve;
        String type = RoomCardHelper.typeName(room);
        roomTitle.setText(type + " Room");
        String text = room.getDescription();
        description.setText(text == null || text.isBlank() ? "No description available." : text);
        details.setText("Up to " + room.getMaxGuests() + " guests | View: " + room.getViewType());
        price.setText(room.getBasePrice() == null ? "Price unavailable"
                : room.getBasePrice().toPlainString() + " EGP base / night");
        var url = getClass().getResource("/images/rooms/" + type.toLowerCase(Locale.ROOT) + ".jpg");
        roomImage.setImage(url == null ? null : new Image(url.toExternalForm()));
        imageFallback.setText(type + " Room");
        imageFallback.setVisible(url == null);
        imageFallback.setManaged(url == null);
    }

    @FXML private void reserve() {
        onReserve.accept(reserveButton);
    }
}
