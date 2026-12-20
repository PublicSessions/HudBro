package com.ciallo.mixin;

import com.ciallo.module.render.CameraOverriddenEntity;
import com.ciallo.module.render.FreeLook;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FreeLook: points the camera at the free look rotation instead of the body's.
 */
@Mixin(Camera.class)
public abstract class MixinCameraFreeLook {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    /**
     * 26.3: Camera#alignWithEntity stores entity rotation and positions the camera via move(),
     * so override rotation after alignWithEntity.
     */
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void hudbro$applyFreeLookRotation(float tickDelta, CallbackInfo ci) {
        FreeLook module = FreeLook.INSTANCE;
        if (module == null || !module.isFreeLooking()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof LocalPlayer player)) return;
        CameraOverriddenEntity overridden = (CameraOverriddenEntity) player;
        this.setRotation(overridden.freelook$getCameraYaw(), overridden.freelook$getCameraPitch());
    }
}
