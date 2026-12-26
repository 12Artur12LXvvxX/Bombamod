package com.bombamod.mixin;

import com.bombamod.effect.ScreenShakeEffect;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dokleja bardzo delikatny, czysto wizualny "shake" kamery na WLASNYM kliencie
 * gracza, u ktorego dobiegla konca bomba. Nie modyfikuje ruchu postaci ani
 * sterowania - tylko kat patrzenia renderowanej kamery.
 *
 * Jesli po aktualizacji Minecrafta nazwa/sygnatura metody "update" w klasie
 * Camera ulegnie zmianie, wystarczy poprawic "method" ponizej.
 */
// Mixin "udaje" ze dziedziczy po Camera wylacznie po to, zeby javac pozwolil
// wywolac chronione (protected) setRotation() ponizej - przy faktycznym
// wplataniu bytecode'u przez Mixin to sztuczne "extends" jest usuwane.
@Mixin(Camera.class)
public abstract class CameraShakeMixin extends Camera {

	@Inject(method = "update", at = @At("TAIL"))
	private void bombamod$applyShake(CallbackInfo ci) {
		if (!ScreenShakeEffect.isActive()) {
			return;
		}
		float[] offset = ScreenShakeEffect.currentCameraOffset(1f);
		this.setRotation(this.getYaw() + offset[0], this.getPitch() + offset[1]);
	}
}
