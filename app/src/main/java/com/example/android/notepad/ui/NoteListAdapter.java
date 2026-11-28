package com.example.android.notepad.ui;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.example.android.notepad.NotePad;
import com.example.android.notepad.R;
import com.example.android.notepad.util.Appearance;
import com.example.android.notepad.util.CategoryStore;
import com.example.android.notepad.util.CheckItems;
import com.example.android.notepad.util.NoteType;
import com.example.android.notepad.util.TimeText;

import java.util.List;

/**
 * 笔记列表适配器：标题、内容摘要、分类色条、类型标签与时间戳都在这里组合。
 */
public class NoteListAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private final float density;
    private Cursor cursor;
    private List<CategoryStore.Category> categories;

    private final int colId;
    private final int colTitle;
    private final int colNote;
    private final int colModified;
    private final int colCategory;
    private final int colType;
    private final int colCheck;
    private final int colMedia;

    public NoteListAdapter(Context context, Cursor cursor) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.density = context.getResources().getDisplayMetrics().density;
        this.cursor = cursor;
        this.colId = cursor.getColumnIndexOrThrow(NotePad.Notes._ID);
        this.colTitle = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE);
        this.colNote = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE);
        this.colModified = cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);
        this.colCategory = cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_CATEGORY_ID);
        this.colType = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TYPE);
        this.colCheck = cursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_CHECK_ITEMS);
        this.colMedia = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MEDIA_PATH);
    }

    public void swapData(Cursor newCursor, List<CategoryStore.Category> categories) {
        this.cursor = newCursor;
        this.categories = categories;
        notifyDataSetChanged();
    }

    public void setCategories(List<CategoryStore.Category> categories) {
        this.categories = categories;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return cursor == null ? 0 : cursor.getCount();
    }

    @Override
    public Cursor getItem(int position) {
        if (cursor == null) {
            return null;
        }
        cursor.moveToPosition(position);
        return cursor;
    }

    @Override
    public long getItemId(int position) {
        if (cursor == null || !cursor.moveToPosition(position)) {
            return -1;
        }
        return cursor.getLong(colId);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_note, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Cursor item = getItem(position);
        if (item == null) {
            return convertView;
        }

        String title = item.getString(colTitle);
        if (TextUtils.isEmpty(title)) {
            title = context.getString(R.string.untitled);
        }
        int type = item.getInt(colType);
        long categoryId = item.getLong(colCategory);
        int categoryColor = CategoryStore.displayColor(context, categories, categoryId);

        holder.card.setBackground(new SlashDrawable(0xFFFFFFFF, 0xFFD6E2F4,
                categoryColor, density));
        Typeface noteTypeface = Appearance.typeface(context);
        holder.title.setTypeface(Typeface.create(noteTypeface, Typeface.BOLD));
        holder.snippet.setTypeface(noteTypeface);
        holder.title.setText(title);
        holder.snippet.setText(buildSnippet(item, type));
        holder.typeLabel.setText(NoteType.tag(type));
        holder.typeLabel.setTextColor(context.getResources().getColor(
                R.color.p3r_ink_faint));
        holder.categoryName.setText(buildCategoryLabel(categoryId, categoryColor));
        holder.time.setText(TimeText.shortTime(item.getLong(colModified)));

        return convertView;
    }

    private CharSequence buildCategoryLabel(long categoryId, int categoryColor) {
        String name = CategoryStore.displayName(context, categories, categoryId);
        SpannableString label = new SpannableString("● " + name);
        label.setSpan(new ForegroundColorSpan(categoryColor), 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new ForegroundColorSpan(context.getResources().getColor(
                R.color.p3r_ink_soft)), 2, label.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }

    private String buildSnippet(Cursor item, int type) {
        switch (type) {
            case NotePad.Notes.TYPE_CHECKLIST: {
                List<CheckItems.Item> items = CheckItems.parse(item.getString(colCheck));
                if (items.isEmpty()) {
                    return context.getString(R.string.snippet_empty_checklist);
                }
                StringBuilder builder = new StringBuilder();
                builder.append(CheckItems.doneCount(items)).append('/').append(items.size())
                        .append(" 已完成");
                for (CheckItems.Item checkItem : items) {
                    if (checkItem.text != null && !checkItem.text.trim().isEmpty()) {
                        builder.append(" · ").append(checkItem.text.trim());
                        break;
                    }
                }
                return builder.toString();
            }
            case NotePad.Notes.TYPE_IMAGE: {
                String caption = item.getString(colNote);
                if (!TextUtils.isEmpty(caption) && !caption.trim().isEmpty()) {
                    return caption.trim();
                }
                return context.getString(R.string.snippet_image);
            }
            case NotePad.Notes.TYPE_TEXT:
            default: {
                String note = item.getString(colNote);
                if (note == null || note.trim().isEmpty()) {
                    return context.getString(R.string.snippet_empty_text);
                }
                return note.trim().replace('\n', ' ');
            }
        }
    }

    private static class ViewHolder {
        final View card;
        final TextView title;
        final TextView snippet;
        final TextView typeLabel;
        final TextView categoryName;
        final TextView time;

        ViewHolder(View root) {
            card = root.findViewById(R.id.note_card);
            title = (TextView) root.findViewById(R.id.note_title);
            snippet = (TextView) root.findViewById(R.id.note_snippet);
            typeLabel = (TextView) root.findViewById(R.id.note_type_label);
            categoryName = (TextView) root.findViewById(R.id.note_category);
            time = (TextView) root.findViewById(R.id.note_time);

            typeLabel.setTypeface(P3RFonts.body(root.getContext()), Typeface.BOLD);
            time.setTypeface(Typeface.MONOSPACE);
        }
    }
}
