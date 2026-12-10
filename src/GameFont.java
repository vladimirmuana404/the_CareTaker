import java.awt.Font;

public final class GameFont {

    private static final Font BASE_FONT = loadBaseFont();

    private GameFont() {
    }

    public static Font get(int style, int size) {
        return BASE_FONT.deriveFont(style, (float) Math.max(1, size));
    }

    private static Font loadBaseFont() {
        Font font = AssetLoader.loadFont("fonts/VT323-Regular.ttf");
        if (font == null) {
            throw new IllegalStateException("The game font could not be loaded.");
        }
        return font;
    }
}
