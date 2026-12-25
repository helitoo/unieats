package com.example.unieats.helpers;

import java.text.Normalizer;
import java.util.Locale;

public final class TextHelper {

    private TextHelper() {
    }

    /** Lower-case text without Vietnamese accents: "Cơm Tấm" -> "com tam". */
    public static String removeAccents(String text) {
        if (text == null) return "";
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }
}
