package cn.yhnsoft.sniffercraft;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

final class RecipeDefaults {
    private static final byte[] TOML = load();
    private static final UnmodifiableConfig VALUES = new TomlParser().parse(new ByteArrayInputStream(TOML)).unmodifiable();

    private RecipeDefaults() {}

    static <T> T get(String key) {
        return VALUES.get(key);
    }

    static byte[] bytes() {
        return TOML.clone();
    }

    private static byte[] load() {
        try (InputStream source = RecipeDefaults.class.getResourceAsStream("/sniffercraft-defaults.toml")) {
            if (source == null) throw new IllegalStateException("Missing sniffercraft-defaults.toml");
            return source.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not load recipe defaults", exception);
        }
    }
}
