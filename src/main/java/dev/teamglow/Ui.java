package dev.teamglow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Rounded, flat widgets drawn by hand. Click areas are rebuilt every frame. */
final class Ui {
   static final int BG = 0xD815171C, CARD = 0xC01B1C21, HOVER = 0xE0272A33;
   static final int ACCENT = 0xFF4A6BC0, ON = 0xFF86A8F0, OFF = 0xFF454850, TEXT = 0xFFF0F1F5, DIM = 0xFF9A9DA8;
   private static final int FRAME = 0xFF3A3D45, LINE = 0xFF2C2E35, BLUE = 0xFF38508C, PICKED = 0xC0223054;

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

   /** Flat square box; panels and cards get a thin border. */
   void round(int x, int y, int w, int h, int color) {
      int edge = color == BG ? FRAME : color == CARD ? LINE : color == HOVER || color == ACCENT ? BLUE : 0;
      g.fill(x, y, x + w, y + h, color == ACCENT ? PICKED : color);
      if (edge != 0) border(x, y, w, h, edge);
   }

   private void border(int x, int y, int w, int h, int color) {
      g.fill(x, y, x + w, y + 1, color);
      g.fill(x, y + h - 1, x + w, y + h, color);
      g.fill(x, y + 1, x + 1, y + h - 1, color);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
   }

   void divider(int x, int y, int w) {
      g.fill(x, y, x + w, y + 1, LINE);
   }

   boolean over(int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

   static String small(String s) {
      StringBuilder out = new StringBuilder(s.length());
      for (char c : s.toCharArray()) {
         char l = Character.toLowerCase(c);
         out.append(l >= 'a' && l <= 'z' ? SMALL.charAt(l - 'a') : c);
      }
      return out.toString();
   }

   /** Grey detail lines stay normal; everything else is small caps. */
   void text(String s, int x, int y, int color) {
      g.text(font, color == DIM ? s : small(s), x, y, color);
   }

   void click(int x, int y, int w, int h, Runnable action) {
      hits.add(new Hit(x, y, w, h, action));
   }

   void button(int x, int y, int w, String label, boolean active, Runnable action) {
      g.fill(x, y, x + w, y + 20, active ? PICKED : over(x, y, w, 20) ? HOVER : CARD);
      border(x, y, w, 20, BLUE);
      g.centeredText(font, Component.literal(small(label)), x + w / 2, y + 6, active ? ON : TEXT);
      click(x, y, w, 20, action);
   }

   void toggle(int x, int y, boolean on, Runnable action) {
      g.fill(x, y - 1, x + 26, y + 13, on ? PICKED : CARD);
      border(x, y - 1, 26, 14, on ? BLUE : FRAME);
      g.centeredText(font, Component.literal(small(on ? "on" : "off")), x + 13, y + 2, on ? ON : DIM);
      click(x, y - 1, 26, 14, action);
   }

   int mark() {
      return hits.size();
   }

   /** Trims the click areas added since mark() to the given height range. */
   void clip(int from, int top, int bottom) {
      for (int i = from; i < hits.size(); i++) {
         Hit hit = hits.get(i);
         int y1 = Math.max(hit.y(), top), y2 = Math.min(hit.y() + hit.h(), bottom);
         hits.set(i, new Hit(hit.x(), y1, hit.w(), Math.max(0, y2 - y1), hit.action()));
      }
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
