package gui.utils;

import com.hotel.model.*;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import java.util.Locale;

public class RoomCardHelper {
    public interface ReserveAction {
        void reserve(Button button);
    }

    public static HBox createRoomCard(Room room, ReserveAction onReserve) {
        String type = typeName(room);

        StackPane picture = new StackPane();
        picture.setMinSize(205, 145);
        picture.setPrefSize(205, 145);
        picture.setMaxSize(205, 145);
        picture.getStyleClass().add("room-image-placeholder");

        java.net.URL url = RoomCardHelper.class.getResource("/images/rooms/"
                + type.toLowerCase(Locale.ROOT) + ".jpg");

        if (url != null) {
            ImageView image = new ImageView(new Image(url.toExternalForm()));
            image.setFitWidth(205);
            image.setFitHeight(145);
            image.setPreserveRatio(false);
            picture.getChildren().add(image);
        } else {
            picture.getChildren().add(new Label(type + " Room"));
        }

        String description = room.getDescription();

        VBox info = new VBox(12,
                label(type + " Room", "room-title"),
                label(description == null || description.isBlank()
                                ? "No description available." : description,
                        "room-description"),
                label("Up to " + room.getMaxGuests()
                                + " guests | View: " + room.getViewType(),
                        "room-details"));

        HBox.setHgrow(info, Priority.ALWAYS);

        Label price = label(room.getBasePrice() == null
                        ? "Price unavailable"
                        : room.getBasePrice().toPlainString() + " EGP base / night",
                "room-price");

        Button reserve = new Button("Reserve");
        reserve.getStyleClass().add("reserve-button");
        reserve.setPrefSize(115, 38);
        reserve.setOnAction(e -> onReserve.reserve(reserve));

        VBox right = new VBox(20, price, reserve);
        right.setAlignment(Pos.CENTER_RIGHT);
        right.setPrefWidth(170);

        HBox card = new HBox(18, picture, info, right);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("guest-room-card");

        return card;
    }

    public static String typeName(Room room) {
        if (room instanceof SingleRoom) return "Single";
        if (room instanceof DoubleRoom) return "Double";
        if (room instanceof SuiteRoom) return "Suite";
        if (room instanceof VIPRoom) return "VIP";
        return "Unknown";
    }

    private static Label label(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }

}
