package com.example.android.notepad.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.android.notepad.R;
import com.example.android.notepad.util.CategoryStore;

import java.util.List;

/**
 * 分类筛选标签的构建工具，笔记列表与编辑器共用。
 */
public final class CategoryChips {

    public interface OnCategorySelected {
        void onSelected(long categoryId);
    }

    private CategoryChips() {
    }

    public static void bind(Context context, LinearLayout container,
                            List<CategoryStore.Category> categories, long selectedId,
                            boolean includeAll, boolean includeUncategorized,
                            OnCategorySelected listener) {
        container.removeAllViews();
        float density = context.getResources().getDisplayMetrics().density;

        if (includeAll) {
            addChip(context, container, context.getString(R.string.all_categories),
                    selectedId < 0, context.getResources().getColor(R.color.p3r_cyan),
                    -1L, listener);
        }

        if (categories != null) {
            for (CategoryStore.Category category : categories) {
                addChip(context, container, category.name, selectedId == category.id,
                        category.color, category.id, listener);
            }
        }

        if (includeUncategorized) {
            addChip(context, container, context.getString(R.string.uncategorized),
                    selectedId == 0, context.getResources().getColor(R.color.p3r_text_dim),
                    0L, listener);
        }
    }

    private static void addChip(Context context, LinearLayout container, String text,
                                boolean selected, int accentColor, final long categoryId,
                                final OnCategorySelected listener) {
        final float density = context.getResources().getDisplayMetrics().density;
        TextView chip = new TextView(context);
        chip.setText(text);
        chip.setTextSize(12f);
        chip.setSingleLine(true);
        chip.setTypeface(P3RFonts.body(context), Typeface.BOLD);
        chip.setPadding(UiUtils.dp(context, 14), UiUtils.dp(context, 7),
                UiUtils.dp(context, 14), UiUtils.dp(context, 8));

        if (selected) {
            chip.setBackground(new SkewDrawable(
                    context.getResources().getColor(R.color.p3r_blue), 0x00000000, density));
            chip.setTextColor(context.getResources().getColor(R.color.p3r_white));
        } else {
            chip.setBackground(new SkewDrawable(
                    context.getResources().getColor(R.color.p3r_surface),
                    context.getResources().getColor(R.color.p3r_line), density));
            chip.setTextColor(context.getResources().getColor(R.color.p3r_ink_soft));
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.rightMargin = UiUtils.dp(context, 8);
        container.addView(chip, params);

        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (listener != null) {
                    listener.onSelected(categoryId);
                }
            }
        });
    }
}
