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
   private static final String[] TABS = {"Players", "Display", "GitHub"};
   private final Ui ui = new Ui();
   private int tab, scroll, left, top, w, h;
   private String typed = "";

   public GlowScreen() {
      super(Component.literal("TeamGlow"));
   }

   @Override
   protected void init() {
      w = Math.min(420, width - 16);
      h = Math.min(300, height - 16);
      left = (width - w) / 2;
      top = (height - h) / 2;
      if (tab == 1) return;
      if (tab == 2 && typed.isEmpty()) typed = Updater.repo();
      EditBox box = new EditBox(font, left + 12, top + 58, w - 92, 20, Component.literal(tab == 0 ? "Player name" : "owner/repo"));
      box.setMaxLength(100);
      box.setValue(typed);
      box.setResponder(text -> typed = text);
      addRenderableWidget(box);
   }

   private void show(int next) {
      GlowScreen screen = new GlowScreen();
      screen.tab = next;
      minecraft.gui.setScreen(screen);
   }

   private Map<String, String> players() {
      Map<String, String> found = new LinkedHashMap<>();
      for (String key : TeamGlow.GLOWING.keySet()) found.put(key, TeamGlow.NAMES.getOrDefault(key, key));
      if (minecraft.player != null) {
         PlayerTeam team = minecraft.player.getTeam();
         if (team != null) {
            for (String name : team.getPlayers()) found.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
         }
      }
      return found;
   }

   private String status(String key) {
      if (minecraft.level == null || minecraft.player == null) return "";
      for (Player other : minecraft.level.players()) {
         if (other.getScoreboardName().toLowerCase(Locale.ROOT).equals(key)) {
            return Math.round(minecraft.player.distanceTo(other)) + "m away";
         }
      }
      BlockPos pos = TeamGlow.LAST_SEEN.get(key);
      return pos == null ? "not seen" : "last seen " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
   }

   // Next color after the current one, wrapping around.
   private void cycle(String key) {
      List<Integer> colors = new ArrayList<>(TeamGlow.COLORS.values());
      Integer current = TeamGlow.GLOWING.get(key);
      if (current != null) TeamGlow.GLOWING.put(key, colors.get((colors.indexOf(current) + 1) % colors.size()));
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      ui.begin(g, font, mouseX, mouseY);
      ui.round(left, top, w, h, Ui.BG);
      ui.text("TeamGlow", left + 12, top + 12, Ui.TEXT);
      ui.button(left + w - 30, top + 6, 22, "x", false, this::onClose);
      int tabWidth = (w - 24) / TABS.length;
      for (int i = 0; i < TABS.length; i++) {
         int index = i;
         ui.button(left + 12 + i * tabWidth, top + 30, tabWidth - 4, TABS[i], tab == i, () -> show(index));
      }

      if (tab == 0) {
         ui.button(left + w - 74, top + 58, 62, "Add", true, () -> {
            String name = typed.trim();
            if (!name.matches("[A-Za-z0-9_.]{1,32}")) return;
            TeamGlow.set(name, "red");
            show(0);
         });
         List<Map.Entry<String, String>> list = new ArrayList<>(players().entrySet());
         int visible = Math.max(1, (h - 92) / 32);
         scroll = Math.max(0, Math.min(scroll, list.size() - visible));
         for (int i = 0; i < visible && scroll + i < list.size(); i++) {
            String key = list.get(scroll + i).getKey();
            String name = list.get(scroll + i).getValue();
            Integer rgb = TeamGlow.GLOWING.get(key);
            int y = top + 84 + i * 32;
            ui.round(left + 12, y, w - 24, 28, Ui.CARD);
            ui.round(left + 18, y + 6, 16, 16, rgb == null ? Ui.OFF : 0xFF000000 | rgb);
            ui.click(left + 18, y + 6, 16, 16, () -> cycle(key));
            ui.text(name, left + 42, y + 5, Ui.TEXT);
            ui.text(status(key), left + 42, y + 16, Ui.DIM);
            ui.toggle(left + w - 46, y + 8, rgb != null, () -> {
               if (rgb == null) TeamGlow.set(name, "red");
               else TeamGlow.GLOWING.remove(key);
            });
         }
         if (list.isEmpty()) ui.text("Type a name above and press Add", left + 12, top + 92, Ui.DIM);
         else ui.text("Click a color square to change it", left + 12, top + h - 12, Ui.DIM);
      } else if (tab == 1) {
         ui.text("Box through walls", left + 14, top + 66, Ui.TEXT);
         ui.toggle(left + w - 40, top + 64, TeamGlow.showBox, () -> TeamGlow.showBox = !TeamGlow.showBox);
         ui.text("Name through walls", left + 14, top + 90, Ui.TEXT);
         ui.toggle(left + w - 40, top + 88, TeamGlow.showName, () -> TeamGlow.showName = !TeamGlow.showName);
         ui.button(left + 12, top + 112, w - 24, "Clear all glows", false, TeamGlow.GLOWING::clear);
      } else {
         ui.button(left + w - 74, top + 58, 62, "Check", true, () -> Updater.check(typed));
         ui.text(font.plainSubstrByWidth(Updater.status(), w - 28), left + 14, top + 88, Ui.DIM);
         ui.text("Auto update on startup", left + 14, top + 112, Ui.TEXT);
         ui.toggle(left + w - 40, top + 110, Updater.auto(), () -> Updater.setAuto(!Updater.auto()));
      }
      super.extractRenderState(g, mouseX, mouseY, delta);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && ui.press(event.x(), event.y())) return true;
      return super.mouseClicked(event, doubleClick);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      scroll -= (int) Math.signum(scrollY);
      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
