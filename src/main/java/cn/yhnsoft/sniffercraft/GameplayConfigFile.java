package cn.yhnsoft.sniffercraft;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigSpec.CorrectionAction;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

final class GameplayConfigFile {
    private static final Logger LOGGER = LogUtils.getLogger();

    private GameplayConfigFile() {}

    static Loaded load(Path file, ForgeConfigSpec spec) {
        byte[] original;
        try {
            original = Files.readAllBytes(file);
        } catch (NoSuchFileException missing) {
            CommentedConfig defaults = defaults(spec);
            try {
                Files.createDirectories(file.getParent());
                Files.write(file, RecipeDefaults.bytes(), StandardOpenOption.CREATE_NEW);
                LOGGER.info("Created default SnifferCraft configuration at {}", file);
                return new Loaded(defaults, null);
            } catch (IOException error) {
                return useInMemory(file, defaults, error);
            }
        } catch (IOException error) {
            return useInMemory(file, defaults(spec), error);
        }

        CommentedConfig values;
        try {
            values = parse(original);
        } catch (RuntimeException | CharacterCodingException error) {
            String reason = error.getMessage();
            return recover(file, original, defaults(spec), RecipeDefaults.bytes(),
                    reason == null ? error.getClass().getSimpleName() : reason);
        }

        var invalid = new ArrayList<String>();
        var reset = new ArrayList<List<String>>();
        int corrections = spec.correct(values, (action, path, previous, replacement) -> {
            if (action == CorrectionAction.ADD) return;
            String key = String.join(".", path);
            if (action == CorrectionAction.REMOVE) {
                invalid.add(key + " (unknown setting)");
            } else {
                invalid.add(key + " (invalid value)");
                reset.add(List.copyOf(path));
            }
        }, (action, path, previous, replacement) -> {});
        for (List<String> path : reset) {
            Object entry = spec.getValues().getRaw(path);
            if (entry instanceof ForgeConfigSpec.ConfigValue<?> option) values.set(path, option.getDefault());
        }
        if (!invalid.isEmpty()) {
            return recover(file, original, values, encode(values), String.join(", ", invalid));
        }
        if (corrections > 0) {
            try {
                replace(file, encode(values));
                LOGGER.info("Filled missing defaults in SnifferCraft configuration at {}", file);
            } catch (IOException error) {
                return useInMemory(file, values, error);
            }
        }
        return new Loaded(values, null);
    }

    static CommentedConfig defaults(ForgeConfigSpec spec) {
        CommentedConfig values = new TomlParser().parse(new StringReader(new String(RecipeDefaults.bytes(), StandardCharsets.UTF_8)));
        spec.correct(values);
        return values;
    }

    static CommentedConfig parse(byte[] bytes) throws CharacterCodingException {
        String content = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        if (content.startsWith("\uFEFF")) content = content.substring(1);
        return new TomlParser().parse(new StringReader(content));
    }

    static byte[] encode(CommentedConfig values) {
        StringWriter writer = new StringWriter();
        new TomlWriter().write(values, writer);
        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static Loaded recover(Path file, byte[] original, CommentedConfig values, byte[] repaired, String reason) {
        try {
            Path backup = Files.createTempFile(file.getParent(), file.getFileName() + ".invalid-", ".bak");
            Files.write(backup, original);
            replace(file, repaired);
            LOGGER.warn("Recovered SnifferCraft configuration {}: {}. Original saved at {}", file, reason, backup);
            return new Loaded(values, reason);
        } catch (IOException error) {
            LOGGER.error("Invalid SnifferCraft configuration {}: {}", file, reason);
            return useInMemory(file, values, error);
        }
    }

    private static Loaded useInMemory(Path file, CommentedConfig values, IOException error) {
        LOGGER.error("Could not read or write SnifferCraft configuration {}. Using recovered settings in memory: {}",
                file, error.toString());
        return new Loaded(values, error.toString());
    }

    private static void replace(Path file, byte[] bytes) throws IOException {
        Path temp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try {
            Files.write(temp, bytes);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    record Loaded(CommentedConfig values, @Nullable String warning) {}
}
