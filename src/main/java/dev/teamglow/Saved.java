package dev.teamglow;

import com.google.gson.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** Remembers glowed players separately for each server. */
public final class Saved {
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("teamglow-players.json");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   /** lowercase name -> remembered color, including players switched off */
   static final Map<String, Integer> COLORS = new LinkedHashMap<>();
   static String server;
   private static JsonObject all;
   private static JsonObject written;
   private static boolean joined;
   /** Teammates seen since joining, kept through transfers. lowercase -> name */
   static final Map<String, String> TEAM = new LinkedHashMap<>();

   /** The player is back at a menu, so the next world is a new join. */
   public static void left() {
      joined = false;
      TEAM.clear();
   }

   private Saved() {
   }

   /** Called every tick: switches lists when the server changes and saves any edit. */
   static void tick(Minecraft client) {
      if (client.level != null && client.player != null && client.player.getTeam() != null) {
         var members = client.player.getTeam().getPlayers();
         // Huge teams are lobby nametag groups, not real teammates.
         if (members.size() <= 32) {
            for (String member : members) TEAM.put(member.toLowerCase(Locale.ROOT), member);
         }
      }
      if (client.level != null && !joined) {
         joined = true;
         String now = client.getCurrentServer() == null ? "singleplayer" : client.getCurrentServer().ip.toLowerCase(Locale.ROOT);
         if (!now.equals(server)) {
            TEAM.clear();
            load(now);
         }
      }
      if (server != null) save();
   }

   private static void load(String next) {
      if (server != null) save();
      if (all == null) {
         try {
            all = Files.exists(FILE) ? JsonParser.parseString(Files.readString(FILE)).getAsJsonObject() : new JsonObject();
         } catch (Exception e) {
            all = new JsonObject();
            // Keep the unreadable file instead of writing over it.
            try {
               Files.move(FILE, FILE.resolveSibling("teamglow-players.broken.json"));
            } catch (Exception ignored) {
            }
         }
      }
      server = next;
      COLORS.clear();
      TeamGlow.GLOWING.clear();
      TeamGlow.NAMES.clear();
      written = all.has(next) ? all.getAsJsonObject(next) : new JsonObject();
      for (Map.Entry<String, JsonElement> entry : written.entrySet()) {
         JsonObject p = entry.getValue().getAsJsonObject();
         int color = p.get("color").getAsInt();
         COLORS.put(entry.getKey(), color);
         TeamGlow.NAMES.put(entry.getKey(), p.get("name").getAsString());
         if (p.get("on").getAsBoolean()) TeamGlow.GLOWING.put(entry.getKey(), color);
      }
   }

   private static void save() {
      COLORS.putAll(TeamGlow.GLOWING);
      JsonObject players = new JsonObject();
      COLORS.forEach((key, color) -> {
         JsonObject p = new JsonObject();
         p.addProperty("name", TeamGlow.NAMES.getOrDefault(key, key));
         p.addProperty("color", color);
         p.addProperty("on", TeamGlow.GLOWING.containsKey(key));
         players.add(key, p);
      });
      if (players.equals(written)) return;
      written = players;
      all.add(server, players);
      try {
         Files.writeString(FILE, GSON.toJson(all));
      } catch (Exception e) {
         System.err.println("TeamGlow could not save players: " + e);
      }
   }

   static void forget(String key) {
      COLORS.remove(key);
      TeamGlow.GLOWING.remove(key);
      TeamGlow.NAMES.remove(key);
   }
}
