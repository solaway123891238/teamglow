package dev.teamglow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Map;

/** Every color at once; click one to use it. */
public class ColorScreen extends Screen {
   private final Screen parent;
   private final String key, name;
   private final Ui ui = new Ui();

   ColorScreen(Screen parent, String key, String name) {
      super(Component.literal("Glow color"));
      this.parent = parent;
      this.key = key;
      this.name = name;
   }

   private void choose(int rgb) {
      TeamGlow.NAMES.put(key, name);
      Saved.COLORS.put(key, rgb);
      TeamGlow.GLOWING.put(key, rgb);
      onClose();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      int cols = 5, cell = 36;
      int rows = (TeamGlow.COLORS.size() + cols - 1) / cols;
      int w = cols * cell + 16, h = rows * cell + 56;
      int x = (width - w) / 2, y = (height - h) / 2;
      ui.begin(g, font, mouseX, mouseY);
      ui.round(x, y, w, h, Ui.BG);
      ui.text(font.plainSubstrByWidth(name, w - 50), x + 10, y + 11, Ui.TEXT);
      ui.button(x + w - 30, y + 5, 22, "x", false, this::onClose);
      Integer current = Saved.COLORS.get(key);
      String hovered = "Pick a color";
      int i = 0;
      for (Map.Entry<String, Integer> color : TeamGlow.COLORS.entrySet()) {
         int cx = x + 8 + i % cols * cell, cy = y + 32 + i / cols * cell;
         int rgb = color.getValue();
         boolean over = ui.over(cx + 2, cy + 2, 32, 32);
         if (over) hovered = color.getKey().replace('_', ' ');
         if (over || current != null && current == rgb) g.fill(cx, cy, cx + 36, cy + 36, 0xFFFFFFFF);
         g.fill(cx + 2, cy + 2, cx + 34, cy + 34, 0xFF000000 | rgb);
         ui.click(cx + 2, cy + 2, 32, 32, () -> choose(rgb));
         i++;
      }
      ui.text(hovered, x + 10, y + h - 16, Ui.TEXT);
      super.extractRenderState(g, mouseX, mouseY, delta);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && ui.press(event.x(), event.y())) return true;
      return super.mouseClicked(event, doubleClick);
   }

   @Override
   public void onClose() {
      minecraft.gui.setScreen(parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
