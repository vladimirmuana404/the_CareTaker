import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class SaveGame {

    private static final Path FILE = Paths.get("savegame.properties");

    private SaveGame() {
    }

    public static void save(Properties data) throws IOException {
        Path file = FILE.toAbsolutePath();
        Path directory = file.getParent();
        Files.createDirectories(directory);
        Path temporaryFile = Files.createTempFile(directory, "savegame-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                data.store(output, "The CareTaker save data");
            }
            try {
                Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    public static Properties load() throws IOException {
        if (!Files.isRegularFile(FILE)) {
            return null;
        }
        Properties data = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            data.load(input);
        }
        return data;
    }
}
