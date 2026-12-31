package dev.teamglow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Rounded, flat widgets drawn by hand. Click areas are rebuilt every frame. */
final class Ui {
   static final int BG = 0xF213151D, CARD = 0xFF1F2231, HOVER = 0xFF2A2E42;
   static final int ACCENT = 0xFF8B7CFF, ON = 0xFF45D6A0, OFF = 0xFF454A60, TEXT = 0xFFF2F3F8, DIM = 0xFF8E93AA;

   private record Hit(int x, int y, int w, int h, Runnable action) {}
   private final List<Hit> hits = new ArrayList<>();
   GuiGraphicsExtractor g;
   Font font;
   int mx, my;

   void begin(GuiGraphicsExtractor graphics, Font f, int mouseX, int mouseY) {
      hits.clear();
      g = graphics;
      font = f;
      mx = mouseX;
      my = mouseY;
   }

   void round(int x, int y, int w, int h, int color) {
      g.fill(x + 3, y, x + w - 3, y + h, color);
      g.fill(x + 1, y + 1, x + 3, y + h - 1, color);
      g.fill(x + w - 3, y + 1, x + w - 1, y + h - 1, color);
      g.fill(x, y + 3, x + 1, y + h - 3, color);
      g.fill(x + w - 1, y + 3, x + w, y + h - 3, color);
   }

   boolean over(int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   void text(String s, int x, int y, int color) {
      g.text(font, s, x, y, color);
   }

   void click(int x, int y, int w, int h, Runnable action) {
      hits.add(new Hit(x, y, w, h, action));
   }

   void button(int x, int y, int w, String label, boolean active, Runnable action) {
      round(x, y, w, 20, active ? ACCENT : over(x, y, w, 20) ? HOVER : CARD);
      g.centeredText(font, Component.literal(label), x + w / 2, y + 6, TEXT);
      click(x, y, w, 20, action);
   }

   void toggle(int x, int y, boolean on, Runnable action) {
      round(x, y, 26, 12, on ? ON : OFF);
      round(on ? x + 15 : x + 1, y + 1, 10, 10, TEXT);
      click(x, y, 26, 12, action);
   }

   boolean press(double x, double y) {
      for (Hit hit : hits) {
         if (x >= hit.x() && x < hit.x() + hit.w() && y >= hit.y() && y < hit.y() + hit.h()) {
            hit.action().run();
            return true;
         }
      }
      return false;
   }
}
