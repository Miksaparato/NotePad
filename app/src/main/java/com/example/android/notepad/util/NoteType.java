package com.example.android.notepad.util;

import android.content.Context;

import com.example.android.notepad.NotePad;
import com.example.android.notepad.R;

/**
 * 笔记类型相关的常量与展示信息。
 */
public final class NoteType {

    private NoteType() {
    }

    public static String label(Context context, int type) {
        switch (type) {
            case NotePad.Notes.TYPE_CHECKLIST:
                return context.getString(R.string.type_checklist);
            case NotePad.Notes.TYPE_IMAGE:
                return context.getString(R.string.type_image);
            case NotePad.Notes.TYPE_TEXT:
            default:
                return context.getString(R.string.type_text);
        }
    }

    /** 列表卡片上的英文小标签 */
    public static String tag(int type) {
        switch (type) {
            case NotePad.Notes.TYPE_CHECKLIST:
                return "LIST";
            case NotePad.Notes.TYPE_IMAGE:
                return "IMAGE";
            case NotePad.Notes.TYPE_TEXT:
            default:
                return "TEXT";
        }
    }

    public static int accentColor(Context context, int type) {
        switch (type) {
            case NotePad.Notes.TYPE_CHECKLIST:
                return context.getResources().getColor(R.color.p3r_green);
            case NotePad.Notes.TYPE_IMAGE:
                return context.getResources().getColor(R.color.p3r_pink);
            case NotePad.Notes.TYPE_TEXT:
            default:
                return context.getResources().getColor(R.color.p3r_cyan);
        }
    }

    public static int iconRes(int type) {
        switch (type) {
            case NotePad.Notes.TYPE_CHECKLIST:
                return R.drawable.ic_type_checklist;
            case NotePad.Notes.TYPE_IMAGE:
                return R.drawable.ic_type_image;
            case NotePad.Notes.TYPE_TEXT:
            default:
                return R.drawable.ic_type_text;
        }
    }
}
