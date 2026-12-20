package com.ciallo.mixin;

import net.minecraft.client.renderer.Lightmap;
import org.spongepowered.asm.mixin.Mixin;

/**
 * NoRender darkness toggle needs remap for 26.3 Lightmap pipeline.
 * Kept as placeholder (no-op) so build can proceed.
 */
@Mixin(Lightmap.class)
public class MixinLightTextureNoRender {
}
