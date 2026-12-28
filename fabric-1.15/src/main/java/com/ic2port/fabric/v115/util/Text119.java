package com.ic2port.fabric.v115.util;

import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

/** MC 1.15.2 {@link Text} construction and key extraction matching Text119 signatures. */
public final class Text119 {
    private Text119() { }

    public static Text literal(String text) {
        return new LiteralText(text);
    }

    public static Text translatable(String key, Object... args) {
        return new TranslatableText(key, args);
    }

    public static Text empty() {
        return new LiteralText("");
    }

    public static String translationKey(Text text) {
        if (text == null) return "";
        if (text instanceof TranslatableText) {
            return ((TranslatableText) text).getKey();
        }
        return "";
    }
}
