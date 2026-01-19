package narutoproject;

import javafx.scene.image.Image;

import java.io.InputStream;

public class Utils {

    public static Image loadImage(String name) {
        InputStream is = Utils.class.getResourceAsStream("/" + name);
        if (is == null) {
            throw new RuntimeException("Image not found: " + name);
        }
        return new Image(is);
    }

    public static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
