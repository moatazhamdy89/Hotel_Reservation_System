import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class RollbackFxmlSmoke {
    public static void main(String[] args) throws Exception {
        Platform.startup(() -> {});
        CountDownLatch done = new CountDownLatch(1);
        AtomicInteger failures = new AtomicInteger();
        Platform.runLater(() -> {
            for (String name : new String[]{"my-profile", "services", "reviews", "event-halls", "event-booking", "payment", "my-invoices", "my-reservations", "reservation-details"}) {
                try {
                    Parent root = new FXMLLoader(RollbackFxmlSmoke.class.getResource("/fxml/guest/" + name + ".fxml")).load();
                    new Scene(root, 1000, 750).getRoot().applyCss();
                    System.out.println("OK " + name);
                } catch (Exception e) {
                    failures.incrementAndGet();
                    System.err.println("FAIL " + name);
                    e.printStackTrace();
                }
            }
            done.countDown();
        });
        done.await();
        Platform.exit();
        if (failures.get() != 0) System.exit(1);
    }
}