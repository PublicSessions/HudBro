package com.ciallo.module.hud;

import com.ciallo.module.Category;
import com.ciallo.setting.BooleanSetting;
import com.ciallo.setting.ColorSetting;
import com.ciallo.setting.NumberSetting;
import com.ciallo.setting.TextSetting;
import com.ciallo.util.MC;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SneakHud extends AbstractHudModule {
    private final BooleanSetting showHud = (BooleanSetting) this.m28(new BooleanSetting("ShowHUD", true));
    private final BooleanSetting shadow = (BooleanSetting) this.m28(new BooleanSetting("Shadow", true));
    private final ColorSetting color = (ColorSetting) this.m28(new ColorSetting("Color", -1));
    private final NumberSetting scale = (NumberSetting) this.m28(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.1));
    private final TextSetting text = (TextSetting) this.m28(new TextSetting("Text", "Sneaking", "Display text"));

    public SneakHud() {
        super("Sneak", "Auto sneak and show sneak status.", Category.HUD);
        this.setChinese("自动潜行");
        this.setChineseDescription("开启后自动潜行，可显示潜行HUD");
        this.relX.setValue(0.01);
        this.relY.setValue(0.16);
    }

    public void onTick() {
        Minecraft mc = MC.getMc();
        if (mc.player == null || mc.options == null) return;
        // Apply sneak input while module is enabled.
        mc.options.keyShift.setDown(true);
    }

    @Override
    public void onDisable() {
        Minecraft mc = MC.getMc();
        if (mc.options != null && mc.options.keyShift != null) {
            mc.options.keyShift.setDown(false);
        }
    }

    @Override
    public int getWidth() {
        return Math.round(MC.getMc().font.width(getText()) * scale.getFloat());
    }

    @Override
    public int getHeight() {
        return Math.round(MC.getMc().font.lineHeight * scale.getFloat());
    }

    @Override
    public void render(GuiGraphicsExtractor context, float partialTicks) {
        if (!showHud.getValue()) return;
        String t = getText();
        context.pose().pushMatrix();
        context.pose().translate(getX(), getY());
        context.pose().scale(scale.getFloat(), scale.getFloat());
        context.text(MC.getMc().font, t, 0, 0, color.getColor(), shadow.getValue());
        context.pose().popMatrix();
    }

    private String getText() {
        return text.getValue();
    }
}
