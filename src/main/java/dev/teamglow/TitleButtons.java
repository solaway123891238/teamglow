package dev.teamglow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** A square icon button in the title and pause screens' icon row. */
public final class TitleButtons {
   private static Button button;

   private TitleButtons() {
   }

   /** Returns the button to add, or null if there is nothing to add. Also keeps the icon row centered. */
   public static Button create(Screen screen) {
      if (!(screen instanceof TitleScreen || screen instanceof PauseScreen)) return null;
      if (button != null && screen.children().contains(button)) {
         center(screen, button.getY());
         return null;
      }
      // Rows made only of square buttons; the fullest one is the icon row.
      Map<Integer, Integer> rows = new HashMap<>();
      int bottom = screen.height / 4 + 108;
      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget w && w.visible) {
            if (isSquare(w) && onlySquares(screen, w.getY())) rows.merge(w.getY(), 1, Integer::sum);
            if (w.getWidth() >= 90) bottom = Math.max(bottom, w.getY() + w.getHeight());
         }
      }
      int y = bottom + 4, most = 0;
      for (Map.Entry<Integer, Integer> row : rows.entrySet()) {
         if (row.getValue() > most) {
            most = row.getValue();
            y = row.getKey();
         }
      }
      int x = screen.width / 2 - 10;
      for (AbstractWidget w : squares(screen, y)) x = Math.max(x, w.getX() + 24);
      button = Button.builder(Component.empty(), b -> Minecraft.getInstance().gui.setScreen(new GlowScreen()))
         .bounds(x, y, 20, 20)
         .tooltip(Tooltip.create(Component.literal("TeamGlow")))
         .build();
      return button;
   }

   private static boolean isSquare(AbstractWidget w) {
      return w.getWidth() == 20 && w.getHeight() == 20;
   }

   private static boolean onlySquares(Screen screen, int y) {
      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget w && w.visible && !isSquare(w)
               && w.getY() < y + 20 && w.getY() + w.getHeight() > y) return false;
      }
      return true;
   }

   private static List<AbstractWidget> squares(Screen screen, int y) {
      List<AbstractWidget> out = new ArrayList<>();
      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget w && w.visible && isSquare(w) && w.getY() == y) out.add(w);
      }
      return out;
   }

   private static void center(Screen screen, int y) {
      List<AbstractWidget> row = squares(screen, y);
      if (row.isEmpty()) return;
      int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
      for (AbstractWidget w : row) {
         min = Math.min(min, w.getX());
         max = Math.max(max, w.getX() + 20);
      }
      int shift = (screen.width - (max - min)) / 2 - min;
      if (shift != 0) {
         for (AbstractWidget w : row) w.setX(w.getX() + shift);
      }
   }

   /** The icon is drawn from rectangles, because items cannot be drawn before a world loads. */
   public static void draw(Screen screen, GuiGraphicsExtractor g) {
      if (button == null || !screen.children().contains(button)) return;
      int x = button.getX(), y = button.getY();
      g.fill(x + 6, y + 2, x + 14, y + 10, 0xFF55FFFF);
      g.fill(x + 4, y + 10, x + 16, y + 18, 0xFF55FFFF);
      g.fill(x + 7, y + 3, x + 13, y + 9, 0xFF1B3A44);
      g.fill(x + 5, y + 11, x + 15, y + 17, 0xFF1B3A44);
      if (Updater.available()) g.fill(x + 14, y + 1, x + 19, y + 6, 0xFFFF4444);
   }
}
