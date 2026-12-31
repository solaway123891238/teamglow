package dev.teamglow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/** Settings and update notice in the bottom right of the title screen. */
public final class TitleButtons {
   private static Button settings, updates;

   private TitleButtons() {
   }

   /** Returns new buttons to add, or null if there is nothing to add. */
   public static Button[] create(Screen screen) {
      if (!(screen instanceof TitleScreen)) return null;
      if (updates != null && screen.children().contains(updates)) {
         updates.setMessage(label());
         return null;
      }
      int y = screen.height - 60;
      settings = Button.builder(Component.literal("TeamGlow"), b -> Minecraft.getInstance().gui.setScreen(new GlowScreen()))
         .bounds(screen.width - 168, y, 68, 20).build();
      updates = Button.builder(label(), b -> Minecraft.getInstance().gui.setScreen(new UpdatesScreen(screen)))
         .bounds(screen.width - 96, y, 92, 20).build();
      return new Button[] { settings, updates };
   }

   private static Component label() {
      return Component.literal(Updater.available() ? "§eNew update!" : "Updates");
   }
}
