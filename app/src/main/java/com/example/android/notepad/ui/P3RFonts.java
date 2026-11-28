package com.example.android.notepad.ui;

import android.graphics.Typeface;

import java.util.HashMap;
import java.util.Map;

/**
 * P3R 风格字体：英文标题使用随应用打包的 Anton（SIL OFL 授权），
 * 缺字时自动回退到系统字体。
 */
public final class P3RFonts {

    private static final Map<String, Typeface> CACHE = new HashMap<String, Typeface>();

    private P3RFonts() {
    }

    public static Typeface display(android.content.Context context) {
        Typeface cached = CACHE.get("display");
        if (cached != null) {
            return cached;
        }
        Typeface typeface = null;
        try {
            typeface = Typeface.createFromAsset(context.getAssets(), "fonts/anton.ttf");
        } catch (RuntimeException ignored) {
            // 字体缺失时回退
        }
        if (typeface == null) {
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        }
        CACHE.put("display", typeface);
        return typeface;
    }

    public static Typeface body(android.content.Context context) {
        Typeface cached = CACHE.get("body");
        if (cached != null) {
            return cached;
        }
        Typeface typeface = Typeface.create("sans-serif", Typeface.NORMAL);
        CACHE.put("body", typeface);
        return typeface;
    }
}
