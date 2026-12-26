package com.ic2port.fabric.v119.util;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
//? if >=1.19 {
import net.minecraft.text.TranslatableTextContent;
//?} else {
/*import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;*/
//?}

/** Unified {@link Text} construction and key extraction across 1.18.2 and 1.19.x. */
public final class Text119 {
    private Text119() { }

    public static MutableText literal(String text) {
        //? if >=1.19 {
        return Text.literal(text);
        //?} else {
        /*return new LiteralText(text);*/
        //?}
    }

    public static MutableText translatable(String key, Object... args) {
        //? if >=1.19 {
        return Text.translatable(key, args);
        //?} else {
        /*return new TranslatableText(key, args);*/
        //?}
    }

    public static Text empty() {
        //? if >=1.19 {
        return Text.empty();
        //?} else {
        /*return LiteralText.EMPTY;*/
        //?}
    }

    public static String translationKey(Text text) {
        if (text == null) return "";
        //? if >=1.19 {
        if (text.getContent() instanceof TranslatableTextContent translated) {
            return translated.getKey();
        }
        return "";
        //?} else {
        /*if (text instanceof TranslatableText translated) {
            return translated.getKey();
        }
        return "";*/
        //?}
    }
}
