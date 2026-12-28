package com.ic2port.fabric.v114.util;

import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** MC 1.15.2 button builder matching {@code Btn119.builder(...)} signatures. */
public final class Btn119 {
    private final Text message;
    private final ButtonWidget.PressAction onPress;
    private int x;
    private int y;
    private int width = 150;
    private int height = 20;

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
        return this;
    }

    public static Object tooltipOf(Text text) {
        return null;
    }

    public ButtonWidget build() {
        String label = this.message == null ? "" : this.message.asFormattedString();
        return new ButtonWidget(this.x, this.y, this.width, this.height, label, this.onPress);
    }
}
