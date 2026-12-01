import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/** Loads DB_URL, DB_USER and DB_PASSWORD from the project's .env file. */
public final class Env {

    private static final Map<String, String> VALUES = load();

    private Env() {
    }

    public static String get(String key) {
        String value = System.getenv(key);
        if (value == null || value.isEmpty()) {
            value = VALUES.get(key);
        }
        return value;
    }

    private static Map<String, String> load() {
        Map<String, String> values = new HashMap<>();
        Path file = findEnv();
        if (file == null) {
            return values;
        }
        try {
            for (String raw : Files.readAllLines(file)) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq > 0) {
                    values.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                }
            }
        } catch (Exception e) {
            System.out.println("WARNING: could not read " + file + ": " + e.getMessage());
        }
        return values;
    }

    private static Path findEnv() {
        Path dir = Paths.get("").toAbsolutePath();
        while (dir != null) {
            Path local = dir.resolve(".env");
            if (Files.isRegularFile(local)) {
                return local;
            }
            Path project = dir.resolve("GroupProject").resolve(".env");
            if (Files.isRegularFile(project)) {
                return project;
            }
            dir = dir.getParent();
        }
        return null;
    }
}
