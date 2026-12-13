import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Prism pre-launch step: update the modpack, but never keep an installed game from starting just
 * because there is no internet. Run from the .minecraft folder:  java -jar wilds-update.jar PACK_URL
 */
public class WildsUpdate {
    public static void main(String[] args) throws Exception {
        String url = args[0];
        if (!reachable(url)) {
            // packwiz.json is written once the pack has been installed successfully
            if (Files.exists(Path.of("packwiz.json"))) {
                System.out.println("Cannot reach the update server. Starting with the mods already installed.");
                return;
            }
            System.out.println("Cannot reach the update server, and the mods are not installed yet. Connect to the internet and press Play again.");
            System.exit(1);
        }
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process p = new ProcessBuilder(java, "-jar", "packwiz-installer-bootstrap.jar", url).inheritIO().start();
        System.exit(p.waitFor());
    }

    private static boolean reachable(String url) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                c.setUseCaches(false);
                if (c.getResponseCode() == 200) {
                    try (InputStream in = c.getInputStream()) {
                        in.readAllBytes();
                    }
                    return true;
                }
            } catch (Exception e) {
                System.out.println("Update check failed: " + e);
            }
        }
        return false;
    }
}
