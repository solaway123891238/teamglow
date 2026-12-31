package dev.teamglow;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Properties;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Downloads newer releases from the GitHub repo and installs them when the game closes.
 * The release tag is the version (v1.2.3) and the asset is a jar whose name starts with the mod id.
 */
public final class Updater {
   private static final String ID = "teamglow";
   private static final Properties BUILD = new Properties();
   private static final Path CONFIG = FabricLoader.getInstance().getConfigDir();
   private static final Path REPO_FILE = CONFIG.resolve(ID + "-repo.txt");
   private static final Path OFF_FILE = CONFIG.resolve(ID + "-autoupdate-off");
   private static volatile String status = "Not checked yet";
   private static volatile boolean busy, installQueued;

   static {
      try (InputStream in = Updater.class.getResourceAsStream("/" + ID + "-update.properties")) {
         BUILD.load(in);
      } catch (Exception e) {
         status = "Update info is missing from this build";
      }
   }

   private Updater() {
   }

   public static String status() {
      return status;
   }

   /** The repo typed in the menu, or else the one this jar was built from. */
   public static String repo() {
      try {
         if (Files.exists(REPO_FILE)) return Files.readString(REPO_FILE).trim();
      } catch (Exception e) {
         return "";
      }
      return BUILD.getProperty("repo", "");
   }

   public static boolean auto() {
      return !Files.exists(OFF_FILE);
   }

   public static void setAuto(boolean on) {
      try {
         if (on) Files.deleteIfExists(OFF_FILE);
         else Files.writeString(OFF_FILE, "");
      } catch (Exception e) {
         status = "Could not save the setting";
      }
   }

   /** Called once at startup. */
   public static void start() {
      if (auto() && !repo().isEmpty()) run(repo());
   }

   public static void check(String input) {
      String repo = input.trim().replace("https://github.com/", "");
      if (!valid(repo)) {
         status = "Use the form owner/repo";
         return;
      }
      try {
         Files.writeString(REPO_FILE, repo);
      } catch (Exception e) {
         status = "Could not save the repo name";
         return;
      }
      run(repo);
   }

   private static boolean valid(String repo) {
      return repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+");
   }

   private static synchronized void run(String repo) {
      if (busy || !valid(repo)) return;
      if (installQueued) return;
      busy = true;
      status = "Checking...";
      Thread thread = new Thread(() -> {
         try {
            update(repo);
         } catch (Exception e) {
            status = "Update failed: " + e.getMessage();
         } finally {
            busy = false;
         }
      }, ID + "-updater");
      thread.setDaemon(true);
      thread.start();
   }

   private static HttpRequest get(String url) {
      return HttpRequest.newBuilder(URI.create(url)).header("User-Agent", ID).timeout(Duration.ofSeconds(60)).build();
   }

   private static void update(String repo) throws Exception {
      HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
         .connectTimeout(Duration.ofSeconds(10)).build();
      HttpResponse<String> response = http.send(get("https://api.github.com/repos/" + repo + "/releases/latest"),
         HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != 200) {
         status = "No release found (HTTP " + response.statusCode() + ")";
         return;
      }
      JsonObject release = JsonParser.parseString(response.body()).getAsJsonObject();
      String version = release.get("tag_name").getAsString().replaceFirst("^v", "");
      String current = BUILD.getProperty("version", "0");
      if (!newer(version, current)) {
         status = "Up to date (" + current + ")";
         return;
      }
      JsonObject asset = null;
      for (JsonElement element : release.getAsJsonArray("assets")) {
         String name = element.getAsJsonObject().get("name").getAsString().toLowerCase(java.util.Locale.ROOT);
         if (name.startsWith(ID) && name.endsWith(".jar") && !name.endsWith("-sources.jar")) asset = element.getAsJsonObject();
      }
      if (asset == null) {
         status = "Release " + version + " has no " + ID + " jar";
         return;
      }
      Path jar = Path.of(Updater.class.getProtectionDomain().getCodeSource().getLocation().toURI());
      if (!Files.isRegularFile(jar) || !jar.toString().endsWith(".jar")) {
         status = "Not running from a jar, so nothing was changed";
         return;
      }
      status = "Downloading " + version + "...";
      Path staged = CONFIG.resolve(ID + "-update.jar");
      HttpResponse<Path> file = http.send(get(asset.get("browser_download_url").getAsString()),
         HttpResponse.BodyHandlers.ofFile(staged));
      if (file.statusCode() != 200) {
         status = "Download failed (HTTP " + file.statusCode() + ")";
         return;
      }
      // GitHub lists a SHA-256 for release assets; reject a file that does not match it.
      if (asset.has("digest")) {
         String digest = "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(staged)));
         String expected = String.valueOf(asset.get("digest"));
         if (expected.contains("sha256:") && !expected.contains(digest)) {
            status = "Download did not match GitHub's checksum";
            return;
         }
      }
      // The jar itself must be this mod and really newer, or it would download on every launch.
      try (ZipFile zip = new ZipFile(staged.toFile())) {
         Properties next = new Properties();
         if (zip.getEntry("fabric.mod.json") == null || zip.getEntry(ID + "-update.properties") == null) {
            status = "That jar is not an updatable " + ID + " build";
            return;
         }
         try (InputStream in = zip.getInputStream(zip.getEntry(ID + "-update.properties"))) {
            next.load(in);
         }
         if (!newer(next.getProperty("version", "0"), current)) {
            status = "Release " + version + " contains an old jar";
            return;
         }
      }
      // Overwrite our own jar as the game exits. Only JDK classes are used inside the hook.
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         try (InputStream in = Files.newInputStream(staged); java.io.OutputStream out = Files.newOutputStream(jar)) {
            in.transferTo(out);
         } catch (Exception e) {
            System.err.println(ID + " update could not be installed: " + e);
         }
      }));
      installQueued = true;
      status = version + " downloaded. It installs when you close the game.";
   }

   private static boolean newer(String a, String b) {
      String[] x = a.split("[^0-9]+"), y = b.split("[^0-9]+");
      for (int i = 0; i < Math.max(x.length, y.length); i++) {
         int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0;
         int q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
         if (p != q) return p > q;
      }
      return false;
   }
}
