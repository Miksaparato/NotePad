package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.database.ContentObserver;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.android.notepad.ui.CategoryAdapter;
import com.example.android.notepad.ui.P3RFonts;
import com.example.android.notepad.ui.UiUtils;
import com.example.android.notepad.util.Appearance;
import com.example.android.notepad.util.CategoryStore;

import java.util.ArrayList;

/**
 * 分类管理：新建、重命名、改颜色、删除；删除分类时笔记自动移动到未分类。
 */
public class CategoryManager extends Activity {

    private static final int[] PALETTE = new int[] {
            0xFF1D6FE0, 0xFF159C78, 0xFFC07A12, 0xFFC13B7A,
            0xFF6D5BD0, 0xFF2F80ED, 0xFFD64545, 0xFF5C6B7F
    };

    private ListView mList;
    private CategoryAdapter mAdapter;
    private TextView mMeta;
    private TextView mEmpty;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ContentObserver mObserver;
    private ArrayList<CategoryStore.Category> mCategories =
            new ArrayList<CategoryStore.Category>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_manager);
        Appearance.applyDefaultBackground(this);

        mList = (ListView) findViewById(R.id.cat_list);
        mMeta = (TextView) findViewById(R.id.cat_meta);
        mEmpty = (TextView) findViewById(R.id.cat_empty);

        TextView title = (TextView) findViewById(R.id.cat_title);
        title.setTypeface(P3RFonts.display(this));

        findViewById(R.id.cat_btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        findViewById(R.id.cat_add).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showEditDialog(null);
            }
        });

        mAdapter = new CategoryAdapter(this);
        mAdapter.setOnCategoryAction(new CategoryAdapter.OnCategoryAction() {
            @Override
            public void onEdit(CategoryStore.Category category) {
                showEditDialog(category);
            }
        });
        mList.setAdapter(mAdapter);
        mList.setEmptyView(mEmpty);

        mList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showEditDialog(mAdapter.getItem(position));
            }
        });

        mList.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmDelete(mAdapter.getItem(position));
                return true;
            }
        });

        mObserver = new ContentObserver(mHandler) {
            @Override
            public void onChange(boolean selfChange) {
                reload();
            }
        };
        getContentResolver().registerContentObserver(
                NotePad.Categories.CONTENT_URI, true, mObserver);
        getContentResolver().registerContentObserver(NotePad.Notes.CONTENT_URI, true, mObserver);

        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Appearance.applyDefaultBackground(this);
        if (mAdapter != null) {
            reload();
        }
    }

    @Override
    protected void onDestroy() {
        if (mObserver != null) {
            getContentResolver().unregisterContentObserver(mObserver);
            mObserver = null;
        }
        super.onDestroy();
    }

    private void reload() {
        mCategories = CategoryStore.load(this);
        mAdapter.setCategories(mCategories);
        mMeta.setText(getString(R.string.category_meta_count, mCategories.size()));
    }

    private void showEditDialog(final CategoryStore.Category category) {
        View content = getLayoutInflater().inflate(R.layout.dialog_category, null);
        final EditText nameView = (EditText) content.findViewById(R.id.dialog_name);
        final LinearLayout palette = (LinearLayout) content.findViewById(R.id.color_palette);
        final int[] selectedColor = new int[] {
                category == null ? PALETTE[0] : category.color
        };

        if (category != null) {
            nameView.setText(category.name);
            nameView.setSelection(nameView.getText().length());
        }

        final LinearLayout[] swatches = new LinearLayout[PALETTE.length];
        for (int i = 0; i < PALETTE.length; i++) {
            final int color = PALETTE[i];
            LinearLayout wrapper = new LinearLayout(this);
            wrapper.setGravity(android.view.Gravity.CENTER);
            int size = UiUtils.dp(this, 34);
            LinearLayout.LayoutParams wrapperParams = new LinearLayout.LayoutParams(0, size, 1f);
            palette.addView(wrapper, wrapperParams);

            View dot = new View(this);
            int dotSize = UiUtils.dp(this, 24);
            wrapper.addView(dot, new LinearLayout.LayoutParams(dotSize, dotSize));
            dot.setTag(Integer.valueOf(color));
            wrapper.setTag(dot);
            swatches[i] = wrapper;

            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    selectedColor[0] = color;
                    updateSwatchSelection(swatches, selectedColor[0]);
                }
            });
        }
        updateSwatchSelection(swatches, selectedColor[0]);

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(category == null ? R.string.category_add : R.string.category_edit)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        if (category != null) {
            dialog.setButton(DialogInterface.BUTTON_NEUTRAL, getString(R.string.menu_delete),
                    (DialogInterface.OnClickListener) null);
        }

        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                if (category != null) {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                            .setTextColor(getResources().getColor(R.color.p3r_red));
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                            .setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View view) {
                                    dialog.dismiss();
                                    confirmDelete(category);
                                }
                            });
                }
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View view) {
                                String name = nameView.getText().toString().trim();
                                if (TextUtils.isEmpty(name)) {
                                    Toast.makeText(CategoryManager.this,
                                            R.string.category_name_required,
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                if (category == null) {
                                    ContentValues values = new ContentValues();
                                    values.put(NotePad.Categories.COLUMN_NAME_NAME, name);
                                    values.put(NotePad.Categories.COLUMN_NAME_COLOR,
                                            selectedColor[0]);
                                    getContentResolver().insert(
                                            NotePad.Categories.CONTENT_URI, values);
                                } else {
                                    ContentValues values = new ContentValues();
                                    values.put(NotePad.Categories.COLUMN_NAME_NAME, name);
                                    values.put(NotePad.Categories.COLUMN_NAME_COLOR,
                                            selectedColor[0]);
                                    getContentResolver().update(
                                            android.content.ContentUris.withAppendedId(
                                                    NotePad.Categories.CONTENT_URI, category.id),
                                            values, null, null);
                                }
                                Toast.makeText(CategoryManager.this,
                                        R.string.category_saved, Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                            }
                        });
            }
        });

        dialog.getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        dialog.show();
        nameView.requestFocus();
    }

    private void updateSwatchSelection(LinearLayout[] swatches, int selectedColor) {
        for (LinearLayout wrapper : swatches) {
            View dot = (View) wrapper.getTag();
            if (dot == null) {
                continue;
            }
            int color = dot.getTag() instanceof Integer ? (Integer) dot.getTag() : 0;
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(color);
            if (color == selectedColor) {
                shape.setStroke(UiUtils.dp(this, 2),
                        getResources().getColor(R.color.p3r_ink));
            } else {
                shape.setStroke(UiUtils.dp(this, 1),
                        getResources().getColor(R.color.p3r_line));
            }
            dot.setBackground(shape);
        }
    }

    private void confirmDelete(final CategoryStore.Category category) {
        new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(R.string.category_delete_title)
                .setMessage(getString(R.string.category_delete_message, category.name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        getContentResolver().delete(
                                android.content.ContentUris.withAppendedId(
                                        NotePad.Categories.CONTENT_URI, category.id),
                                null, null);
                        Toast.makeText(CategoryManager.this,
                                R.string.category_deleted, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}

