package dev.teamglow.mixin;

import dev.teamglow.TeamGlow;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void teamglow$color(CallbackInfoReturnable<Integer> cir) {
        Integer color = TeamGlow.colorFor((Entity) (Object) this);
        if (color != null) cir.setReturnValue(color);
    }

    // Some culling mods ask this method, not Minecraft.shouldEntityAppearGlowing,
    // before skipping an entity that is behind blocks.
    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void teamglow$notCulled(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide() && TeamGlow.colorFor(self) != null) cir.setReturnValue(true);
    }
}
