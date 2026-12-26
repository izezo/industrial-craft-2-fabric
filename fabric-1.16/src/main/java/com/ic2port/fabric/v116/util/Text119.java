package com.ic2port.fabric.v116.util;

import net.minecraft.text.LiteralText;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

/** MC 1.16.5 {@link Text} construction and key extraction matching Text119 signatures. */
public final class Text119 {
    private Text119() { }

    public static MutableText literal(String text) {
        return new LiteralText(text);
    }

    public static MutableText translatable(String key, Object... args) {
        return new TranslatableText(key, args);
    }

    public static Text empty() {
        return LiteralText.EMPTY;
    }

    public static String translationKey(Text text) {
        if (text == null) return "";
        if (text instanceof TranslatableText) { TranslatableText translated = (TranslatableText) (text); 
            return translated.getKey();
        }
        return "";
    }
}
