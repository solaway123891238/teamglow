package dev.teamglow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Version, update status and the latest release notes. */
public class UpdatesScreen extends Screen {
   private final Screen parent;
   private final Ui ui = new Ui();
   private int scroll;

   public UpdatesScreen(Screen parent) {
      super(Component.literal("TeamGlow updates"));
      this.parent = parent;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      int w = Math.min(360, width - 16), h = Math.min(220, height - 16);
      int x = (width - w) / 2, y = (height - h) / 2;
      ui.begin(g, font, mouseX, mouseY);
      ui.round(x, y, w, h, Ui.BG);
      ui.text("TeamGlow updates", x + 12, y + 12, Ui.TEXT);
      ui.button(x + w - 34, y + 6, 22, "x", false, this::onClose);
      ui.divider(x + 12, y + 30, w - 24);
      ui.text("Version " + Updater.version(), x + 12, y + 38, Ui.TEXT);
      ui.text(font.plainSubstrByWidth(Updater.status(), w - 24), x + 12, y + 52, Ui.DIM);

      java.util.List<String> lines = new java.util.ArrayList<>();
      for (String raw : Updater.notes().split("\\R")) {
         String rest = raw.strip();
         while (!rest.isEmpty()) {
            String part = font.plainSubstrByWidth(rest, w - 24);
            if (part.isEmpty()) break;
            lines.add(part);
            rest = rest.substring(part.length()).strip();
         }
      }
      int visible = Math.max(1, (h - 104) / 11);
      scroll = Math.max(0, Math.min(scroll, lines.size() - visible));
      for (int i = 0; i < visible && scroll + i < lines.size(); i++) {
         ui.text(lines.get(scroll + i), x + 12, y + 70 + i * 11, Ui.DIM);
      }
      ui.button(x + 12, y + h - 28, w - 24, "Update", Updater.available(), Updater::press);
      super.extractRenderState(g, mouseX, mouseY, delta);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && ui.press(event.x(), event.y())) return true;
      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      scroll -= (int) Math.signum(scrollY);
      return true;
   }

   public void onClose() {
      minecraft.gui.setScreen(parent);
   }
}
