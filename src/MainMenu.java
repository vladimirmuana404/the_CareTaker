import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.AlphaComposite;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

// The main menu, character selection, settings and credits screens.
public class MainMenu {

    // The menu screens.
    private static final int MAIN = 0;
    private static final int SETTINGS = 1;
    private static final int CREDITS = 2;
    private static final int GENDER = 3;

    private int screen = MAIN;
    private int selected = 0;      // which item the arrow is on
    private int hovered = -1;
    private boolean creditsBackHovered;

    // DATA STRUCTURE: arrays of text, one entry per menu item.
    private String[] mainItems = { "NEW GAME", "LOAD GAME", "SETTINGS", "CREDITS", "QUIT" };
    private String[] genderItems = { "MALE", "FEMALE", "BACK" };

    // ---- SETTINGS (add more here later) ----
    private boolean darknessOn = true;
    private String notice = "";

    // ---- CREDITS: write your own names here ----
    private String[] creditLines = {
        "THE CARETAKER: NO ROOM TO ESCAPE",
        "",
        "Made by:\n",
        "Queen Eurikha Comitan\n", 
        "Jhea Athena Domine\n",
        "Vladimir Muana\n",
        "Art and code: made for this school project",
        "",
    };

    // ASSET LINK: assets/images/menu/menu_bg.png and title.png
    private Image background;
    private Image title;
    private Image malePreview;
    private Image femalePreview;
    private BufferedImage glowMask;
    private BufferedImage glowLayer;
    private BufferedImage backgroundLayer;
    private BufferedImage vignetteLayer;
    private int cachedLayerWidth = -1;
    private int cachedLayerHeight = -1;
    private int glowLayerPulseLevel = -1;

    public MainMenu() {
        background = AssetLoader.load("images/menu/menu_bg.png");
        title = AssetLoader.load("images/menu/title.png");
        malePreview = AssetLoader.load("images/player/male/player_down.png");
        femalePreview = AssetLoader.load("images/player/female/player_down.png");
        glowMask = createGlowMask(background);
    }

    public boolean isDarknessOn() { return darknessOn; }

    // Go back to the first screen (used when returning from the game).
    public void reset() {
        screen = MAIN;
        selected = 0;
        notice = "";
        clearHover();
    }

    public void showNotice(String text) {
        notice = text;
    }

    public boolean updateMousePosition(int x, int y, int w, int h) {
        int previousHovered = hovered;
        int previousSelected = selected;
        boolean previousCreditsBackHovered = creditsBackHovered;
        if (screen == CREDITS) {
            hovered = -1;
            creditsBackHovered = isCreditsBackAt(x, y);
        } else {
            creditsBackHovered = false;
            hovered = findItemAt(x, y, getVisibleItems(), w, h);
            if (hovered >= 0) {
                selected = hovered;
            }
        }
        return previousHovered != hovered || previousSelected != selected
                || previousCreditsBackHovered != creditsBackHovered;
    }

    public boolean isMouseOverButton() {
        return hovered >= 0 || creditsBackHovered;
    }

    public int getHoveredButtonId() {
        return hovered >= 0 ? hovered : creditsBackHovered ? -2 : -1;
    }

    public String handleMouseClick(int x, int y, int w, int h) {
        if (screen == CREDITS) {
            if (isCreditsBackAt(x, y)) {
                goBackToMain(3);
            }
            return "";
        }

        int clickedItem = findItemAt(x, y, getVisibleItems(), w, h);
        if (clickedItem < 0) {
            return "";
        }
        selected = clickedItem;
        return activateSelection();
    }

    // Reads the keys. Returns an action when the player confirms a menu item.
    public String update(KeyHandler keys) {
        String action = "";
        if (screen == MAIN) {
            action = updateMain(keys);
        } else if (screen == GENDER) {
            action = updateGender(keys);
        } else if (screen == SETTINGS) {
            updateSettings(keys);
        } else {
            updateCredits(keys);
        }

        // Use up the one-time key presses so they don't leak into the game.
        keys.menuUp = false;
        keys.menuDown = false;
        keys.confirmPressed = false;
        keys.backPressed = false;
        keys.interactPressed = false;
        return action;
    }

    // Moves the arrow up or down, wrapping around at the ends.
    private void moveSelection(KeyHandler keys, int count) {
        if (keys.menuUp) {
            selected = (selected + count - 1) % count;
        }
        if (keys.menuDown) {
            selected = (selected + 1) % count;
        }
    }

    private String updateMain(KeyHandler keys) {
        moveSelection(keys, mainItems.length);
        return keys.confirmPressed ? activateSelection() : "";
    }

    private String updateGender(KeyHandler keys) {
        moveSelection(keys, genderItems.length);
        if (keys.backPressed) {
            goBackToMain(0);
        } else if (keys.confirmPressed) {
            return activateSelection();
        }
        return "";
    }

    private void updateSettings(KeyHandler keys) {
        moveSelection(keys, 2);
        if (keys.confirmPressed) {
            activateSelection();
        }
        if (keys.backPressed) {
            goBackToMain(2);
        }
    }

    private void updateCredits(KeyHandler keys) {
        if (keys.confirmPressed || keys.backPressed) {
            goBackToMain(3);
        }
    }

    private void goBackToMain(int itemToSelect) {
        screen = MAIN;
        selected = itemToSelect;
        clearHover();
    }

    private String activateSelection() {
        if (screen == MAIN) {
            if (selected == 0) {
                screen = GENDER;
                selected = 0;
                clearHover();
            } else if (selected == 1) {
                return "load";
            } else if (selected == 2) {
                screen = SETTINGS;
                selected = 0;
                clearHover();
            } else if (selected == 3) {
                screen = CREDITS;
                selected = 0;
                clearHover();
            } else {
                return "quit";
            }
        } else if (screen == GENDER) {
            if (selected == 0) {
                return "new_game_male";
            } else if (selected == 1) {
                return "new_game_female";
            }
            goBackToMain(0);
        } else if (screen == SETTINGS) {
            if (selected == 0) {
                darknessOn = !darknessOn;
            } else {
                goBackToMain(2);
            }
        } else {
            goBackToMain(3);
        }
        return "";
    }

    private void clearHover() {
        hovered = -1;
        creditsBackHovered = false;
    }

    private String[] getVisibleItems() {
        if (screen == MAIN) {
            return mainItems;
        }
        if (screen == GENDER) {
            return genderItems;
        }
        if (screen == SETTINGS) {
            return getSettingsItems();
        }
        return new String[0];
    }

    private int findItemAt(int x, int y, String[] labels, int w, int h) {
        int centerX = Math.round(w * (535f / 768));
        centerX = Math.max(135, Math.min(w - 135, centerX));
        int spacing = Math.min(58, Math.max(36, (h - 340) / Math.max(1, labels.length - 1)));
        int left = centerX - 135;
        for (int i = 0; i < labels.length; i++) {
            int centerY = Math.round(h * (280f / 576)) + i * spacing;
            if (x >= left && x < left + 270 && y >= centerY - 23 && y < centerY + 23) {
                return i;
            }
        }
        return -1;
    }

    private boolean isCreditsBackAt(int x, int y) {
        int baseline = 320 + creditLines.length * 26 + 20;
        return x >= 380 && x <= 580 && y >= baseline - 22 && y <= baseline + 4;
    }

    private String[] getSettingsItems() {
        String state = darknessOn ? "ON" : "OFF";
        return new String[] { "DARKNESS: " + state, "BACK" };
    }

    // ---------------------------------------------------------------- drawing

    public void draw(Graphics2D g, int w, int h) {
        prepareBackgroundLayers(w, h);
        g.drawImage(backgroundLayer, 0, 0, null);
        drawGlow(g, w, h);
        g.drawImage(vignetteLayer, 0, 0, null);
        if (screen == MAIN) {
            drawTitle(g, w, h);   // 4. THE CARETAKER
        } else if (screen == GENDER) {
            g.setFont(new Font("Monospaced", Font.BOLD, 24));
            g.setColor(new Color(235, 220, 220));
            drawCentered(g, "CHOOSE YOUR CHARACTER", Math.round(w * (535f / 768)),
                    Math.round(h * (241f / 576)));
        }

        // 5. the list on the right
        if (screen == MAIN) {
            drawItems(g, mainItems, w, h);
        } else if (screen == GENDER) {
            drawItems(g, genderItems, w, h);
            drawGenderPreviews(g, w, h);
        } else if (screen == SETTINGS) {
            drawItems(g, getSettingsItems(), w, h);
        } else {
            drawCredits(g);
        }

        // 6. red corner decorations and the hint at the bottom
        drawCorner(g, 12, 12, 1, 1);
        drawCorner(g, w - 12, 12, -1, 1);
        drawCorner(g, 12, h - 12, 1, -1);
        drawCorner(g, w - 12, h - 12, -1, -1);

        g.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g.setColor(new Color(150, 150, 160));
        drawCentered(g, "MOUSE: HOVER + CLICK   W/S: CHOOSE   ENTER: SELECT   ESC: BACK",
                w / 2 + 130, h - 22);
        if (!notice.isEmpty()) {
            g.setColor(new Color(255, 170, 120));
            drawCentered(g, notice, w / 2 + 130, h - 44);
        }
    }

    private void prepareBackgroundLayers(int w, int h) {
        if (backgroundLayer != null && cachedLayerWidth == w && cachedLayerHeight == h) {
            return;
        }

        cachedLayerWidth = w;
        cachedLayerHeight = h;
        backgroundLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D backgroundGraphics = backgroundLayer.createGraphics();
        backgroundGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        backgroundGraphics.setColor(new Color(8, 5, 8));
        backgroundGraphics.fillRect(0, 0, w, h);
        if (background != null) {
            backgroundGraphics.drawImage(background, 0, 0, w, h, null);
        } else {
            drawPlaceholderBackground(backgroundGraphics);
        }
        backgroundGraphics.dispose();

        vignetteLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D vignetteGraphics = vignetteLayer.createGraphics();
        drawVignette(vignetteGraphics, w, h);
        vignetteGraphics.dispose();
        glowLayerPulseLevel = -1;
    }

    // The red light from the doorway slowly gets brighter and darker.
    private void drawGlow(Graphics2D g, int w, int h) {
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 450.0);
        if (glowLayer == null || glowLayer.getWidth() != w || glowLayer.getHeight() != h) {
            glowLayer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            glowLayerPulseLevel = -1;
        }
        int pulseLevel = (int) Math.round(pulse * 16);
        if (pulseLevel != glowLayerPulseLevel) {
            float cachedPulse = pulseLevel / 16f;
            int alpha = 35 + (int) (cachedPulse * 160);
            Point2D door = new Point2D.Float(w * (150f / 768), h * (324f / 576));
            float[] fractions = { 0f, 1f };
            Color[] colors = { new Color(255, 40, 50, alpha), new Color(255, 40, 50, 0) };
            RadialGradientPaint glow = new RadialGradientPaint(door,
                    (250f + cachedPulse * 90f) * Math.min(w / 768f, h / 576f),
                    fractions, colors);
            Graphics2D layerGraphics = glowLayer.createGraphics();
            layerGraphics.setComposite(AlphaComposite.Clear);
            layerGraphics.fillRect(0, 0, w, h);
            layerGraphics.setComposite(AlphaComposite.SrcOver);
            layerGraphics.setPaint(glow);
            layerGraphics.fillRect(0, 0, w, h);
            if (glowMask != null) {
                layerGraphics.setComposite(AlphaComposite.DstIn);
                layerGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                layerGraphics.drawImage(glowMask, 0, 0, w, h, null);
            }
            layerGraphics.dispose();
            glowLayerPulseLevel = pulseLevel;
        }
        g.drawImage(glowLayer, 0, 0, null);
    }

    private BufferedImage createGlowMask(Image image) {
        if (image == null || image.getWidth(null) <= 0 || image.getHeight(null) <= 0) {
            return null;
        }

        int width = image.getWidth(null);
        int height = image.getHeight(null);
        BufferedImage pixelsImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D imageGraphics = pixelsImage.createGraphics();
        imageGraphics.drawImage(image, 0, 0, null);
        imageGraphics.dispose();

        int[] pixels = pixelsImage.getRGB(0, 0, width, height, null, 0, width);
        for (int i = 0; i < pixels.length; i++) {
            int red = (pixels[i] >>> 16) & 0xff;
            int green = (pixels[i] >>> 8) & 0xff;
            int blue = pixels[i] & 0xff;
            int brightness = (red * 299 + green * 587 + blue * 114) / 1000;
            int maskAlpha = Math.max(0, Math.min(255, (brightness - 10) * 6));
            pixels[i] = (maskAlpha << 24) | 0x00ffffff;
        }

        BufferedImage mask = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        mask.setRGB(0, 0, width, height, pixels, 0, width);
        return mask;
    }

    private void drawVignette(Graphics2D g, int w, int h) {
        Point2D center = new Point2D.Float(w * 0.4f, h * 0.5f);
        float[] fractions = { 0f, 0.55f, 1f };
        Color[] colors = { new Color(0, 0, 0, 0), new Color(0, 0, 0, 0), new Color(0, 0, 0, 200) };
        g.setPaint(new RadialGradientPaint(center, Math.max(w, h) * 0.75f, fractions, colors));
        g.fillRect(0, 0, w, h);
    }

    private void drawTitle(Graphics2D g, int w, int h) {
        int centerX = Math.round(w * (535f / 768));
        centerX = Math.max(16, Math.min(w - 16, centerX));
        int maxWidth = Math.min(340, 2 * Math.min(centerX - 16, w - 16 - centerX));
        int bottom = Math.round(h * (241f / 576));
        int maxHeight = Math.min(220, bottom - 20);
        if (maxWidth <= 0 || maxHeight <= 0) {
            return;
        }

        if (title != null && title.getWidth(null) > 0 && title.getHeight(null) > 0) {
            int picW = title.getWidth(null);
            int picH = title.getHeight(null);
            double scale = Math.min((double) maxWidth / picW, (double) maxHeight / picH);
            int titleWidth = (int) (picW * scale);
            int titleHeight = (int) (picH * scale);

            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(title, centerX - titleWidth / 2, bottom - titleHeight,
                    titleWidth, titleHeight, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        } else {
            g.setColor(new Color(220, 44, 52));
            int titleFontSize = 44;
            Font titleFont = new Font("Serif", Font.BOLD | Font.ITALIC, titleFontSize);
            Font subtitleFont = new Font("Serif", Font.BOLD | Font.ITALIC, 26);
            FontMetrics titleMetrics = g.getFontMetrics(titleFont);
            FontMetrics subtitleMetrics = g.getFontMetrics(subtitleFont);
            while (titleFontSize > 1
                    && (titleMetrics.stringWidth("CARETAKER") > maxWidth
                            || titleMetrics.getHeight() + subtitleMetrics.getHeight() + 6 > maxHeight)) {
                titleFontSize--;
                titleFont = new Font("Serif", Font.BOLD | Font.ITALIC, titleFontSize);
                subtitleFont = new Font("Serif", Font.BOLD | Font.ITALIC, Math.max(1, titleFontSize * 26 / 44));
                titleMetrics = g.getFontMetrics(titleFont);
                subtitleMetrics = g.getFontMetrics(subtitleFont);
            }
            if (titleMetrics.stringWidth("CARETAKER") > maxWidth
                    || titleMetrics.getHeight() + subtitleMetrics.getHeight() + 6 > maxHeight) {
                return;
            }
            g.setFont(titleFont);
            g.drawString("CARETAKER", centerX - titleMetrics.stringWidth("CARETAKER") / 2, bottom - 4);
            g.setFont(subtitleFont);
            drawCentered(g, "THE", centerX, bottom - titleMetrics.getHeight() - 6);
        }
    }

    // Draws the list of choices. The selected one gets a red box and an arrow.
    private void drawItems(Graphics2D g, String[] labels, int w, int h) {
        g.setFont(new Font("Monospaced", Font.BOLD, 26));
        int centerX = Math.round(w * (535f / 768));
        centerX = Math.max(135, Math.min(w - 135, centerX));
        int spacing = Math.min(58, Math.max(36, (h - 340) / Math.max(1, labels.length - 1)));
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0);
        for (int i = 0; i < labels.length; i++) {
            boolean isHovered = i == hovered;
            int centerY = Math.round(h * (280f / 576)) + i * spacing;
            if (isHovered) {
                centerY += (int) Math.round(Math.sin(System.currentTimeMillis() / 140.0) * 2);
            }
            int left = centerX - 135;
            if (i == selected) {
                g.setColor(new Color(40, 8, 12, isHovered ? 230 : 210));
                g.fillRect(left, centerY - 23, 270, 46);
                if (isHovered) {
                    g.setColor(new Color(255, 40, 50, 90 + (int) (pulse * 100)));
                    g.drawRect(left - 3, centerY - 26, 276, 52);
                }
                g.setColor(new Color(230, 50, 60));
                for (int t = 0; t < 3; t++) {                       // 3 pixel thick border
                    g.drawRect(left + t, centerY - 23 + t, 270 - 2 * t, 46 - 2 * t);
                }
                int arrowOffset = isHovered ? 2 + (int) (pulse * 3) : 0;
                int[] xs = { left + 22 + arrowOffset, left + 22 + arrowOffset,
                        left + 38 + arrowOffset };
                int[] ys = { centerY - 9, centerY + 9, centerY };
                g.fillPolygon(xs, ys, 3);
                g.setColor(isHovered ? new Color(255, 130, 130) : new Color(255, 96, 96));
            } else {
                g.setColor(new Color(205, 205, 215));
            }
            g.drawString(labels[i], left + 70, centerY + 9);
        }
    }

    private void drawGenderPreviews(Graphics2D g, int w, int h) {
        int centerX = Math.round(w * (535f / 768));
        centerX = Math.max(135, Math.min(w - 135, centerX));
        int spacing = Math.min(58, Math.max(36, (h - 340) / (genderItems.length - 1)));
        int centerY = Math.round(h * (280f / 576));
        int portraitSize = 56;
        int cardSize = 64;
        int cardX = Math.max(8, centerX - 135 - cardSize - 12);
        Graphics2D portraitGraphics = (Graphics2D) g.create();
        portraitGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        Image[] portraits = { malePreview, femalePreview };
        for (int i = 0; i < portraits.length; i++) {
            int cardY = centerY + i * spacing - cardSize / 2;
            portraitGraphics.setColor(new Color(20, 10, 14, 220));
            portraitGraphics.fillRect(cardX, cardY, cardSize, cardSize);
            portraitGraphics.setColor(i == selected
                    ? new Color(230, 50, 60)
                    : new Color(105, 85, 95));
            portraitGraphics.drawRect(cardX, cardY, cardSize - 1, cardSize - 1);
            if (i == selected) {
                portraitGraphics.drawRect(cardX + 2, cardY + 2, cardSize - 5, cardSize - 5);
            }

            Image portrait = portraits[i];
            if (portrait != null && portrait.getWidth(null) > 0 && portrait.getHeight(null) > 0) {
                portraitGraphics.drawImage(portrait, cardX + (cardSize - portraitSize) / 2,
                        cardY + (cardSize - portraitSize) / 2, portraitSize, portraitSize, null);
            }
        }
        portraitGraphics.dispose();
    }

    private void drawCredits(Graphics2D g) {
        g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        g.setColor(new Color(205, 205, 215));
        for (int i = 0; i < creditLines.length; i++) {
            g.drawString(creditLines[i], 392, 320 + i * 26);
        }
        g.setFont(new Font("Monospaced", Font.BOLD, 18));
        int baseline = 320 + creditLines.length * 26 + 20;
        if (creditsBackHovered) {
            double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0);
            g.setColor(new Color(255, 96 + (int) (pulse * 100), 96 + (int) (pulse * 100)));
            g.drawString("> BACK (ENTER)", 394 + (int) (pulse * 3), baseline);
        } else {
            g.setColor(new Color(255, 96, 96));
            g.drawString("> BACK (ENTER)", 392, baseline);
        }
    }

    // A red corner decoration. (x, y) is the corner point,
    // sx and sy are +1 or -1 and say which way the arms of the corner go.
    private void drawCorner(Graphics2D g, int x, int y, int sx, int sy) {
        g.setColor(new Color(200, 40, 50));
        fillBox(g, x, y, x + sx * 48, y + sy * 3);
        fillBox(g, x, y, x + sx * 3, y + sy * 48);
        int left = Math.min(x + sx * 12, x + sx * 24);
        int top = Math.min(y + sy * 12, y + sy * 24);
        g.drawRect(left, top, 12, 12);
    }

    private void fillBox(Graphics2D g, int x1, int y1, int x2, int y2) {
        g.fillRect(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1), Math.abs(y2 - y1));
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, y);
    }

    // PLACEHOLDER background: a red doorway with a black figure in it.
    private void drawPlaceholderBackground(Graphics2D g) {
        g.setColor(new Color(24, 14, 16));
        g.fillRect(40, 100, 230, 440);
        g.setColor(new Color(150, 36, 48));
        g.fillRect(66, 120, 168, 410);
        g.setColor(new Color(9, 5, 9));
        g.fillOval(112, 180, 70, 80);
        int[] xs = { 120, 174, 215, 80 };
        int[] ys = { 260, 260, 530, 530 };
        g.fillPolygon(xs, ys, 4);
    }
}

