package com.example.android.notepad.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.TextView;

import com.example.android.notepad.R;
import com.example.android.notepad.util.CategoryStore;

import java.util.ArrayList;
import java.util.List;

/**
 * 分类管理列表适配器。
 */
public class CategoryAdapter extends BaseAdapter {

    public interface OnCategoryAction {
        void onEdit(CategoryStore.Category category);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final float density;
    private final List<CategoryStore.Category> categories = new ArrayList<CategoryStore.Category>();
    private OnCategoryAction action;

    public CategoryAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.density = context.getResources().getDisplayMetrics().density;
    }

    public void setOnCategoryAction(OnCategoryAction action) {
        this.action = action;
    }

    public void setCategories(List<CategoryStore.Category> data) {
        categories.clear();
        if (data != null) {
            categories.addAll(data);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return categories.size();
    }

    @Override
    public CategoryStore.Category getItem(int position) {
        return categories.get(position);
    }

    @Override
    public long getItemId(int position) {
        return categories.get(position).id;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_category, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        CategoryStore.Category category = getItem(position);
        holder.card.setBackground(new SlashDrawable(0xFFFFFFFF, 0xFFD6E2F4,
                category.color, density));
        holder.name.setText(category.name);
        holder.count.setText(context.getString(R.string.category_count, category.count));

        GradientDrawable swatch = new GradientDrawable();
        swatch.setColor(category.color);
        swatch.setCornerRadius(1f);
        holder.color.setBackground(swatch);

        holder.edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (action != null) {
                    action.onEdit(category);
                }
            }
        });

        return convertView;
    }

    private static class ViewHolder {
        final View card;
        final View color;
        final TextView name;
        final TextView count;
        final ImageButton edit;

        ViewHolder(View root) {
            card = root.findViewById(R.id.category_card);
            color = root.findViewById(R.id.category_color);
            name = (TextView) root.findViewById(R.id.category_name);
            count = (TextView) root.findViewById(R.id.category_count);
            edit = (ImageButton) root.findViewById(R.id.category_edit);
        }
    }
}
