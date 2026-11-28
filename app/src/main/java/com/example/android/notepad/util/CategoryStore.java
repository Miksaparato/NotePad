package com.example.android.notepad.util;

import android.content.Context;
import android.database.Cursor;

import com.example.android.notepad.NotePad;
import com.example.android.notepad.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 分类数据读取工具。笔记列表与编辑器都需要「分类 + 颜色 + 笔记数量」，这里统一查询。
 */
public final class CategoryStore {

    private CategoryStore() {
    }

    public static final class Category {
        public long id;
        public String name;
        public int color;
        public int count;

        public Category(long id, String name, int color) {
            this.id = id;
            this.name = name;
            this.color = color;
        }
    }

    public static ArrayList<Category> load(Context context) {
        ArrayList<Category> categories = new ArrayList<Category>();
        HashMap<Long, Category> byId = new HashMap<Long, Category>();

        Cursor cursor = context.getContentResolver().query(
                NotePad.Categories.CONTENT_URI,
                new String[] {
                        NotePad.Categories._ID,
                        NotePad.Categories.COLUMN_NAME_NAME,
                        NotePad.Categories.COLUMN_NAME_COLOR
                },
                null, null, NotePad.Categories.DEFAULT_SORT_ORDER);

        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    Category category = new Category(
                            cursor.getLong(0),
                            cursor.getString(1),
                            cursor.getInt(2));
                    categories.add(category);
                    byId.put(category.id, category);
                }
            } finally {
                cursor.close();
            }
        }

        // 一次遍历统计每个分类下的笔记数量
        Cursor notes = context.getContentResolver().query(
                NotePad.Notes.CONTENT_URI,
                new String[] { NotePad.Notes.COLUMN_NAME_CATEGORY_ID },
                null, null, null);
        if (notes != null) {
            try {
                int categoryIndex = notes.getColumnIndex(NotePad.Notes.COLUMN_NAME_CATEGORY_ID);
                while (notes.moveToNext()) {
                    Category category = byId.get(notes.getLong(categoryIndex));
                    if (category != null) {
                        category.count++;
                    }
                }
            } finally {
                notes.close();
            }
        }
        return categories;
    }

    public static Category find(List<Category> categories, long id) {
        if (categories == null) {
            return null;
        }
        for (Category category : categories) {
            if (category.id == id) {
                return category;
            }
        }
        return null;
    }

    public static String displayName(Context context, List<Category> categories, long id) {
        Category category = find(categories, id);
        if (category != null) {
            return category.name;
        }
        return context.getString(R.string.uncategorized);
    }

    public static int displayColor(Context context, List<Category> categories, long id) {
        Category category = find(categories, id);
        if (category != null) {
            return category.color;
        }
        return context.getResources().getColor(R.color.p3r_text_dim);
    }
}
