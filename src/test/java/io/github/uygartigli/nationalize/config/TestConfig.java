package io.github.uygartigli.nationalize.config;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * Loads all test inputs from test-config.properties.
 */
public final class TestConfig {

    private static final Properties PROPS = load("test-config.properties");

    public static final String SINGLE_NAME    = get("test.singleName");
    public static final List<String> TEN_NAMES = getList("test.tenNames");
    public static final List<String> ELEVEN_NAMES = getList("test.elevenNames");
    public static final long RATE_LIMIT_DELAY_MS = getLong("test.rateLimitDelayMs", 1000);
    public static final String SCHEMA_PATH     = get("test.schemaPath");

    private TestConfig() { }

    private static Properties load(String file) {
        Properties p = new Properties();
        try (InputStream in = TestConfig.class.getClassLoader().getResourceAsStream(file)) {
            if (in != null) p.load(in);
        } catch (Exception e) {
            System.err.println("Failed to load " + file + ": " + e.getMessage());
        }
        return p;
    }

    private static String get(String key) {
        return PROPS.getProperty(key, "");
    }

    private static long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(get(key));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static List<String> getList(String key) {
        return Arrays.stream(get(key).split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
}
