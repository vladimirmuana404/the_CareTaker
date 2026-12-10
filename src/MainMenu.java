import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

// The main menu, character selection, settings and credits screens.
public class MainMenu {

    // The menu screens.
    private static final int MAIN = 0;
    private static final int SETTINGS = 1;
    private static final int CREDITS = 2;
    private static final int GENDER = 3;
    private static final int PAUSE = 4;

    private int screen = MAIN;
    private int settingsReturnScreen = MAIN;
    private int settingsReturnSelection = 2;
    private int selected = 0;      // which item the arrow is on
    private int hovered = -1;
    private boolean creditsBackHovered;
    private final double[] hoverProgress = new double[5];
    private double creditsBackHoverProgress;
    private long lastHoverAnimationNanos = System.nanoTime();

    // DATA STRUCTURE: arrays of text, one entry per menu item.
    private String[] mainItems = { "NEW GAME", "LOAD GAME", "SETTINGS", "CREDITS", "QUIT" };
    private String[] genderItems = { "MALE", "FEMALE", "BACK" };
    private String[] pauseItems = { "RESUME", "SETTINGS", "QUIT" };

    // ---- SETTINGS (add more here later) ----
    private boolean darknessOn = true;
    private boolean controlsOpen;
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
    private Font buttonFont;
    private Image malePreview;
    private Image femalePreview;
    private Rectangle malePreviewBounds;
    private Rectangle femalePreviewBounds;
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
        buttonFont = AssetLoader.loadFont("fonts/VT323-Regular.ttf");
        malePreview = AssetLoader.load("images/player/male/boy_sprite_pack/idle/idle.png");
        femalePreview = AssetLoader.load(
                "images/player/female/girl_sprite_pack/idle/idle.png");
        malePreviewBounds = getOpaqueBounds(malePreview);
        femalePreviewBounds = getOpaqueBounds(femalePreview);
        glowMask = createGlowMask(background);
    }

    public boolean isDarknessOn() { return darknessOn; }

    // Go back to the first screen (used when returning from the game).
    public void reset() {
        screen = MAIN;
        selected = 0;
        controlsOpen = false;
        notice = "";
        clearHover();
    }

    public void showPauseMenu() {
        screen = PAUSE;
        selected = 0;
        controlsOpen = false;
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
            creditsBackHovered = isCreditsBackAt(x, y, w, h);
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
            if (isCreditsBackAt(x, y, w, h)) {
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
        } else if (screen == PAUSE) {
            action = updatePause(keys);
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

    public void drawPause(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(0, 0, w, h);

        double scale = Math.min(w / 768.0, h / 576.0);
        int fontSize = Math.max(1, (int) Math.round(34 * scale));
        g.setFont(getButtonFont(fontSize));
        g.setColor(new Color(235, 220, 220));
        drawCentered(g, screen == SETTINGS ? "SETTINGS" : "PAUSED",
                w / 2, Math.round(h * 0.31f));
        if (screen == SETTINGS && controlsOpen) {
            drawControlsView(g, w, h);
        } else {
            drawListButtons(g, screen == SETTINGS ? getSettingsItems() : pauseItems, w, h);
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
        moveSelection(keys, getSettingsItems().length);
        if (keys.confirmPressed) {
            activateSelection();
        }
        if (keys.backPressed) {
            if (controlsOpen) {
                controlsOpen = false;
                selected = 1;
                clearHover();
            } else {
                returnFromSettings();
            }
        }
    }

    private void updateCredits(KeyHandler keys) {
        if (keys.confirmPressed || keys.backPressed) {
            goBackToMain(3);
        }
    }

    private String updatePause(KeyHandler keys) {
        moveSelection(keys, pauseItems.length);
        if (keys.backPressed) {
            return "resume";
        }
        return keys.confirmPressed ? activateSelection() : "";
    }

    private void goBackToMain(int itemToSelect) {
        screen = MAIN;
        selected = itemToSelect;
        clearHover();
    }

    private void openSettings(int returnScreen) {
        settingsReturnScreen = returnScreen;
        settingsReturnSelection = selected;
        screen = SETTINGS;
        selected = 0;
        controlsOpen = false;
        clearHover();
    }

    private void returnFromSettings() {
        screen = settingsReturnScreen;
        selected = settingsReturnSelection;
        controlsOpen = false;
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
                openSettings(MAIN);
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
            if (controlsOpen) {
                if (selected == getSettingsItems().length - 1) {
                    controlsOpen = false;
                    selected = 1;
                    clearHover();
                }
            } else if (selected == 0) {
                darknessOn = !darknessOn;
            } else if (selected == 1) {
                controlsOpen = true;
                selected = 0;
                clearHover();
            } else {
                returnFromSettings();
            }
        } else if (screen == PAUSE) {
            if (selected == 0) {
                return "resume";
            } else if (selected == 1) {
                openSettings(PAUSE);
            } else {
                return "pause_quit";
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
        if (screen == PAUSE) {
            return pauseItems;
        }
        return new String[0];
    }

    private int findItemAt(int x, int y, String[] labels, int w, int h) {
        if (screen == GENDER) {
            Rectangle[] buttons = getGenderButtonBounds(w, h);
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i].contains(x, y)) {
                    return i;
                }
            }
            return -1;
        }
        if (screen == MAIN) {
            Rectangle[] bounds = getMainMenuBounds(w, h);
            for (int i = 1; i < bounds.length; i++) {
                if (bounds[i].contains(x, y)) {
                    return i - 1;
                }
            }
            return -1;
        }
        if (screen == SETTINGS && controlsOpen) {
            return getControlsBounds(w, h)[1].contains(x, y) ? 0 : -1;
        }

        Rectangle[] buttons = getListButtonBounds(labels, w, h);
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i].contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private boolean isCreditsBackAt(int x, int y, int w, int h) {
        return getCreditsBackBounds(w, h).contains(x, y);
    }

    private String[] getSettingsItems() {
        if (controlsOpen) {
            return new String[] { "BACK" };
        }
        String state = darknessOn ? "ON" : "OFF";
        return new String[] { "DARKNESS: " + state, "CONTROLS", "BACK" };
    }

    // ---------------------------------------------------------------- drawing

    public void draw(Graphics2D g, int w, int h) {
        updateHoverAnimations();
        prepareBackgroundLayers(w, h);
        g.drawImage(backgroundLayer, 0, 0, null);
        drawGlow(g, w, h);
        g.drawImage(vignetteLayer, 0, 0, null);
        if (screen == MAIN) {
            drawTitle(g, w, h);
        } else if (screen == GENDER) {
            double scale = Math.min(w / 1152.0, h / 547.0);
            int headingFontSize = Math.max(12, (int) Math.round(24 * scale));
            Rectangle[] buttons = getGenderButtonBounds(w, h);
            g.setColor(new Color(235, 220, 220));
            g.setFont(getButtonFont(headingFontSize));
            drawCentered(g, "CHOOSE YOUR CHARACTER", getRightContentCenterX(w),
                    buttons[0].y - Math.max(1, (int) Math.round(18 * scale)));
        }

        // 5. the list on the right
        if (screen == MAIN) {
            drawMainMenuItems(g, w, h);
        } else if (screen == GENDER) {
            drawGenderPreviews(g, w, h);
        } else if (screen == SETTINGS) {
            if (controlsOpen) {
                drawControlsView(g, w, h);
            } else {
                drawListButtons(g, getSettingsItems(), w, h);
            }
        } else {
            drawCredits(g, w, h);
        }

        // 6. red corner decorations and the hint at the bottom
        drawCorner(g, 12, 12, 1, 1);
        drawCorner(g, w - 12, 12, -1, 1);
        drawCorner(g, 12, h - 12, 1, -1);
        drawCorner(g, w - 12, h - 12, -1, -1);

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
        Rectangle titleBounds = getMainMenuBounds(w, h)[0];
        if (titleBounds.width <= 0 || titleBounds.height <= 0) {
            return;
        }

        if (title != null && title.getWidth(null) > 0 && title.getHeight(null) > 0) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(title, titleBounds.x, titleBounds.y,
                    titleBounds.width, titleBounds.height, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        } else {
            g.setColor(new Color(220, 44, 52));
            int titleFontSize = Math.max(1, titleBounds.height * 44 / 130);
            Font titleFont = new Font("Serif", Font.BOLD | Font.ITALIC, titleFontSize);
            Font subtitleFont = new Font("Serif", Font.BOLD | Font.ITALIC,
                    Math.max(1, titleFontSize * 26 / 44));
            FontMetrics titleMetrics = g.getFontMetrics(titleFont);
            FontMetrics subtitleMetrics = g.getFontMetrics(subtitleFont);
            while (titleFontSize > 1
                    && (titleMetrics.stringWidth("CARETAKER") > titleBounds.width
                            || titleMetrics.getHeight() + subtitleMetrics.getHeight() + 6 > titleBounds.height)) {
                titleFontSize--;
                titleFont = new Font("Serif", Font.BOLD | Font.ITALIC, titleFontSize);
                subtitleFont = new Font("Serif", Font.BOLD | Font.ITALIC, Math.max(1, titleFontSize * 26 / 44));
                titleMetrics = g.getFontMetrics(titleFont);
                subtitleMetrics = g.getFontMetrics(subtitleFont);
            }
            if (titleMetrics.stringWidth("CARETAKER") > titleBounds.width
                    || titleMetrics.getHeight() + subtitleMetrics.getHeight() + 6 > titleBounds.height) {
                return;
            }
            g.setFont(titleFont);
            int centerX = titleBounds.x + titleBounds.width / 2;
            int bottom = titleBounds.y + titleBounds.height;
            g.drawString("CARETAKER", centerX - titleMetrics.stringWidth("CARETAKER") / 2,
                    bottom - subtitleMetrics.getHeight() - 3);
            g.setFont(subtitleFont);
            drawCentered(g, "THE", centerX, bottom - titleMetrics.getHeight() - 6);
        }
    }

    private Rectangle[] getMainMenuBounds(int w, int h) {
        double scale = Math.min(w / 768.0, h / 576.0);
        int centerX = w * 7 / 10;
        int margin = Math.max(1, (int) Math.round(16 * scale));
        int buttonWidth = Math.min((int) Math.round(270 * scale),
                Math.max(1, w / 2 - margin * 2));
        int buttonHeight = Math.max(1, (int) Math.round(46 * scale));
        int buttonGap = Math.max(1, (int) Math.round(12 * scale));
        int buttonsHeight = mainItems.length * buttonHeight
                + (mainItems.length - 1) * buttonGap;
        int groupGap = Math.max(1, (int) Math.round(18 * scale));
        int maxTitleHeight = Math.min((int) Math.round(220 * scale),
                Math.max(1, h - buttonsHeight - groupGap - margin * 2));
        int maxTitleWidth = Math.min((int) Math.round(340 * scale),
                Math.max(1, w / 2 - margin * 2));
        int titleWidth = maxTitleWidth;
        int titleHeight = maxTitleHeight;
        if (title != null && title.getWidth(null) > 0 && title.getHeight(null) > 0) {
            double titleScale = Math.min((double) maxTitleWidth / title.getWidth(null),
                    (double) maxTitleHeight / title.getHeight(null));
            titleWidth = Math.max(1, (int) Math.round(title.getWidth(null) * titleScale));
            titleHeight = Math.max(1, (int) Math.round(title.getHeight(null) * titleScale));
        } else {
            titleHeight = Math.min(maxTitleHeight, (int) Math.round(130 * scale));
        }
        int groupHeight = titleHeight + groupGap + buttonsHeight;
        int groupTop = (h - groupHeight) / 2;
        Rectangle[] bounds = new Rectangle[mainItems.length + 1];
        bounds[0] = new Rectangle(centerX - titleWidth / 2, groupTop, titleWidth, titleHeight);
        int buttonX = centerX - buttonWidth / 2;
        int firstButtonY = groupTop + titleHeight + groupGap;
        for (int i = 0; i < mainItems.length; i++) {
            bounds[i + 1] = new Rectangle(buttonX,
                    firstButtonY + i * (buttonHeight + buttonGap), buttonWidth, buttonHeight);
        }
        return bounds;
    }

    private void drawMainMenuItems(Graphics2D g, int w, int h) {
        Rectangle[] buttons = getMainMenuBounds(w, h);
        double scale = Math.min(w / 768.0, h / 576.0);
        int fontSize = Math.max(1, (int) Math.round(22 * scale));
        int glow = Math.max(1, (int) Math.round(3 * scale));
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0);
        g.setFont(getButtonFont(fontSize));
        FontMetrics metrics = g.getFontMetrics();
        for (int i = 0; i < mainItems.length; i++) {
            Rectangle button = buttons[i + 1];
            Graphics2D buttonGraphics = (Graphics2D) g.create();
            buttonGraphics.translate(0, getHoverOffset(i, scale));
            buttonGraphics.setColor(new Color(20, 10, 14, 220));
            buttonGraphics.fillRect(button.x, button.y, button.width, button.height);
            buttonGraphics.setColor(new Color(105, 85, 95));
            buttonGraphics.drawRect(button.x, button.y, button.width - 1, button.height - 1);
            if (i == hovered) {
                buttonGraphics.setColor(new Color(255, 40, 50, 90 + (int) (pulse * 100)));
                buttonGraphics.drawRect(button.x - glow, button.y - glow,
                        button.width - 1 + 2 * glow, button.height - 1 + 2 * glow);
                buttonGraphics.setColor(new Color(230, 50, 60));
                buttonGraphics.drawRect(button.x, button.y, button.width - 1, button.height - 1);
            }
            buttonGraphics.setColor(i == hovered
                    ? new Color(255, 130, 130) : new Color(235, 220, 220));
            buttonGraphics.drawString(mainItems[i],
                    button.x + (button.width - metrics.stringWidth(mainItems[i])) / 2,
                    button.y + (button.height - metrics.getHeight()) / 2 + metrics.getAscent());
            buttonGraphics.dispose();
        }
    }

    private Rectangle[] getListButtonBounds(String[] labels, int w, int h) {
        double scale = Math.min(w / 768.0, h / 576.0);
        boolean centered = screen == PAUSE
                || screen == SETTINGS && settingsReturnScreen == PAUSE;
        int centerX = centered ? w / 2 : Math.round(w * (535f / 768));
        if (!centered) {
            centerX = Math.max(135, Math.min(w - 135, centerX));
        }
        int spacing = Math.min((int) Math.round(58 * scale),
                Math.max((int) Math.round(36 * scale),
                        (h - (int) Math.round(340 * scale)) / Math.max(1, labels.length - 1)));
        int width = Math.max(1, (int) Math.round(270 * scale));
        int height = Math.max(1, (int) Math.round(46 * scale));
        boolean centerVertically = centered || screen == SETTINGS;
        int firstCenterY = centerVertically
                ? h / 2 - (labels.length - 1) * spacing / 2
                : Math.round(h * (280f / 576));
        Rectangle[] buttons = new Rectangle[labels.length];
        for (int i = 0; i < labels.length; i++) {
            int centerY = firstCenterY + i * spacing;
            buttons[i] = new Rectangle(centerX - width / 2, centerY - height / 2, width, height);
        }
        return buttons;
    }

    private Rectangle[] getControlsBounds(int w, int h) {
        double scale = Math.min(w / 768.0, h / 576.0);
        Rectangle referenceButton = getListButtonBounds(new String[] { "BACK" }, w, h)[0];
        int infoPaddingY = Math.max(8, (int) Math.round(12 * scale));
        int rowHeight = Math.max(18, (int) Math.round(30 * scale));
        int infoHeight = infoPaddingY * 2 + rowHeight * 4;
        int gap = Math.max(6, (int) Math.round(12 * scale));
        int groupHeight = infoHeight + gap + referenceButton.height;
        int infoY = (h - groupHeight) / 2;
        Rectangle infoBox = new Rectangle(referenceButton.x, infoY,
                referenceButton.width, infoHeight);
        Rectangle backButton = new Rectangle(referenceButton.x,
                infoY + infoHeight + gap, referenceButton.width, referenceButton.height);
        return new Rectangle[] { infoBox, backButton };
    }

    private void drawControlsView(Graphics2D g, int w, int h) {
        double scale = Math.min(w / 768.0, h / 576.0);
        Rectangle[] bounds = getControlsBounds(w, h);
        Rectangle infoBox = bounds[0];

        g.setColor(new Color(20, 10, 14, 220));
        g.fillRect(infoBox.x, infoBox.y, infoBox.width, infoBox.height);
        g.setColor(new Color(105, 85, 95));
        g.drawRect(infoBox.x, infoBox.y, infoBox.width - 1, infoBox.height - 1);

        int fontSize = Math.max(1, (int) Math.round(22 * scale));
        int rowHeight = Math.max(18, (int) Math.round(30 * scale));
        int paddingY = Math.max(8, (int) Math.round(12 * scale));
        String[] instructions = {
            "MOUSE: HOVER + CLICK", "W/S: CHOOSE", "ENTER: SELECT", "ESC: BACK"
        };
        g.setFont(getButtonFont(fontSize));
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(new Color(235, 220, 220));
        for (int i = 0; i < instructions.length; i++) {
            int baseline = infoBox.y + paddingY + metrics.getAscent() + i * rowHeight;
            drawCentered(g, instructions[i], infoBox.x + infoBox.width / 2, baseline);
        }

        drawListButton(g, "BACK", 0, bounds[1], scale);
    }

    private void drawListButtons(Graphics2D g, String[] labels, int w, int h) {
        Rectangle[] buttons = getListButtonBounds(labels, w, h);
        double scale = Math.min(w / 768.0, h / 576.0);
        for (int i = 0; i < labels.length; i++) {
            drawListButton(g, labels[i], i, buttons[i], scale);
        }
    }

    private void drawListButton(Graphics2D g, String label, int index,
            Rectangle button, double scale) {
        int fontSize = Math.max(1, (int) Math.round(22 * scale));
        int glow = Math.max(1, (int) Math.round(3 * scale));
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0);
        g.setFont(getButtonFont(fontSize));
        FontMetrics metrics = g.getFontMetrics();
        int offsetY = getHoverOffset(index, scale);
        Graphics2D buttonGraphics = (Graphics2D) g.create();
        buttonGraphics.translate(0, offsetY);
        buttonGraphics.setColor(new Color(20, 10, 14, 220));
        buttonGraphics.fillRect(button.x, button.y, button.width, button.height);
        buttonGraphics.setColor(new Color(105, 85, 95));
        buttonGraphics.drawRect(button.x, button.y, button.width - 1, button.height - 1);
        if (hovered == index) {
            buttonGraphics.setColor(new Color(255, 40, 50, 90 + (int) (pulse * 100)));
            buttonGraphics.drawRect(button.x - glow, button.y - glow,
                    button.width - 1 + 2 * glow, button.height - 1 + 2 * glow);
            buttonGraphics.setColor(new Color(230, 50, 60));
            buttonGraphics.drawRect(button.x, button.y, button.width - 1, button.height - 1);
        }
        buttonGraphics.setColor(hovered == index
                ? new Color(255, 130, 130) : new Color(235, 220, 220));
        buttonGraphics.drawString(label,
                button.x + (button.width - metrics.stringWidth(label)) / 2,
                button.y + (button.height - metrics.getHeight()) / 2 + metrics.getAscent());
        buttonGraphics.dispose();
    }

    private void drawGenderPreviews(Graphics2D g, int w, int h) {
        Rectangle[] buttons = getGenderButtonBounds(w, h);
        double scale = Math.min(w / 1152.0, h / 547.0);
        int labelFontSize = Math.max(12, (int) Math.round(18 * scale));
        Graphics2D portraitGraphics = (Graphics2D) g.create();
        portraitGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        Image[] portraits = { malePreview, femalePreview };
        for (int i = 0; i < portraits.length; i++) {
            Rectangle button = buttons[i];
            Graphics2D buttonGraphics = (Graphics2D) portraitGraphics.create();
            buttonGraphics.translate(0, getHoverOffset(i, scale));
            buttonGraphics.setColor(new Color(20, 10, 14, 220));
            buttonGraphics.fillRect(button.x, button.y, button.width, button.height);
            drawGenderButtonOutline(buttonGraphics, button, i, scale);

            Image portrait = portraits[i];
            Rectangle bounds = i == 0 ? malePreviewBounds : femalePreviewBounds;
            if (portrait != null && bounds != null && bounds.width > 0 && bounds.height > 0
                    && portrait.getWidth(null) > 0 && portrait.getHeight(null) > 0) {
                int imagePadding = Math.max(4, (int) Math.round(10 * scale));
                int labelArea = Math.max(24, (int) Math.round(40 * scale));
                int availableWidth = button.width - imagePadding * 2;
                int availableHeight = button.height - labelArea - imagePadding * 2;
                double imageScale = Math.min((double) availableWidth / bounds.width,
                        (double) availableHeight / bounds.height);
                int imageWidth = (int) Math.round(bounds.width * imageScale);
                int imageHeight = (int) Math.round(bounds.height * imageScale);
                int imageX = button.x + (button.width - imageWidth) / 2;
                int imageY = button.y + imagePadding
                        + (availableHeight - imageHeight) / 2;
                buttonGraphics.drawImage(portrait,
                        imageX, imageY, imageX + imageWidth, imageY + imageHeight,
                        bounds.x, bounds.y, bounds.x + bounds.width, bounds.y + bounds.height, null);
            }
            buttonGraphics.setFont(getButtonFont(labelFontSize));
            buttonGraphics.setColor(i == hovered
                    ? new Color(255, 130, 130) : new Color(235, 220, 220));
            FontMetrics metrics = buttonGraphics.getFontMetrics();
            buttonGraphics.drawString(genderItems[i],
                    button.x + (button.width - metrics.stringWidth(genderItems[i])) / 2,
                    button.y + button.height - Math.max(10, (int) Math.round(13 * scale)));
            buttonGraphics.dispose();
        }

        Rectangle backButton = buttons[2];
        Graphics2D backGraphics = (Graphics2D) portraitGraphics.create();
        backGraphics.translate(0, getHoverOffset(2, scale));
        backGraphics.setColor(new Color(20, 10, 14, 220));
        backGraphics.fillRect(backButton.x, backButton.y, backButton.width, backButton.height);
        drawGenderButtonOutline(backGraphics, backButton, 2, scale);
        backGraphics.setFont(getButtonFont(labelFontSize));
        backGraphics.setColor(hovered == 2
                ? new Color(255, 130, 130) : new Color(235, 220, 220));
        FontMetrics backMetrics = backGraphics.getFontMetrics();
        backGraphics.drawString(genderItems[2],
                backButton.x + (backButton.width - backMetrics.stringWidth(genderItems[2])) / 2,
                backButton.y + (backButton.height - backMetrics.getHeight()) / 2
                        + backMetrics.getAscent());
        backGraphics.dispose();
        portraitGraphics.dispose();
    }

    private Rectangle[] getGenderButtonBounds(int w, int h) {
        double scale = Math.min(w / 1152.0, h / 547.0);
        int cardWidth = Math.max(1, (int) Math.round(154 * scale));
        int cardHeight = Math.max(1, (int) Math.round(184 * scale));
        int cardGap = Math.max(0, (int) Math.round(30 * scale));
        int backWidth = Math.max(1, (int) Math.round(192 * scale));
        int backHeight = Math.max(1, (int) Math.round(60 * scale));
        int centerX = getRightContentCenterX(w);
        int cardsWidth = cardWidth * 2 + cardGap;
        int cardX = centerX - cardsWidth / 2;
        int headingAndGap = (int) Math.round(42 * scale);
        int groupHeight = headingAndGap + cardHeight
                + (int) Math.round(16 * scale) + backHeight;
        int cardY = (h - groupHeight) / 2 + headingAndGap;
        int backX = centerX - backWidth / 2;
        int backY = cardY + cardHeight + (int) Math.round(16 * scale);
        return new Rectangle[] {
                new Rectangle(cardX, cardY, cardWidth, cardHeight),
                new Rectangle(cardX + cardWidth + cardGap, cardY, cardWidth, cardHeight),
                new Rectangle(backX, backY, backWidth, backHeight)
        };
    }

    private void drawGenderButtonOutline(Graphics2D g, Rectangle button, int index, double scale) {
        g.setColor(new Color(105, 85, 95));
        g.drawRect(button.x, button.y, button.width - 1, button.height - 1);

        if (index == hovered) {
            double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0);
            g.setColor(new Color(255, 40, 50, 90 + (int) (pulse * 100)));
            int glow = Math.max(1, (int) Math.round(3 * scale));
            g.drawRect(button.x - glow, button.y - glow,
                    button.width - 1 + 2 * glow, button.height - 1 + 2 * glow);
            g.setColor(new Color(230, 50, 60));
            g.drawRect(button.x, button.y, button.width - 1, button.height - 1);
        }
    }

    private Rectangle getOpaqueBounds(Image image) {
        if (!(image instanceof BufferedImage)) {
            return null;
        }
        BufferedImage bufferedImage = (BufferedImage) image;
        int minX = bufferedImage.getWidth();
        int minY = bufferedImage.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < bufferedImage.getHeight(); y++) {
            for (int x = 0; x < bufferedImage.getWidth(); x++) {
                if ((bufferedImage.getRGB(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < minX || maxY < minY
                ? null : new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private Rectangle getCreditsBackBounds(int w, int h) {
        double scale = Math.min(w / 768.0, h / 576.0);
        int width = Math.max(1, (int) Math.round(192 * scale));
        int height = Math.max(1, (int) Math.round(42 * scale));
        int centerX = getRightContentCenterX(w);
        int y = h - (int) Math.round(100 * scale);
        return new Rectangle(centerX - width / 2, y, width, height);
    }

    private void drawCredits(Graphics2D g, int w, int h) {
        double scale = Math.min(w / 768.0, h / 576.0);
        int bodyFontSize = Math.max(1, (int) Math.round(14 * scale));
        int bylineFontSize = Math.max(bodyFontSize, (int) Math.round(15 * scale));
        int lineGap = Math.max(2, (int) Math.round(6 * scale));
        int centerX = getRightContentCenterX(w);
        Rectangle backButton = getCreditsBackBounds(w, h);
        int contentBottom = backButton.y - Math.max(8, (int) Math.round(14 * scale));
        int contentTop = Math.max(12, (int) Math.round(16 * scale));
        int logoTextGap = Math.max(4, (int) Math.round(12 * scale));
        int textBlockHeight = 0;
        int renderedLines = 0;
        for (int i = 1; i < creditLines.length; i++) {
            String line = creditLines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            g.setFont(getCreditFont(i, bodyFontSize, bylineFontSize));
            textBlockHeight += g.getFontMetrics().getHeight();
            renderedLines++;
        }
        textBlockHeight += Math.max(0, renderedLines - 1) * lineGap;
        int availableLogoHeight = Math.max(1, contentBottom - contentTop
                - textBlockHeight - logoTextGap);
        int maxLogoWidth = Math.max(1, Math.min((int) Math.round(w * 0.48), w / 2));
        int logoWidth = 0;
        int logoHeight = 0;
        if (title != null && title.getWidth(null) > 0 && title.getHeight(null) > 0) {
            double logoScale = Math.min((double) maxLogoWidth / title.getWidth(null),
                    (double) availableLogoHeight / title.getHeight(null));
            logoWidth = Math.max(1, (int) Math.round(title.getWidth(null) * logoScale));
            logoHeight = Math.max(1, (int) Math.round(title.getHeight(null) * logoScale));
        }
        int blockHeight = logoHeight + (logoHeight > 0 ? logoTextGap : 0) + textBlockHeight;
        int y = contentTop + Math.max(0, contentBottom - contentTop - blockHeight) / 2;
        if (logoHeight > 0) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(title, centerX - logoWidth / 2, y, logoWidth, logoHeight, null);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            y += logoHeight + logoTextGap;
        }
        int drawnLines = 0;
        for (int i = 1; i < creditLines.length; i++) {
            String line = creditLines[i].trim();
            if (line.isEmpty()) {
                continue;
            }
            g.setFont(getCreditFont(i, bodyFontSize, bylineFontSize));
            FontMetrics metrics = g.getFontMetrics();
            y += metrics.getAscent();
            g.setColor(new Color(235, 220, 220));
            drawCentered(g, line, centerX, y);
            drawnLines++;
            y += metrics.getDescent() + metrics.getLeading();
            if (drawnLines < renderedLines) {
                y += lineGap;
            }
        }

        int offsetY = getCreditsHoverOffset(scale);
        Graphics2D buttonGraphics = (Graphics2D) g.create();
        buttonGraphics.translate(0, offsetY);
        buttonGraphics.setColor(new Color(20, 10, 14, 220));
        buttonGraphics.fillRect(backButton.x, backButton.y, backButton.width, backButton.height);
        buttonGraphics.setColor(new Color(105, 85, 95));
        buttonGraphics.drawRect(backButton.x, backButton.y, backButton.width - 1, backButton.height - 1);
        if (creditsBackHovered) {
            double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 120.0);
            int glow = Math.max(1, (int) Math.round(3 * scale));
            buttonGraphics.setColor(new Color(255, 40, 50, 90 + (int) (pulse * 100)));
            buttonGraphics.drawRect(backButton.x - glow, backButton.y - glow,
                    backButton.width - 1 + 2 * glow, backButton.height - 1 + 2 * glow);
            buttonGraphics.setColor(new Color(230, 50, 60));
            buttonGraphics.drawRect(backButton.x, backButton.y, backButton.width - 1, backButton.height - 1);
        }
        int fontSize = Math.max(1, (int) Math.round(18 * scale));
        buttonGraphics.setFont(getButtonFont(fontSize));
        FontMetrics metrics = buttonGraphics.getFontMetrics();
        buttonGraphics.setColor(creditsBackHovered
                ? new Color(255, 130, 130) : new Color(235, 220, 220));
        buttonGraphics.drawString("BACK",
                backButton.x + (backButton.width - metrics.stringWidth("BACK")) / 2,
                backButton.y + (backButton.height - metrics.getHeight()) / 2 + metrics.getAscent());
        buttonGraphics.dispose();
    }

    private Font getCreditFont(int lineIndex, int bodyFontSize, int bylineFontSize) {
        if (lineIndex >= 2 && lineIndex <= 6) {
            int fontSize = lineIndex == 2 ? bylineFontSize : bodyFontSize;
            return getButtonFont(fontSize);
        }
        return new Font("Monospaced", Font.BOLD, bodyFontSize);
    }

    private int getRightContentCenterX(int w) {
        return w * 7 / 10;
    }

    private void updateHoverAnimations() {
        long now = System.nanoTime();
        double elapsed = Math.min(0.1, Math.max(0, (now - lastHoverAnimationNanos) / 1_000_000_000.0));
        lastHoverAnimationNanos = now;
        double blend = 1.0 - Math.exp(-elapsed / 0.18);
        for (int i = 0; i < hoverProgress.length; i++) {
            double target = i == hovered ? 1.0 : 0.0;
            hoverProgress[i] += (target - hoverProgress[i]) * blend;
        }
        double creditsTarget = creditsBackHovered ? 1.0 : 0.0;
        creditsBackHoverProgress += (creditsTarget - creditsBackHoverProgress) * blend;
    }

    private int getHoverOffset(int index, double scale) {
        double progress = hoverProgress[index];
        double bob = Math.sin(System.currentTimeMillis() / 320.0) * 0.8 * progress;
        return (int) Math.round((-2.0 * progress + bob) * scale);
    }

    private int getCreditsHoverOffset(double scale) {
        double progress = creditsBackHoverProgress;
        double bob = Math.sin(System.currentTimeMillis() / 320.0) * 0.8 * progress;
        return (int) Math.round((-2.0 * progress + bob) * scale);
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

    private Font getButtonFont(int size) {
        Font base = buttonFont == null
                ? new Font("Monospaced", Font.PLAIN, size) : buttonFont;
        return base.deriveFont(Font.BOLD, (float) Math.max(1, size));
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
