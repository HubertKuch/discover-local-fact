package dev.funnynews.module;

import com.ibm.icu.text.MessageFormat;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Translated texts of a module, see ADR 0007.
 *
 * <p>Reads {@code messages_<language>.properties} from the package of the module. The values are ICU messages.
 * Pass dates as {@link java.time.ZonedDateTime}, they are shown in their own time zone.
 */
public final class Messages {

    private static final List<String> LANGUAGES = List.of("en", "pl");

    private final Map<String, Properties> byLanguage = new HashMap<>();

    /** @throws IllegalStateException when a file is missing or the languages have different keys */
    public Messages(Class<?> module) {
        for (var language : LANGUAGES) {
            byLanguage.put(language, load(module, "messages_" + language + ".properties"));
        }
        var expected = byLanguage.get("en").keySet();
        byLanguage.forEach((language, messages) -> {
            if (!messages.keySet().equals(expected)) {
                throw new IllegalStateException(module.getName() + ": keys in '" + language + "' differ from 'en'");
            }
        });
    }

    /** Returns the text in every language, ready to be stored in a fact. */
    public Map<String, String> render(String key, Map<String, Object> arguments) {
        var texts = new HashMap<String, String>();
        byLanguage.forEach((language, messages) -> {
            var pattern = messages.getProperty(key);
            if (pattern == null) {
                throw new IllegalArgumentException("Unknown message: " + key);
            }
            texts.put(language, new MessageFormat(pattern, Locale.of(language)).format(arguments));
        });
        return texts;
    }

    private static Properties load(Class<?> module, String file) {
        try (var stream = module.getResourceAsStream(file)) {
            if (stream == null) {
                throw new IllegalStateException(module.getName() + ": missing " + file);
            }
            var messages = new Properties();
            messages.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return messages;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
