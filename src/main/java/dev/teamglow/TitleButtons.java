package dev.teamglow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

   /** Returns the button to add, or null. Also keeps the Solare buttons in a centered row under the menu. */
   public static Button create(Screen screen) {
      if (!(screen instanceof TitleScreen || screen instanceof PauseScreen)) return null;
      Button added = null;
      if (button == null || !screen.children().contains(button)) {
         // The hidden tag lets the other Solare mods find this button and share one row.
         button = Button.builder(Component.literal(" ").withStyle(s -> s.withInsertion("solare:1")),
               b -> Minecraft.getInstance().gui.setScreen(new GlowScreen()))
            .bounds(0, 0, 20, 20)
            .tooltip(Tooltip.create(Component.literal("TeamGlow")))
            .build();
         added = button;
      }
      arrange(screen, added);
      return added;
   }

   private static String tag(AbstractWidget w) {
      String tag = w.getMessage().getStyle().getInsertion();
      return tag != null && tag.startsWith("solare:") ? tag : null;
   }

   private static void arrange(Screen screen, AbstractWidget added) {
      int center = screen.width / 2;
      int bottom = screen.height / 4 + 48;
      List<AbstractWidget> row = new ArrayList<>();
      if (added != null) row.add(added);
      for (GuiEventListener child : screen.children()) {
         if (!(child instanceof AbstractWidget w) || !w.visible) continue;
         if (tag(w) != null) {
            row.add(w);
         } else if (Math.abs(w.getX() + w.getWidth() / 2 - center) <= 102 && w.getWidth() < 250
               && w.getY() < screen.height - 40) {
            // Only the middle column counts, so side panels from other mods are ignored.
            bottom = Math.max(bottom, w.getY() + w.getHeight());
         }
      }
      row.sort(Comparator.comparing(w -> tag(w)));
      int x = center - (row.size() * 24 - 4) / 2;
      int y = Math.min(bottom + 4, screen.height - 24);
      for (AbstractWidget w : row) {
         w.setX(x);
         w.setY(y);
         x += 24;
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
