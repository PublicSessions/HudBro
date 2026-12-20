package com.ciallo.mixin;

import com.ciallo.module.render.Nick;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Nick: replaces the local player's name on sign text.
 */
@Mixin(SignText.class)
public class MixinSignText {

    @Inject(method = "getMessages", at = @At("RETURN"), cancellable = true)
    private void hudbro$replaceNickInSign(boolean filtered, CallbackInfoReturnable<List<Component>> cir) {
        Nick nick = Nick.INSTANCE;
        if (nick == null || !nick.isEnabled() || !nick.shouldReplaceInSigns()) {
            return;
        }
        List<Component> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) {
            return;
        }

        List<Component> replaced = null;
        for (int i = 0; i < original.size(); i++) {
            Component text = original.get(i);
            if (text == null) {
                continue;
            }
            String value = text.getString();
            String processed = nick.replaceName(value);
            if (processed != null && !processed.equals(value)) {
                if (replaced == null) {
                    replaced = new ArrayList<>(original);
                }
                replaced.set(i, Component.literal(processed).setStyle(text.getStyle()));
            }
        }

        if (replaced != null) {
            cir.setReturnValue(replaced);
        }
    }
}
