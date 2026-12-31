package dev.teamglow.mixin;

import dev.teamglow.Saved;
import dev.teamglow.TitleButtons;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
   @Shadow
   protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void teamglow$titleButtons(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
      Screen self = (Screen) (Object) this;
      // Only these menus mean the player really left. A server transfer shows neither.
      if (self instanceof TitleScreen || self instanceof JoinMultiplayerScreen) Saved.left();
      Button title = TitleButtons.create(self);
      if (title != null) this.addRenderableWidget(title);
      TitleButtons.draw(self, g);
   }
}
