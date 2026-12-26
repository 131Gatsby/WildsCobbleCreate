package dev.wilds.dhreset;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * One-time client cleanup. The Nether and End of the WildLands server were reset, but Distant Horizons keeps its own
 * copy of the old terrain on each client and only replaces it where the server has new data.
 *
 * Deletes ONLY multiplayer LOD folders named "{@value #SERVER_KEY}@minecraft@@the_nether" / "...@@the_end" directly
 * under .minecraft/Distant_Horizons_server_data/&lt;any server entry name&gt;/. The key is this server's level-key
 * prefix, so the Overworld, other servers and singleplayer worlds (stored in the save) are never touched.
 * A marker file makes it run once per reset id. Runs at mod construction, long before Distant Horizons opens a database.
 */
@Mod(value = "wildsdhreset", dist = Dist.CLIENT)
public class WildsDhReset {
    static final String SERVER_KEY = "ac2tb2rs6u5h6";
    static final String RESET_ID = "20261226-nether-end";
    static final Pattern TARGET = Pattern.compile("^" + SERVER_KEY + "@minecraft@@(the_nether|the_end)$");

    public WildsDhReset() {
        try {
            run(FMLPaths.GAMEDIR.get());
        } catch (Throwable t) {
            System.err.println("[wildsdhreset] skipped: " + t);
        }
    }

    /** Package-visible so it can be tested against a throwaway directory. */
    static void run(Path gameDir) throws IOException {
        Path root = gameDir.resolve("Distant_Horizons_server_data");
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return;
        Path marker = root.resolve(".wilds-reset-" + RESET_ID);
        if (Files.exists(marker)) return;

        List<Path> targets = new ArrayList<>();
        try (Stream<Path> servers = Files.list(root)) {
            for (Path server : (Iterable<Path>) servers::iterator) {
                if (!Files.isDirectory(server, LinkOption.NOFOLLOW_LINKS)) continue;
                try (Stream<Path> levels = Files.list(server)) {
                    for (Path level : (Iterable<Path>) levels::iterator) {
                        if (TARGET.matcher(level.getFileName().toString()).matches()
                                && Files.isDirectory(level, LinkOption.NOFOLLOW_LINKS)) targets.add(level);
                    }
                }
            }
        }
        boolean ok = true;
        for (Path t : targets) {
            try {
                deleteTree(t);
                System.out.println("[wildsdhreset] cleared " + t.getParent().getFileName() + "/" + t.getFileName());
            } catch (IOException e) {
                ok = false;
                System.err.println("[wildsdhreset] could not clear " + t + ": " + e);
            }
        }
        if (ok) Files.writeString(marker, "cleared " + targets.size() + " folder(s)\n");
    }

    private static void deleteTree(Path dir) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException {
                Files.delete(f);
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult postVisitDirectory(Path d, IOException e) throws IOException {
                if (e != null) throw e;
                Files.delete(d);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
