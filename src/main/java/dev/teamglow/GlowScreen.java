package dev.teamglow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GlowScreen extends Screen {
   private static final String[] TABS = {"All", "On", "Off", "Settings"};
   private static final int ROW = 44;
   private final Ui ui = new Ui();
   private int tab, scroll, left, w;
   private boolean dragging;
   private String typed = "";

   public GlowScreen() {
      super(Component.literal("TeamGlow"));
   }

   @Override
   protected void init() {
      w = Math.min(440, width - 20);
      left = (width - w) / 2;
      if (tab == 3) return;
      EditBox box = new EditBox(font, left + 6, 57, w - 80, 12, Component.literal("Player name"));
      box.setBordered(false);
      box.setHint(Component.literal("Search or add a player..."));
      box.setMaxLength(32);
      box.setValue(typed);
      box.setResponder(text -> {
         typed = text;
         scroll = 0;
      });
      addRenderableWidget(box);
   }

   private int listH() {
      return height - 88;
   }

   /** Saved players first, then anyone else on your team. Filtered by tab and search. */
   private List<Map.Entry<String, String>> players() {
      Map<String, String> found = new LinkedHashMap<>();
      for (String key : Saved.COLORS.keySet()) found.put(key, TeamGlow.NAMES.getOrDefault(key, key));
      if (minecraft.player != null) {
         PlayerTeam team = minecraft.player.getTeam();
         if (team != null) {
            for (String name : team.getPlayers()) found.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
         }
      }
      String search = typed.trim().toLowerCase(Locale.ROOT);
      List<Map.Entry<String, String>> out = new ArrayList<>(found.entrySet());
      out.removeIf(e -> !e.getKey().contains(search)
         || tab == 1 && !TeamGlow.GLOWING.containsKey(e.getKey())
         || tab == 2 && TeamGlow.GLOWING.containsKey(e.getKey()));
      return out;
   }

   private String status(String key) {
      if (minecraft.level == null || minecraft.player == null) return "not in a world";
      for (Player other : minecraft.level.players()) {
         if (other.getScoreboardName().toLowerCase(Locale.ROOT).equals(key)) {
            return Math.round(minecraft.player.distanceTo(other)) + "m away";
         }
      }
      BlockPos pos = TeamGlow.LAST_SEEN.get(key);
      return pos == null ? "not seen" : "last seen " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
   }

   // Next color after the current one, wrapping around.
   private void cycle(String key, String name) {
      List<Integer> colors = new ArrayList<>(TeamGlow.COLORS.values());
      Integer current = TeamGlow.GLOWING.getOrDefault(key, Saved.COLORS.get(key));
      int next = colors.get((colors.indexOf(current) + 1) % colors.size());
      TeamGlow.NAMES.put(key, name);
      Saved.COLORS.put(key, next);
      if (TeamGlow.GLOWING.containsKey(key)) TeamGlow.GLOWING.put(key, next);
   }

   private void toggle(String key, String name) {
      if (TeamGlow.GLOWING.remove(key) != null) return;
      TeamGlow.NAMES.put(key, name);
      TeamGlow.GLOWING.put(key, Saved.COLORS.getOrDefault(key, 0xFF5555));
   }

   private void add() {
      String name = typed.trim();
      if (Saved.server == null || !name.matches("[A-Za-z0-9_.]{1,32}")) return;
      TeamGlow.set(name, "red");
      typed = "";
      rebuildWidgets();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      ui.begin(g, font, mouseX, mouseY);
      ui.round(left - 6, 2, w + 12, height - 4, Ui.BG);
      String where = Saved.server == null ? "join a server" : Saved.server;
      ui.text(font.plainSubstrByWidth("Players - " + where, w - 60), left + 2, 9, Ui.TEXT);
      ui.button(left + w - 50, 3, 50, "Close", false, this::onClose);
      int tabW = (w - 12) / 4;
      for (int i = 0; i < TABS.length; i++) {
         int index = i;
         ui.button(left + i * (tabW + 4), 25, tabW, TABS[i], tab == i, () -> {
            tab = index;
            scroll = 0;
            rebuildWidgets();
         });
      }

      if (tab == 3) {
         ui.text("Box through walls", left + 8, 58, Ui.TEXT);
         ui.toggle(left + w - 34, 56, TeamGlow.showBox, () -> TeamGlow.showBox = !TeamGlow.showBox);
         ui.text("Name through walls", left + 8, 82, Ui.TEXT);
         ui.toggle(left + w - 34, 80, TeamGlow.showName, () -> TeamGlow.showName = !TeamGlow.showName);
         ui.button(left, 104, w, "Turn all off", false, TeamGlow.GLOWING::clear);
         ui.button(left, 128, w, "Updates", Updater.available(), () -> minecraft.gui.setScreen(new UpdatesScreen(this)));
      } else {
         ui.round(left, 51, w - 70, 20, Ui.CARD);
         ui.button(left + w - 66, 51, 66, "+ Add", true, this::add);
      }
      super.extractRenderState(g, mouseX, mouseY, delta);
      if (tab == 3) return;

      List<Map.Entry<String, String>> list = players();
      int h = listH(), total = list.size() * ROW;
      scroll = Math.max(0, Math.min(Math.max(0, total - h), scroll));
      if (list.isEmpty()) ui.text("No players here yet", left + 8, 90, Ui.DIM);
      g.enableScissor(left, 78, left + w, 78 + h);
      int rowHits = ui.mark();
      for (int i = 0; i < list.size(); i++) {
         String key = list.get(i).getKey(), name = list.get(i).getValue();
         int y = 78 + i * ROW - scroll;
         if (y + ROW < 78 || y > 78 + h) continue;
         boolean on = TeamGlow.GLOWING.containsKey(key);
         Integer rgb = TeamGlow.GLOWING.getOrDefault(key, Saved.COLORS.get(key));
         ui.round(left, y + 2, w - 10, 40, Ui.CARD);
         ui.round(left + 10, y + 10, 24, 24, rgb == null ? Ui.OFF : 0xFF000000 | rgb);
         ui.text(font.plainSubstrByWidth(name, w - 130), left + 44, y + 10, on ? Ui.TEXT : Ui.DIM);
         ui.text(font.plainSubstrByWidth(status(key), w - 130), left + 44, y + 25, Ui.DIM);
         ui.toggle(left + w - 70, y + 16, on, () -> toggle(key, name));
         ui.button(left + w - 36, y + 12, 20, "x", false, () -> Saved.forget(key));
         ui.click(left + 10, y + 10, 24, 24, () -> cycle(key, name));
      }
      g.disableScissor();
      // Rows scrolled out of view must not take clicks.
      ui.clip(rowHits, 78, 78 + h);
      if (total > h) {
         int thumb = Math.max(16, h * h / total);
         int at = 78 + (int) ((long) (h - thumb) * scroll / (total - h));
         g.fill(left + w - 6, 78, left + w, 78 + h, 0x80000000);
         g.fill(left + w - 6, at, left + w, at + thumb, 0xFF4A6BC0);
      }
   }

   private void drag(double mouseY) {
      int h = listH(), total = players().size() * ROW;
      if (total <= h) return;
      int thumb = Math.max(16, h * h / total);
      double at = (mouseY - 78 - thumb / 2.0) / Math.max(1, h - thumb);
      scroll = (int) Math.max(0, Math.min(total - h, at * (total - h)));
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && tab != 3 && event.x() >= left + w - 8 && event.x() <= left + w + 2 && event.y() >= 78) {
         dragging = true;
         drag(event.y());
         return true;
      }
      if (event.button() == 0 && ui.press(event.x(), event.y())) return true;
      return super.mouseClicked(event, doubleClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (!dragging) return super.mouseDragged(event, dx, dy);
      drag(event.y());
      return true;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      dragging = false;
      return super.mouseReleased(event);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      scroll -= (int) (scrollY * 18);
      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
