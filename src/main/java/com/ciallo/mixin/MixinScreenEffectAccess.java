package com.ciallo.mixin;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(ScreenEffectRenderer.class)
public interface MixinScreenEffectAccess {}
