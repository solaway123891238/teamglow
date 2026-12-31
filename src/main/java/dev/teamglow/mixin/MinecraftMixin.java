package dev.teamglow.mixin;

import dev.teamglow.TeamGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void teamglow$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (TeamGlow.colorFor(entity) != null) cir.setReturnValue(true);
    }
}
