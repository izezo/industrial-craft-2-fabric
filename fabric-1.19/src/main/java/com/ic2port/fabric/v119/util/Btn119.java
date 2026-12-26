package com.ic2port.fabric.v119.util;

import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Compatibility builder mirroring MC 1.19.3+ {@code ButtonWidget.builder(...)}
 * across 1.18.2, 1.19.2, and 1.19.4.
 */
public final class Btn119 {
    private final Text message;
    private final ButtonWidget.PressAction onPress;
    private int x;
    private int y;
    private int width = 150;
    private int height = 20;
    //? if >=1.19.3 {
    private net.minecraft.client.gui.tooltip.Tooltip tooltip;
    //?}

    private Btn119(Text message, ButtonWidget.PressAction onPress) {
        this.message = message;
        this.onPress = onPress;
    }

    public static Btn119 builder(Text message, ButtonWidget.PressAction onPress) {
        return new Btn119(message, onPress);
    }

    public Btn119 position(int x, int y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public Btn119 size(int width, int height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public Btn119 dimensions(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        return this;
    }

    public Btn119 tooltip(Object tooltip) {
        //? if >=1.19.3 {
        if (tooltip instanceof net.minecraft.client.gui.tooltip.Tooltip t) {
            this.tooltip = t;
        }
        //?}
        return this;
    }

    public static Object tooltipOf(Text text) {
        //? if >=1.19.3 {
        return net.minecraft.client.gui.tooltip.Tooltip.of(text);
        //?} else {
        /*return null;*/
        //?}
    }

    public ButtonWidget build() {
        //? if >=1.19.3 {
        ButtonWidget.Builder b = ButtonWidget.builder(this.message, this.onPress)
                .dimensions(this.x, this.y, this.width, this.height);
        if (this.tooltip != null) b.tooltip(this.tooltip);
        return b.build();
        //?} else {
        /*return new ButtonWidget(this.x, this.y, this.width, this.height, this.message, this.onPress);*/
        //?}
    }
}
