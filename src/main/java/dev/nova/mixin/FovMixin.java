package dev.nova.mixin;

import dev.nova.Modules;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class FovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void nova$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        float p = Modules.ZOOM.progress;
        if (p < 0.001f) return;
        float factor = 1f + ((float) Modules.ZOOM.factor.value - 1f) * p;
        cir.setReturnValue(cir.getReturnValueF() / factor);
    }
}
