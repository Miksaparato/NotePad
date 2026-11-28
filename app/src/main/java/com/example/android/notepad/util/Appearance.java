package com.example.android.notepad.util;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.View;

import com.example.android.notepad.R;

import java.util.HashMap;
import java.util.Map;

/**
 * 外观相关工具：
 * - 背景只作为“当前笔记”的属性，保存到 notes.background；
 * - 字体是全局偏好，保存到 SharedPreferences。
 */
public final class Appearance {

    private static final String PREFS = "notepad_appearance";
    private static final String KEY_FONT = "font";

    /**
     * 背景只保留低饱和的淡色纯色，顺序与数据库中的 background 序号一致。
     */
    public static final int[] BACKGROUNDS = new int[] {
            R.drawable.bg_theme_cream,
            R.drawable.bg_theme_blue,
            R.drawable.bg_theme_mint,
            R.drawable.bg_theme_gray,
            R.drawable.bg_theme_lilac
    };

    public static final int DEFAULT_BACKGROUND = 0;

    public static final String[] FONT_KEYS = new String[] {
            "sans-serif",
            "serif",
            "monospace",
            "sans-serif-light",
            "sans-serif-condensed"
    };

    private static final Map<Integer, Typeface> FONT_CACHE = new HashMap<Integer, Typeface>();

    private Appearance() {
    }

    public static int[] backgroundNames() {
        return new int[] {
                R.string.bg_name_cream,
                R.string.bg_name_blue,
                R.string.bg_name_mint,
                R.string.bg_name_gray,
                R.string.bg_name_lilac
        };
    }

    public static int[] fontNames() {
        return new int[] {
                R.string.font_name_default,
                R.string.font_name_serif,
                R.string.font_name_mono,
                R.string.font_name_light,
                R.string.font_name_condensed
        };
    }

    public static int getFont(Context context) {
        return clamp(prefs(context).getInt(KEY_FONT, 0), FONT_KEYS.length);
    }

    public static void setFont(Context context, int index) {
        prefs(context).edit().putInt(KEY_FONT, clamp(index, FONT_KEYS.length)).apply();
    }

    public static Typeface typeface(Context context) {
        int index = getFont(context);
        Typeface typeface = FONT_CACHE.get(index);
        if (typeface == null) {
            typeface = Typeface.create(FONT_KEYS[index], Typeface.NORMAL);
            FONT_CACHE.put(index, typeface);
        }
        return typeface;
    }

    public static Typeface titleTypeface(Context context) {
        return Typeface.create(typeface(context), Typeface.BOLD);
    }

    public static int clampBackground(int index) {
        return clamp(index, BACKGROUNDS.length);
    }

    /**
     * 主页面 / 分类页等固定使用默认背景，不受某条笔记背景影响。
     */
    public static void applyDefaultBackground(Activity activity) {
        View root = activity.findViewById(R.id.root);
        if (root != null) {
            root.setBackgroundResource(BACKGROUNDS[DEFAULT_BACKGROUND]);
        }
    }

    /**
     * 笔记编辑器按当前笔记的 background 序号设置页面背景。
     */
    public static void applyNoteBackground(View root, int index) {
        if (root != null) {
            root.setBackgroundResource(BACKGROUNDS[clampBackground(index)]);
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static int clamp(int value, int size) {
        if (value < 0 || value >= size) {
            return 0;
        }
        return value;
    }
}
