package com.rainy.nexus.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class Text {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder().character('&').hexColors().build();

    private Text() {}

    /** Chat text. Supports &a codes and &#RRGGBB hex colours. */
    public static Component raw(String s) {
        return LEGACY.deserialize(s);
    }

    /** Item text. Italics off unless the string asks for them. */
    public static Component c(String s) {
        return LEGACY.deserialize(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
