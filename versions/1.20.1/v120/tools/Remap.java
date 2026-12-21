import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.jar.*;
import net.fabricmc.loader.impl.lib.mappingio.MappingReader;
import net.fabricmc.loader.impl.lib.mappingio.format.proguard.ProGuardFileReader;
import net.fabricmc.loader.impl.lib.mappingio.adapter.MappingSourceNsSwitch;
import net.fabricmc.loader.impl.lib.mappingio.tree.MemoryMappingTree;
import net.fabricmc.loader.impl.lib.tinyremapper.TinyRemapper;
import net.fabricmc.loader.impl.lib.tinyremapper.TinyUtils;

/** Offline Fabric build step. The two mapping sets share the official obfuscated names. */
public final class Remap {
    public static void main(String[] args) throws IOException {
        Path source = Path.of(args[0]), output = Path.of(args[1]);
        var mappings = new MemoryMappingTree();
        try (var jar = new JarFile(args[2]);
             var reader = new InputStreamReader(jar.getInputStream(jar.getJarEntry("mappings/mappings.tiny")), StandardCharsets.UTF_8)) {
            MappingReader.read(reader, mappings);
        }
        try (var reader = Files.newBufferedReader(Path.of(args[3]))) {
            ProGuardFileReader.read(reader, "named", "official", new MappingSourceNsSwitch(mappings,"official",false));
        }
        boolean runtime = args.length > 4 && args[4].equals("--runtime");
        boolean game = args.length == 4 || runtime;

        var classes = new ConcurrentSkipListMap<String, byte[]>();
        var remapper = TinyRemapper.newRemapper((level, message) -> System.err.println(level + " " + message))
                .withMappings(TinyUtils.createMappingProvider(mappings, game ? "official" : "named", game && !runtime ? "named" : "intermediary"))
                .build();
        try {
            // Inherited references and overrides need the complete game hierarchy.
            if (!game) remapper.readClassPathAsync(Path.of(args[4])).join();
            remapper.readInputsAsync(null, source).join();
            remapper.apply(classes::put);
        } finally {
            remapper.finish();
        }
        if (classes.isEmpty()) throw new IOException("No input classes");
        try (var input = new JarFile(source.toFile());
             var out = new JarOutputStream(new BufferedOutputStream(Files.newOutputStream(output)))) {
            var entries = input.entries();
            while ((!game || runtime) && entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || name.endsWith(".class") || (runtime && name.startsWith("META-INF/"))) continue;
                put(out, name);
                try (var stream = input.getInputStream(entry)) {
                    stream.transferTo(out);
                }
                out.closeEntry();
            }
            for (var entry : classes.entrySet()) {
                put(out, entry.getKey() + ".class");
                out.write(entry.getValue());
                out.closeEntry();
            }
        }
        System.out.println("Remapped " + classes.size() + " classes to " + output);
    }

    private static void put(JarOutputStream out, String name) throws IOException {
        var entry = new JarEntry(name);
        entry.setTime(0);
        out.putNextEntry(entry);
    }
}
