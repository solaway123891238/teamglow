package dev.teamglow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Rounded, flat widgets drawn by hand. Click areas are rebuilt every frame. */
final class Ui {
   static final int BG = 0xF21E1A24, CARD = 0xFF2B2533, HOVER = 0xFF3A3245;
   static final int ACCENT = 0xFFD9772B, ON = 0xFFFFB866, OFF = 0xFF4A4452, TEXT = 0xFFF7F1EA, DIM = 0xFFAFA4B3;
   private static final int PICKED = 0xFF4A3524;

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

   /** Solid rounded box. The main panel gets an orange stripe along the top. */
   void round(int x, int y, int w, int h, int color) {
      box(x, y, w, h, color == BG ? 6 : 4, color == ACCENT ? PICKED : color);
      if (color == BG) g.fill(x + 6, y, x + w - 6, y + 2, ACCENT);
   }

   private void box(int x, int y, int w, int h, int r, int color) {
      r = Math.min(r, Math.min(w, h) / 2);
      for (int i = 0; i < r; i++) {
         double d = r - i - 0.5;
         int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
         g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
         g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
      }
      g.fill(x, y + r, x + w, y + h - r, color);
   }

   void divider(int x, int y, int w) {
      g.fill(x, y, x + w, y + 1, OFF);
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
      boolean hover = over(x, y, w, 20);
      box(x, y, w, 20, 6, active ? (hover ? 0xFFEB8A3D : ACCENT) : hover ? 0xFF554A63 : 0xFF3A3245);
      g.centeredText(font, Component.literal(small(label)), x + w / 2, y + 6, TEXT);
      click(x, y, w, 20, action);
   }

   /** A sliding switch. */
   void toggle(int x, int y, boolean on, Runnable action) {
      box(x, y, 26, 12, 6, on ? ACCENT : OFF);
      box(x + (on ? 16 : 2), y + 2, 8, 8, 4, TEXT);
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
