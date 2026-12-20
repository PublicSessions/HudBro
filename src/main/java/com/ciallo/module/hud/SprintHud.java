package com.ciallo.module.hud;

import com.ciallo.module.Category;
import com.ciallo.setting.BooleanSetting;
import com.ciallo.setting.ColorSetting;
import com.ciallo.setting.NumberSetting;
import com.ciallo.setting.TextSetting;
import com.ciallo.util.MC;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SprintHud extends AbstractHudModule {
    private final BooleanSetting showHud = (BooleanSetting) this.m28(new BooleanSetting("ShowHUD", true));
    private final BooleanSetting shadow = (BooleanSetting) this.m28(new BooleanSetting("Shadow", true));
    private final ColorSetting color = (ColorSetting) this.m28(new ColorSetting("Color", -1));
    private final NumberSetting scale = (NumberSetting) this.m28(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.1));
    private final TextSetting text = (TextSetting) this.m28(new TextSetting("Text", "Sprinting", "Display text"));

    public SprintHud() {
        super("Sprint", "Auto sprint and show sprint status.", Category.HUD);
        this.setChinese("自动疾跑");
        this.setChineseDescription("开启后自动疾跑，可显示疾跑HUD");
        this.relX.setValue(0.01);
        this.relY.setValue(0.14);
    }

    public void onTick() {
        Minecraft mc = MC.getMc();
        if (mc.player == null) return;
        if (!mc.player.isShiftKeyDown()
                && !mc.player.isUsingItem()
                && mc.player.input != null
                && mc.player.input.hasForwardImpulse()
                && !mc.player.horizontalCollision) {
            mc.player.setSprinting(true);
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
