package pocket;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

final class Prefs {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    boolean active = true;
    boolean hotkey = true;
    boolean button = true;
    boolean favorites = true;
    boolean guard = true;
    boolean hotbar;
    boolean feedback = true;
    int range = 12;
    int offsetX = 0;
    int offsetY = 0;
    Map<String, Map<Integer, String>> marks = new HashMap<>();

    private static Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/pocketstack.json");
    }

    static Prefs read() {
        if (Files.isRegularFile(path())) {
            try (var reader = Files.newBufferedReader(path())) {
                var value = JSON.fromJson(reader, Prefs.class);
                if (value != null) {
                    value.range = net.minecraft.util.Mth.clamp(value.range, 2, 24);
                    value.offsetX = net.minecraft.util.Mth.clamp(value.offsetX, -160, 160);
                    value.offsetY = net.minecraft.util.Mth.clamp(value.offsetY, -165, 50);
                    if (value.marks == null) value.marks = new HashMap<>();
                    return value;
                }
            } catch (IOException | RuntimeException error) {
                LoggerFactory.getLogger("PocketStack").warn("Could not read settings", error);
            }
        }
        return new Prefs();
    }

    void save() {
        Path target = path();
        try {
            Files.createDirectories(target.getParent());
            var temporary = target.resolveSibling("pocketstack.tmp");
            Files.writeString(temporary, JSON.toJson(this));
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            LoggerFactory.getLogger("PocketStack").error("Could not save settings", error);
            Pocket.message("Could not save Pocket Stack settings");
        }
    }
}
