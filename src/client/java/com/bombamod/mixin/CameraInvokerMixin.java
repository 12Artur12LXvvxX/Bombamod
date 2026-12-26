package com.bombamod.mixin;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraInvokerMixin {

	@Invoker("setRotation")
	void bombamod$setRotation(float yaw, float pitch);
}
