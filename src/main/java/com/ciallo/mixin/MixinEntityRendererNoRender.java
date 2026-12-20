package com.ciallo.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** NoRender shadow toggle needs remap for 26.3. Placeholder to keep build compiling. */
@Mixin(EntityRenderer.class)
public abstract class MixinEntityRendererNoRender {
}
