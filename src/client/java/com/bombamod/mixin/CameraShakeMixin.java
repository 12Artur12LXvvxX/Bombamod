package com.bombamod.mixin;

import com.bombamod.effect.ScreenShakeEffect;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraShakeMixin {

	@Inject(method = "update", at = @At("TAIL"))
	private void bombamod$applyShake(CallbackInfo ci) {
		if (!ScreenShakeEffect.isActive()) {
			return;
		}
		Camera self = (Camera) (Object) this;
		float[] offset = ScreenShakeEffect.currentCameraOffset(1f);
		((CameraInvokerMixin) self).bombamod$setRotation(self.getYaw() + offset[0], self.getPitch() + offset[1]);
	}
}
