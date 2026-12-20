package com.ciallo.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * ViewModel swing-speed hook. Disabled for 26.3 pending remap (LivingEntity swing internals changed).
 */
@Mixin(LivingEntity.class)
public class MixinLivingEntitySwing {
}
