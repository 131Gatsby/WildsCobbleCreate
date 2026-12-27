import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.BorderFactory;
import java.awt.BorderLayout;
import java.awt.GraphicsEnvironment;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

/** Prism pre-launch step: runs packwiz-installer, with our own simple progress and error windows. */
public class WildsUpdate {
    static final String ERROR = "Download error, close and retry";

    public static void main(String[] args) throws Exception {
        String pack = args[0];
        if (!reachable(pack)) {
            if (Files.exists(Path.of("packwiz.json"))) {
                System.out.println("Cannot reach the update server. Starting with the mods already installed.");
                return;
            }
            fail();
        }
        JDialog progress = showProgress();
        int code;
        try {
            String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            Process p = new ProcessBuilder(java, "-jar", "packwiz-installer-bootstrap.jar", "-g", pack)
                    .inheritIO().start();
            code = p.waitFor();
        } finally {
            if (progress != null) SwingUtilities.invokeAndWait(progress::dispose);
        }
        if (code != 0) fail();
        System.exit(0);
    }

    static void fail() throws Exception {
        System.out.println(ERROR);
        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeAndWait(() -> JOptionPane.showMessageDialog(null, ERROR, "WildLands",
                    JOptionPane.ERROR_MESSAGE));
        }
        System.exit(1);
    }

    static JDialog showProgress() throws Exception {
        if (GraphicsEnvironment.isHeadless()) return null;
        JDialog[] box = new JDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            JDialog d = new JDialog((java.awt.Frame) null, "WildLands", false);
            JProgressBar bar = new JProgressBar();
            bar.setIndeterminate(true);
            JLabel l = new JLabel("Updating mods, please wait...");
            l.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
            d.setLayout(new BorderLayout());
            ((javax.swing.JComponent) d.getContentPane()).setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
            d.add(l, BorderLayout.NORTH);
            d.add(bar, BorderLayout.CENTER);
            d.pack();
            d.setLocationRelativeTo(null);
            d.setVisible(true);
            box[0] = d;
        });
        return box[0];
    }

    static boolean reachable(String url) {
        for (int i = 0; i < 4; i++) {
            try {
                HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                c.setUseCaches(false);
                if (c.getResponseCode() == 200) {
                    try (var in = c.getInputStream()) { in.readAllBytes(); }
                    return true;
                }
            } catch (Exception e) {
                System.out.println(e);
            }
            try { Thread.sleep(1500L * (i + 1)); } catch (InterruptedException ignored) {}
        }
        return false;
    }
}
