import java.awt.image.BufferedImage;
import java.awt.Image;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.io.InputStream;
import javax.imageio.ImageIO;

// ASSET LINKING: every image in the game is loaded through this one class.
// Give it a path INSIDE the "assets" folder, e.g. "images/player/male/player_down.png".
// If the file is missing it returns null and the game draws a placeholder shape.
public class AssetLoader {

    // DATA STRUCTURE: HashMap (key = file path, value = image).
    // Each image is loaded from disk only ONCE, then reused. Much faster.
    private static HashMap<String, Image> cache = new HashMap<String, Image>();
    private static HashMap<String, Font> fontCache = new HashMap<String, Font>();
    private static ArrayList<Path> searchRoots = createSearchRoots();

    public static Image load(String path) {
        if (cache.containsKey(path)) {
            return cache.get(path);
        }

        Path assetPath = Paths.get(path);
        Set<Path> checked = new HashSet<Path>();
        for (Path root : searchRoots) {
            Path file = assetPath.isAbsolute()
                    ? assetPath
                    : root.resolve("assets").resolve(assetPath).normalize();
            if (!checked.add(file) || !Files.isRegularFile(file)) {
                continue;
            }

            try {
                BufferedImage image = ImageIO.read(file.toFile());
                if (image != null) {
                    cache.put(path, image);
                    return image;
                }
                System.err.println("Unsupported image format: " + file);
            } catch (IOException e) {
                System.err.println("Unable to read asset " + file + ": " + e.getMessage());
            }
        }

        System.err.println("MISSING: " + path + "   (working directory: "
                + Paths.get("").toAbsolutePath() + ")");
        return null;
    }

    public static Font loadFont(String path) {
        if (fontCache.containsKey(path)) {
            return fontCache.get(path);
        }

        Path assetPath = Paths.get(path);
        Set<Path> checked = new HashSet<Path>();
        for (Path root : searchRoots) {
            Path file = assetPath.isAbsolute()
                    ? assetPath
                    : root.resolve("assets").resolve(assetPath).normalize();
            if (!checked.add(file) || !Files.isRegularFile(file)) {
                continue;
            }

            try (InputStream input = Files.newInputStream(file)) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, input);
                fontCache.put(path, font);
                return font;
            } catch (IOException | FontFormatException e) {
                System.err.println("Unable to read font " + file + ": " + e.getMessage());
            }
        }

        System.err.println("MISSING: " + path + "   (working directory: "
                + Paths.get("").toAbsolutePath() + ")");
        return null;
    }

    private static ArrayList<Path> createSearchRoots() {
        ArrayList<Path> roots = new ArrayList<Path>();
        addAncestors(roots, Paths.get("").toAbsolutePath());

        try {
            Path classLocation = Paths.get(AssetLoader.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).toAbsolutePath();
            if (!Files.isDirectory(classLocation)) {
                classLocation = classLocation.getParent();
            }
            addAncestors(roots, classLocation);
        } catch (URISyntaxException e) {
            System.err.println("Unable to locate compiled classes for asset lookup: " + e.getMessage());
        }

        return roots;
    }

    private static void addAncestors(ArrayList<Path> roots, Path path) {
        while (path != null) {
            if (!roots.contains(path)) {
                roots.add(path);
            }
            path = path.getParent();
        }
    }
}
