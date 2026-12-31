package dev.teamglow;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** A square icon button in the title screen's icon row. */
public final class TitleButtons {
   private static Button button;

   private TitleButtons() {
   }

   /** Returns the button to add, or null if there is nothing to add. */
   public static Button create(Screen screen) {
      if (!(screen instanceof TitleScreen) || button != null && screen.children().contains(button)) return null;
      // Find the row with the most square buttons and go to the right end of it.
      Map<Integer, int[]> rows = new HashMap<>();
      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget w && w.visible && w.getWidth() == 20 && w.getHeight() == 20) {
            int[] row = rows.computeIfAbsent(w.getY(), k -> new int[2]);
            row[0]++;
            row[1] = Math.max(row[1], w.getX() + 24);
         }
      }
      int x = screen.width / 2 + 104, y = screen.height / 4 + 132, most = 1;
      for (Map.Entry<Integer, int[]> row : rows.entrySet()) {
         if (row.getValue()[0] > most) {
            most = row.getValue()[0];
            x = row.getValue()[1];
            y = row.getKey();
         }
      }
      button = Button.builder(Component.empty(), b -> Minecraft.getInstance().gui.setScreen(new GlowScreen()))
         .bounds(x, y, 20, 20)
         .tooltip(Tooltip.create(Component.literal("TeamGlow")))
         .build();
      return button;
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
