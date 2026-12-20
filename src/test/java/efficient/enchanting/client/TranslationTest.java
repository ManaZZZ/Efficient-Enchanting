package efficient.enchanting.client;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

/** The compiler does not notice a misspelled key; the player would see it on screen. */
class TranslationTest {
    private static final String PREFIX = "efficient-enchanting.";

    private static Map<String, String> texts() throws IOException {
        Map<String, String> texts = new TreeMap<>();
        try (var reader = new InputStreamReader(Objects.requireNonNull(TranslationTest.class.getResourceAsStream(
                "/assets/efficient-enchanting/lang/en_us.json")), StandardCharsets.UTF_8)) {
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().stream().filter(e -> e.getKey().startsWith(PREFIX))
                    .forEach(e -> texts.put(e.getKey().substring(PREFIX.length()), e.getValue().getAsString()));
        }
        return texts;
    }

    @Test void codeAndLanguageFileHaveTheSameKeys() throws IOException {
        // Tests run inside the folder of one Minecraft version.
        Path root = Path.of("..", "src", "main", "java");
        assertTrue(Files.isDirectory(root), root.toAbsolutePath().toString());
        Set<String> used = new TreeSet<>();
        try (var files = Files.walk(root)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                var keys = Pattern.compile("\"((?:hud|error)[.][a-z_]+)\"").matcher(Files.readString(file));
                while (keys.find()) used.add(keys.group(1));
            }
        }
        assertEquals(used, texts().keySet());
    }
    @Test void everyTextCanBeFormatted() throws IOException {
        texts().forEach((key, text) -> {
            assertFalse(text.isBlank(), key);
            assertDoesNotThrow(() -> String.format(text, "a", "b", "c"), key);
            // Other placeholders work in Java but not in Minecraft.
            assertEquals("", text.replaceAll("%(?:%|s|[0-9][$]s)", "").replaceAll("[^%]", ""), key);
        });
    }
}
