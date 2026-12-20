package com.ciallo.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import com.ciallo.module.Category;
import com.ciallo.setting.BooleanSetting;
import com.ciallo.setting.ColorSetting;
import com.ciallo.setting.NumberSetting;
import com.ciallo.setting.TextSetting;
import com.ciallo.util.MC;

public class KeystrokesHud extends AbstractHudModule {
    private final BooleanSetting showWASD = (BooleanSetting) this.m28(new BooleanSetting("ShowWASD", true));
    private final BooleanSetting showMouse = (BooleanSetting) this.m28(new BooleanSetting("ShowMouse", true));
    private final BooleanSetting showSpace = (BooleanSetting) this.m28(new BooleanSetting("ShowSpace", true));
    private final BooleanSetting shadow = (BooleanSetting) this.m28(new BooleanSetting("Shadow", true));
    private final ColorSetting pressedColor = (ColorSetting) this.m28(new ColorSetting("PressedColor", 0x80FFFFFF));
    private final ColorSetting backgroundColor = (ColorSetting) this.m28(new ColorSetting("BackgroundColor", 0x80000000));
    private final NumberSetting scale = (NumberSetting) this.m28(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.1));
    private final TextSetting labelW = (TextSetting) this.m28(new TextSetting("WText", "W", "Label for W key"));
    private final TextSetting labelA = (TextSetting) this.m28(new TextSetting("AText", "A", "Label for A key"));
    private final TextSetting labelS = (TextSetting) this.m28(new TextSetting("SText", "S", "Label for S key"));
    private final TextSetting labelD = (TextSetting) this.m28(new TextSetting("DText", "D", "Label for D key"));
    private final TextSetting labelLMB = (TextSetting) this.m28(new TextSetting("LMBText", "LMB", "Label for left click"));
    private final TextSetting labelRMB = (TextSetting) this.m28(new TextSetting("RMBText", "RMB", "Label for right click"));
    private final TextSetting labelSpace = (TextSetting) this.m28(new TextSetting("SpaceText", "-----", "Label for space"));

    public KeystrokesHud() {
        super("Keystrokes", "Shows pressed movement keys.", Category.HUD);
        this.setChinese("????");
        this.setChineseDescription("?????????/????");
        this.relX.setValue(0.01);
        this.relY.setValue(0.2);
    }

    @Override
    public int getWidth() {
        float s = scale.getFloat();
        return Math.round((18 * s * 3) + (2 * s * 2));
    }

    @Override
    public int getHeight() {
        float s = scale.getFloat();
        int h = 0;
        if (showWASD.getValue()) h += (int)(18*s)*2 + (int)(2*s)*2;
        if (showMouse.getValue()) h += (int)(18*s) + (int)(2*s);
        if (showSpace.getValue()) h += (int)(12*s);
        return Math.max(10, h);
    }

    @Override
    public void render(GuiGraphicsExtractor context, float tickDelta) {
        if (!this.isEnabled()) return;
        Minecraft mc = MC.getMc();
        if (mc.options == null || mc.getWindow() == null) return;

        int posX = getX();
        int posY = getY();
        float s = scale.getFloat();
        int keySize = (int) (18 * s);
        int spacing = (int) (2 * s);
        int mouseWidth = (int) (28 * s);
        int spaceWidth = (int) (58 * s);
        int spaceHeight = (int) (12 * s);

        context.pose().pushMatrix();
        context.pose().translate(posX, posY);

        int currentY = 0;
        if (showWASD.getValue()) {
            int wX = keySize + spacing;
            drawKey(context, labelW.getValue(), isKeyDown(mc.options.keyUp), wX, currentY, keySize, keySize);
            currentY += keySize + spacing;
            drawKey(context, labelA.getValue(), isKeyDown(mc.options.keyLeft), 0, currentY, keySize, keySize);
            drawKey(context, labelS.getValue(), isKeyDown(mc.options.keyDown), wX, currentY, keySize, keySize);
            drawKey(context, labelD.getValue(), isKeyDown(mc.options.keyRight), wX * 2, currentY, keySize, keySize);
            currentY += keySize + spacing;
        }
        if (showMouse.getValue()) {
            drawKey(context, labelLMB.getValue(), isKeyDown(mc.options.keyAttack), 0, currentY, mouseWidth, keySize);
            drawKey(context, labelRMB.getValue(), isKeyDown(mc.options.keyUse), mouseWidth + spacing, currentY, mouseWidth, keySize);
            currentY += keySize + spacing;
        }
        if (showSpace.getValue()) {
            drawKey(context, labelSpace.getValue(), isKeyDown(mc.options.keyJump), 0, currentY, spaceWidth, spaceHeight);
        }
        context.pose().popMatrix();
    }

    private void drawKey(GuiGraphicsExtractor context, String text, boolean pressed, int x, int y, int width, int height) {
        int color = pressed ? pressedColor.getColor() : backgroundColor.getColor();
        context.fill(x, y, x + width, y + height, color);
        int textW = MC.getMc().font.width(text);
        int textX = x + width / 2 - textW / 2;
        int textY = y + height / 2 - MC.getMc().font.lineHeight / 2;
        context.text(MC.getMc().font, text, textX, textY, 0xFFFFFFFF, shadow.getValue());
    }

    private boolean isKeyDown(net.minecraft.client.KeyMapping mapping) {
        return mapping != null && mapping.isDown();
    }
}
