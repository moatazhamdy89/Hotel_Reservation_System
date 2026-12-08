package gui.controller.guest.components;

import com.hotel.model.Service;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.util.Locale;

public class ServiceCardController {
    @FXML private Label name, description, schedule, price;
    @FXML private ImageView serviceImage;
    private Runnable onBook;

    public void setService(Service service, Runnable onBook) {
        this.onBook = onBook;
        name.setText(service.getServiceName());
        description.setText(service.getDescription());
        schedule.setText(service.getServiceDay() + " | " + service.getStartTime());
        price.setText(service.getPrice() + " EGP / unit");
        String imageName = service.getServiceName().trim()
                .toLowerCase(Locale.ROOT).replace(" ", "_");
        var url = getClass().getResource("/images/services/" + imageName + ".jpg");
        if (url == null)
            url = getClass().getResource("/images/services/service_" + service.getServiceId() + ".jpg");
        if (url == null)
            url = getClass().getResource("/images/services/default.jpg");
        serviceImage.setImage(url == null ? null : new Image(url.toExternalForm()));
    }

    @FXML private void book() {
        onBook.run();
    }
}
