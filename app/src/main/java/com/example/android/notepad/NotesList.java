/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.example.android.notepad.ui.CategoryChips;
import com.example.android.notepad.ui.NoteListAdapter;
import com.example.android.notepad.ui.P3RFonts;
import com.example.android.notepad.ui.SkewDrawable;
import com.example.android.notepad.util.Appearance;
import com.example.android.notepad.util.CategoryStore;
import com.example.android.notepad.util.CheckItems;
import com.example.android.notepad.util.TimeText;

import java.util.ArrayList;
import java.util.List;

/**
 * 笔记列表：搜索、分类筛选、时间戳展示与长按操作。
 */
public class NotesList extends Activity {

    private static final String TAG = "NotesList";

    private static final String PREFS = "notepad_prefs";
    private static final String PREF_SORT = "sort_order";

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Notes.COLUMN_NAME_CATEGORY_ID,
            NotePad.Notes.COLUMN_NAME_TYPE,
            NotePad.Notes.COLUMN_NAME_CHECK_ITEMS,
            NotePad.Notes.COLUMN_NAME_MEDIA_PATH,
    };

    private ListView mList;
    private NoteListAdapter mAdapter;
    private Cursor mCursor;
    private EditText mSearch;
    private ImageButton mClear;
    private LinearLayout mChips;
    private TextView mMeta;
    private TextView mEmpty;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Runnable mReloadRunnable;
    private ContentObserver mObserver;

    private ArrayList<CategoryStore.Category> mCategories = new ArrayList<CategoryStore.Category>();
    private long mSelectedCategory = -1L;
    private int mSort;
    private String mSearchText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes_list);
        Appearance.applyDefaultBackground(this);

        mSort = getSharedPreferences(PREFS, MODE_PRIVATE).getInt(PREF_SORT, 0);

        mList = (ListView) findViewById(R.id.note_list);
        mSearch = (EditText) findViewById(R.id.search_input);
        mClear = (ImageButton) findViewById(R.id.search_clear);
        mChips = (LinearLayout) findViewById(R.id.chip_container);
        mMeta = (TextView) findViewById(R.id.home_meta);
        mEmpty = (TextView) findViewById(R.id.empty_view);

        applyTypefaces();
        setupAddButton();
        setupSearch();
        setupList();
        setupMenuButton();

        mReloadRunnable = new Runnable() {
            @Override
            public void run() {
                reload();
            }
        };

        mObserver = new ContentObserver(mHandler) {
            @Override
            public void onChange(boolean selfChange) {
                reload();
            }
        };
        getContentResolver().registerContentObserver(NotePad.Notes.CONTENT_URI, true, mObserver);
        getContentResolver().registerContentObserver(
                NotePad.Categories.CONTENT_URI, true, mObserver);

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
        mHandler.removeCallbacks(mReloadRunnable);
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (!TextUtils.isEmpty(mSearch.getText().toString())) {
            mSearch.setText("");
            return;
        }
        if (mSelectedCategory >= 0) {
            mSelectedCategory = -1L;
            reload();
            return;
        }
        super.onBackPressed();
    }

    private void applyTypefaces() {
        TextView title = (TextView) findViewById(R.id.home_title);
        TextView label = (TextView) findViewById(R.id.home_label);
        TextView caption = (TextView) findViewById(R.id.hero_caption);
        title.setTypeface(P3RFonts.display(this));
        label.setTypeface(P3RFonts.display(this));
        caption.setTypeface(P3RFonts.display(this));
    }

    private void setupAddButton() {
        TextView add = (TextView) findViewById(R.id.add_button);
        float density = getResources().getDisplayMetrics().density;
        add.setBackground(new SkewDrawable(
                getResources().getColor(R.color.p3r_blue), 0x00000000, density));
        add.setTextColor(getResources().getColor(R.color.p3r_white));
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(Intent.ACTION_INSERT, NotePad.Notes.CONTENT_URI));
            }
        });
    }

    private void setupSearch() {
        mClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mSearch.setText("");
            }
        });

        mSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                mSearchText = s.toString().trim();
                mClear.setVisibility(mSearchText.isEmpty() ? View.GONE : View.VISIBLE);
                mHandler.removeCallbacks(mReloadRunnable);
                mHandler.postDelayed(mReloadRunnable, 180);
            }
        });
    }

    private void setupList() {
        mList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Uri noteUri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id);
                String action = getIntent().getAction();
                if (Intent.ACTION_PICK.equals(action)
                        || Intent.ACTION_GET_CONTENT.equals(action)) {
                    setResult(RESULT_OK, new Intent().setData(noteUri));
                    finish();
                } else {
                    startActivity(new Intent(Intent.ACTION_EDIT, noteUri));
                }
            }
        });

        mList.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                showNoteActions(position);
                return true;
            }
        });

        mList.setEmptyView(mEmpty);
    }

    private void setupMenuButton() {
        ImageButton menuButton = (ImageButton) findViewById(R.id.menu_button);
        menuButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showMenu(view);
            }
        });
    }

    private void showMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_main, popup.getMenu());

        int currentId = mSort == 1 ? R.id.sort_created
                : mSort == 2 ? R.id.sort_title : R.id.sort_modified;
        MenuItem current = popup.getMenu().findItem(currentId);
        if (current != null) {
            current.setChecked(true);
        }

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.action_categories) {
                    startActivity(new Intent(NotesList.this, CategoryManager.class));
                    return true;
                }
                if (id == R.id.action_appearance) {
                    startActivity(new Intent(NotesList.this, AppearanceActivity.class));
                    return true;
                }
                if (id == R.id.action_about) {
                    showAbout();
                    return true;
                }
                if (id == R.id.sort_modified) {
                    setSort(0);
                    return true;
                }
                if (id == R.id.sort_created) {
                    setSort(1);
                    return true;
                }
                if (id == R.id.sort_title) {
                    setSort(2);
                    return true;
                }
                return false;
            }
        });
        popup.show();
    }

    private void setSort(int sort) {
        mSort = sort;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(PREF_SORT, sort).apply();
        reload();
    }

    private void showAbout() {
        new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.confirm, null)
                .show();
    }

    private void showNoteActions(int position) {
        Cursor item = mAdapter.getItem(position);
        if (item == null) {
            return;
        }
        final long noteId = item.getLong(
                item.getColumnIndexOrThrow(NotePad.Notes._ID));
        String title = item.getString(
                item.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
        if (TextUtils.isEmpty(title)) {
            title = getString(R.string.untitled);
        }

        final String[] actions = new String[] {
                getString(R.string.action_open),
                getString(R.string.action_copy_content),
                getString(R.string.action_delete)
        };

        new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(title)
                .setItems(actions, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            startActivity(new Intent(Intent.ACTION_EDIT,
                                    ContentUris.withAppendedId(
                                            NotePad.Notes.CONTENT_URI, noteId)));
                        } else if (which == 1) {
                            copyToClipboard(noteId);
                        } else if (which == 2) {
                            confirmDelete(noteId);
                        }
                    }
                })
                .show();
    }

    private void copyToClipboard(long noteId) {
        Uri uri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, noteId);
        Cursor cursor = getContentResolver().query(uri, PROJECTION, null, null, null);
        if (cursor == null) {
            return;
        }
        try {
            if (!cursor.moveToFirst()) {
                return;
            }
            String title = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
            String note = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE));
            int type = cursor.getInt(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TYPE));
            String checkItems = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CHECK_ITEMS));

            StringBuilder builder = new StringBuilder();
            builder.append(TextUtils.isEmpty(title) ? getString(R.string.untitled) : title);
            builder.append("\n\n");
            if (type == NotePad.Notes.TYPE_CHECKLIST) {
                builder.append(CheckItems.toPlainText(CheckItems.parse(checkItems)));
            } else {
                builder.append(note == null ? "" : note);
            }

            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("Note", builder.toString()));
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        } finally {
            cursor.close();
        }
    }

    private void confirmDelete(final long noteId) {
        Cursor item = getContentResolver().query(
                ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, noteId),
                new String[] { NotePad.Notes.COLUMN_NAME_TITLE },
                null, null, null);
        String title = getString(R.string.untitled);
        if (item != null) {
            try {
                if (item.moveToFirst()) {
                    title = item.getString(0);
                }
            } finally {
                item.close();
            }
        }

        new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(getString(R.string.delete_confirm_message, title))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        getContentResolver().delete(
                                ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, noteId),
                                null, null);
                        Toast.makeText(NotesList.this, R.string.deleted, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void reload() {
        ArrayList<CategoryStore.Category> categories = CategoryStore.load(this);
        if (mSelectedCategory >= 0 && CategoryStore.find(categories, mSelectedCategory) == null) {
            mSelectedCategory = -1L;
        }
        mCategories = categories;

        Cursor cursor = queryNotes();
        if (cursor == null) {
            cursor = new MatrixCursor(PROJECTION);
        }

        if (mAdapter == null) {
            mAdapter = new NoteListAdapter(this, cursor);
            mList.setAdapter(mAdapter);
            mCursor = cursor;
        } else {
            Cursor old = mCursor;
            mCursor = cursor;
            mAdapter.swapData(cursor, categories);
            if (old != null && old != cursor) {
                old.close();
            }
        }

        buildChips();
        updateHeader();
        updateEmptyHint();
    }

    private Cursor queryNotes() {
        StringBuilder selection = new StringBuilder();
        List<String> args = new ArrayList<String>();

        if (mSelectedCategory >= 0) {
            selection.append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID).append("=?");
            args.add(String.valueOf(mSelectedCategory));
        }

        if (!TextUtils.isEmpty(mSearchText)) {
            if (selection.length() > 0) {
                selection.append(" AND ");
            }
            selection.append('(')
                    .append(NotePad.Notes.COLUMN_NAME_TITLE).append(" LIKE ?")
                    .append(" OR ").append(NotePad.Notes.COLUMN_NAME_NOTE).append(" LIKE ?")
                    .append(" OR ").append(NotePad.Notes.COLUMN_NAME_CHECK_ITEMS).append(" LIKE ?")
                    .append(')');
            String like = "%" + mSearchText + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }

        String sortOrder;
        if (mSort == 1) {
            sortOrder = NotePad.Notes.COLUMN_NAME_CREATE_DATE + " DESC";
        } else if (mSort == 2) {
            sortOrder = NotePad.Notes.COLUMN_NAME_TITLE + " COLLATE LOCALIZED ASC";
        } else {
            sortOrder = NotePad.Notes.DEFAULT_SORT_ORDER;
        }

        return getContentResolver().query(
                NotePad.Notes.CONTENT_URI,
                PROJECTION,
                selection.length() == 0 ? null : selection.toString(),
                args.isEmpty() ? null : args.toArray(new String[0]),
                sortOrder);
    }

    private void buildChips() {
        CategoryChips.bind(this, mChips, mCategories, mSelectedCategory, true, true,
                new CategoryChips.OnCategorySelected() {
                    @Override
                    public void onSelected(long categoryId) {
                        mSelectedCategory = categoryId;
                        reload();
                    }
                });
    }

    private void updateHeader() {
        int count = mAdapter == null ? 0 : mAdapter.getCount();
        mMeta.setText(getString(R.string.home_meta, count, sortLabel()));
    }

    private String sortLabel() {
        switch (mSort) {
            case 1:
                return getString(R.string.sort_label_created);
            case 2:
                return getString(R.string.sort_label_title);
            default:
                return getString(R.string.sort_label_modified);
        }
    }

    private void updateEmptyHint() {
        boolean filtering = !TextUtils.isEmpty(mSearchText) || mSelectedCategory >= 0;
        if (mAdapter != null && mAdapter.getCount() == 0) {
            if (filtering) {
                mEmpty.setText(R.string.empty_search_hint);
            } else {
                mEmpty.setText(getString(R.string.empty_title) + "\n\n"
                        + getString(R.string.empty_hint));
            }
        }
    }
}
