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
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.android.notepad.ui.UiUtils;
import com.example.android.notepad.util.Appearance;
import com.example.android.notepad.util.CategoryStore;
import com.example.android.notepad.util.CheckItems;
import com.example.android.notepad.util.MediaFiles;
import com.example.android.notepad.util.TimeText;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

/**
 * 一体化笔记编辑器：标题、时间/字数/分类、正文位于同一张“纸”上，
 * 底部工具条切换字体、背景与笔记类型。
 */
public class NoteEditor extends Activity {

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_CREATE_DATE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Notes.COLUMN_NAME_CATEGORY_ID,
            NotePad.Notes.COLUMN_NAME_TYPE,
            NotePad.Notes.COLUMN_NAME_CHECK_ITEMS,
            NotePad.Notes.COLUMN_NAME_MEDIA_PATH,
            NotePad.Notes.COLUMN_NAME_BACKGROUND
    };

    private static final int STATE_EDIT = 0;
    private static final int STATE_INSERT = 1;

    private static final int REQUEST_PICK_IMAGE = 1001;
    private static final int REQUEST_APPEARANCE = 1002;

    private int mState;
    private Uri mUri;
    private Cursor mCursor;

    private EditText mTitle;
    private EditText mNote;
    private EditText mCaption;
    private ImageView mImage;
    private FrameLayout mImageFrame;
    private TextView mImageHint;
    private TextView mPickImage;
    private TextView mStatus;
    private TextView mCategoryPicker;
    private TextView mAddCheck;
    private LinearLayout mCheckContainer;
    private View mPanelText;
    private View mPanelChecklist;
    private View mPanelImage;

    private ImageView[] mTypeIcons;
    private TextView[] mTypeLabels;

    private ArrayList<CheckItems.Item> mChecks = new ArrayList<CheckItems.Item>();
    private ArrayList<CategoryStore.Category> mCategories =
            new ArrayList<CategoryStore.Category>();

    private long mCategoryId;
    private long mModified;
    private int mType = NotePad.Notes.TYPE_TEXT;
    private int mBackgroundIndex = Appearance.DEFAULT_BACKGROUND;
    private String mMediaPath;
    private boolean mLoaded;
    private boolean mDeleted;
    private boolean mLaunchingPicker;
    private boolean mLaunchingSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Intent intent = getIntent();
        final String action = intent.getAction();

        if (Intent.ACTION_EDIT.equals(action) || Intent.ACTION_VIEW.equals(action)) {
            mState = STATE_EDIT;
            mUri = intent.getData();
        } else if (Intent.ACTION_INSERT.equals(action) || Intent.ACTION_PASTE.equals(action)) {
            mState = STATE_INSERT;
            Uri target = intent.getData() == null ? NotePad.Notes.CONTENT_URI : intent.getData();
            mUri = getContentResolver().insert(target, null);
            if (mUri == null) {
                Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            setResult(RESULT_OK, new Intent().setAction(mUri.toString()));
        } else {
            finish();
            return;
        }

        setContentView(R.layout.activity_note_editor);
        applyNoteBackground();

        bindViews();
        loadNote();

        if (mLoaded && Intent.ACTION_PASTE.equals(action)) {
            performPaste();
        }
    }

    private void bindViews() {
        mTitle = (EditText) findViewById(R.id.edit_title);
        mNote = (EditText) findViewById(R.id.note);
        mCaption = (EditText) findViewById(R.id.edit_caption);
        mImage = (ImageView) findViewById(R.id.image_view);
        mImageFrame = (FrameLayout) findViewById(R.id.image_frame);
        mImageHint = (TextView) findViewById(R.id.image_hint);
        mPickImage = (TextView) findViewById(R.id.btn_pick_image);
        mStatus = (TextView) findViewById(R.id.editor_status);
        mCategoryPicker = (TextView) findViewById(R.id.category_picker);
        mAddCheck = (TextView) findViewById(R.id.btn_add_check);
        mCheckContainer = (LinearLayout) findViewById(R.id.check_container);
        mPanelText = findViewById(R.id.panel_text);
        mPanelChecklist = findViewById(R.id.panel_checklist);
        mPanelImage = findViewById(R.id.panel_image);

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveAndFinish();
            }
        });
        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveAndFinish();
            }
        });
        findViewById(R.id.btn_delete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmDelete();
            }
        });

        mCategoryPicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showCategoryPicker();
            }
        });

        mTypeIcons = new ImageView[] {
                (ImageView) findViewById(R.id.tool_text_icon),
                (ImageView) findViewById(R.id.tool_checklist_icon),
                (ImageView) findViewById(R.id.tool_image_icon)
        };
        mTypeLabels = new TextView[] {
                (TextView) findViewById(R.id.tool_text_label),
                (TextView) findViewById(R.id.tool_checklist_label),
                (TextView) findViewById(R.id.tool_image_label)
        };

        findViewById(R.id.tool_text).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectType(NotePad.Notes.TYPE_TEXT);
            }
        });
        findViewById(R.id.tool_checklist).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectType(NotePad.Notes.TYPE_CHECKLIST);
            }
        });
        findViewById(R.id.tool_image).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectType(NotePad.Notes.TYPE_IMAGE);
            }
        });
        findViewById(R.id.tool_font).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openAppearance(AppearanceActivity.SECTION_FONT);
            }
        });
        findViewById(R.id.tool_theme).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openAppearance(AppearanceActivity.SECTION_BACKGROUND);
            }
        });

        mAddCheck.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mChecks.add(new CheckItems.Item("", false));
                rebuildCheckRows();
                focusLastCheck();
            }
        });
        findViewById(R.id.image_frame).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pickImage();
            }
        });
        mPickImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                pickImage();
            }
        });

        mNote.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateMeta();
            }
        });
        mCaption.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateMeta();
            }
        });
    }

    private void loadNote() {
        mCursor = getContentResolver().query(mUri, PROJECTION, null, null, null);
        if (mCursor == null || !mCursor.moveToFirst()) {
            Toast.makeText(this, R.string.note_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        int titleIndex = mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE);
        int noteIndex = mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE);
        int modifiedIndex = mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);
        int categoryIndex = mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_CATEGORY_ID);
        int typeIndex = mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TYPE);
        int checkIndex = mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_CHECK_ITEMS);
        int mediaIndex = mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_MEDIA_PATH);
        int backgroundIndex = mCursor.getColumnIndexOrThrow(
                NotePad.Notes.COLUMN_NAME_BACKGROUND);

        String note = mCursor.getString(noteIndex);
        mType = mCursor.getInt(typeIndex);
        mCategoryId = mCursor.getLong(categoryIndex);
        mMediaPath = mCursor.getString(mediaIndex);
        mBackgroundIndex = Appearance.clampBackground(mCursor.getInt(backgroundIndex));
        mModified = mCursor.getLong(modifiedIndex);
        mChecks = CheckItems.parse(mCursor.getString(checkIndex));
        applyNoteBackground();

        if (mState == STATE_INSERT) {
            mTitle.setText("");
        } else {
            mTitle.setText(mCursor.getString(titleIndex));
        }

        if (mType == NotePad.Notes.TYPE_IMAGE) {
            mCaption.setText(note == null ? "" : note);
        } else {
            mNote.setText(note == null ? "" : note);
        }

        mCategories = CategoryStore.load(this);
        updateCategoryLabel();
        applyType();
        applyFonts();
        mLoaded = true;
    }

    private void updateCategoryLabel() {
        String name = CategoryStore.displayName(this, mCategories, mCategoryId);
        int color = CategoryStore.displayColor(this, mCategories, mCategoryId);
        SpannableString label = new SpannableString("● " + name + "  ▾");
        label.setSpan(new ForegroundColorSpan(color), 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new ForegroundColorSpan(getResources().getColor(R.color.p3r_blue)),
                2, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        mCategoryPicker.setText(label);
    }

    private void showCategoryPicker() {
        final LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        int padding = UiUtils.dp(this, 8);
        rows.setPadding(0, padding, 0, padding);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(rows);

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(R.string.choose_category)
                .setView(scroll)
                .setNegativeButton(R.string.cancel, null)
                .create();

        addCategoryRow(rows, dialog, getString(R.string.uncategorized),
                getResources().getColor(R.color.p3r_ink_faint),
                mCategoryId == NotePad.Categories.UNCATEGORIZED_ID,
                NotePad.Categories.UNCATEGORIZED_ID);
        for (CategoryStore.Category category : mCategories) {
            addCategoryRow(rows, dialog, category.name, category.color,
                    mCategoryId == category.id, category.id);
        }

        dialog.show();
    }

    private void addCategoryRow(LinearLayout container, final AlertDialog dialog,
                                String name, int color, boolean selected,
                                final long categoryId) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(UiUtils.dp(this, 20), UiUtils.dp(this, 13),
                UiUtils.dp(this, 20), UiUtils.dp(this, 13));
        row.setBackgroundResource(R.drawable.bg_row);
        row.setClickable(true);
        row.setFocusable(true);

        TextView dot = new TextView(this);
        dot.setText("●");
        dot.setTextColor(color);
        dot.setTextSize(12f);
        row.addView(dot);

        TextView label = new TextView(this);
        label.setText(name);
        label.setTextColor(getResources().getColor(R.color.p3r_ink));
        label.setTextSize(15f);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.leftMargin = UiUtils.dp(this, 10);
        row.addView(label, labelParams);

        TextView check = new TextView(this);
        check.setText("✓");
        check.setTextColor(getResources().getColor(R.color.p3r_blue));
        check.setTextSize(16f);
        check.setTypeface(Typeface.DEFAULT_BOLD);
        check.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        row.addView(check);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mCategoryId = categoryId;
                updateCategoryLabel();
                updateMeta();
                dialog.dismiss();
            }
        });

        container.addView(row);
    }

    private void selectType(int type) {
        if (mType == type) {
            return;
        }
        mType = type;
        applyType();
        applyFonts();
    }

    private void applyType() {
        mPanelText.setVisibility(mType == NotePad.Notes.TYPE_TEXT ? View.VISIBLE : View.GONE);
        mPanelChecklist.setVisibility(
                mType == NotePad.Notes.TYPE_CHECKLIST ? View.VISIBLE : View.GONE);
        mPanelImage.setVisibility(mType == NotePad.Notes.TYPE_IMAGE ? View.VISIBLE : View.GONE);

        if (mType == NotePad.Notes.TYPE_CHECKLIST) {
            if (mChecks.isEmpty()) {
                mChecks.add(new CheckItems.Item("", false));
            }
            rebuildCheckRows();
        } else if (mType == NotePad.Notes.TYPE_IMAGE) {
            updateImagePanel();
        }

        updateTypeToolbar();
        updateMeta();
    }

    private void updateTypeToolbar() {
        int active = getResources().getColor(R.color.p3r_blue);
        int inactive = getResources().getColor(R.color.p3r_ink_faint);
        int[] types = new int[] {
                NotePad.Notes.TYPE_TEXT,
                NotePad.Notes.TYPE_CHECKLIST,
                NotePad.Notes.TYPE_IMAGE
        };
        for (int i = 0; i < types.length; i++) {
            boolean selected = mType == types[i];
            mTypeIcons[i].setColorFilter(selected ? active : inactive);
            mTypeLabels[i].setTextColor(selected ? active : inactive);
        }
    }

    private void updateMeta() {
        long time = mModified == 0 ? System.currentTimeMillis() : mModified;
        mStatus.setText(TimeText.fullTime(time) + "  ·  "
                + getString(R.string.word_count, countCharacters()));
    }

    private int countCharacters() {
        String text;
        if (mType == NotePad.Notes.TYPE_IMAGE) {
            text = mCaption.getText().toString();
        } else if (mType == NotePad.Notes.TYPE_CHECKLIST) {
            StringBuilder builder = new StringBuilder();
            for (CheckItems.Item item : mChecks) {
                if (item.text != null) {
                    builder.append(item.text);
                }
            }
            text = builder.toString();
        } else {
            text = mNote.getText().toString();
        }

        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isWhitespace(text.charAt(i))) {
                count++;
            }
        }
        return count;
    }

    private void applyFonts() {
        Typeface body = Appearance.typeface(this);
        mTitle.setTypeface(Appearance.titleTypeface(this));
        mNote.setTypeface(body);
        mCaption.setTypeface(body);
        mImageHint.setTypeface(body);
        mPickImage.setTypeface(body);
        mAddCheck.setTypeface(body);
        for (int i = 0; i < mCheckContainer.getChildCount(); i++) {
            View row = mCheckContainer.getChildAt(i);
            EditText text = (EditText) row.findViewById(R.id.check_text);
            text.setTypeface(body);
        }
    }

    private void rebuildCheckRows() {
        mCheckContainer.removeAllViews();
        for (int i = 0; i < mChecks.size(); i++) {
            addCheckRow(i);
        }
        applyFonts();
    }

    private void addCheckRow(final int index) {
        View row = getLayoutInflater().inflate(R.layout.item_check_row, mCheckContainer, false);
        final CheckBox box = (CheckBox) row.findViewById(R.id.check_box);
        final EditText text = (EditText) row.findViewById(R.id.check_text);
        ImageButton remove = (ImageButton) row.findViewById(R.id.btn_remove_check);

        final CheckItems.Item item = mChecks.get(index);
        box.setChecked(item.done);
        text.setText(item.text);
        applyCheckStyle(text, item.done);

        box.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton button, boolean checked) {
                item.done = checked;
                applyCheckStyle(text, checked);
            }
        });

        text.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                item.text = s.toString();
                updateMeta();
            }
        });

        remove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (index < mChecks.size() && mChecks.get(index) == item) {
                    mChecks.remove(index);
                } else {
                    mChecks.remove(item);
                }
                if (mChecks.isEmpty()) {
                    mChecks.add(new CheckItems.Item("", false));
                }
                rebuildCheckRows();
                updateMeta();
            }
        });

        mCheckContainer.addView(row);
    }

    private void applyCheckStyle(EditText view, boolean done) {
        view.setTextColor(getResources().getColor(
                done ? R.color.p3r_ink_faint : R.color.p3r_ink));
        int flags = view.getPaintFlags();
        if (done) {
            flags |= Paint.STRIKE_THRU_TEXT_FLAG;
        } else {
            flags &= ~Paint.STRIKE_THRU_TEXT_FLAG;
        }
        view.setPaintFlags(flags);
    }

    private void focusLastCheck() {
        int count = mCheckContainer.getChildCount();
        if (count > 0) {
            View row = mCheckContainer.getChildAt(count - 1);
            EditText text = (EditText) row.findViewById(R.id.check_text);
            text.requestFocus();
        }
    }

    private void updateImagePanel() {
        mPickImage.setText(mMediaPath == null ? R.string.pick_image : R.string.change_image);
        File file = MediaFiles.resolve(this, mMediaPath);
        if (file == null || !file.exists()) {
            mImageFrame.setBackgroundResource(R.drawable.bg_image_placeholder);
            mImage.setVisibility(View.GONE);
            mImageHint.setVisibility(View.VISIBLE);
            mImageHint.setText(mMediaPath == null
                    ? R.string.image_tap_hint : R.string.image_missing);
            return;
        }

        mImageHint.setText(R.string.image_tap_hint);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final File target = MediaFiles.resolve(NoteEditor.this, mMediaPath);
                final Bitmap bitmap = MediaFiles.loadBitmap(target, 1200, 1200);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (bitmap != null) {
                            mImageFrame.setBackgroundResource(0);
                            mImage.setImageBitmap(bitmap);
                            mImage.setVisibility(View.VISIBLE);
                            mImageHint.setVisibility(View.GONE);
                        } else {
                            mImageFrame.setBackgroundResource(
                                    R.drawable.bg_image_placeholder);
                            mImage.setVisibility(View.GONE);
                            mImageHint.setVisibility(View.VISIBLE);
                            mImageHint.setText(R.string.image_missing);
                        }
                    }
                });
            }
        }).start();
    }

    private void pickImage() {
        mLaunchingPicker = true;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        if (intent.resolveActivity(getPackageManager()) == null) {
            intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
        }
        try {
            startActivityForResult(intent, REQUEST_PICK_IMAGE);
        } catch (Exception e) {
            mLaunchingPicker = false;
            Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_APPEARANCE) {
            mLaunchingSettings = false;
            if (resultCode == RESULT_OK && data != null) {
                int background = Appearance.clampBackground(
                        data.getIntExtra(AppearanceActivity.EXTRA_SELECTED_BACKGROUND,
                                mBackgroundIndex));
                if (background != mBackgroundIndex) {
                    mBackgroundIndex = background;
                    applyNoteBackground();
                    ContentValues values = new ContentValues();
                    values.put(NotePad.Notes.COLUMN_NAME_BACKGROUND, mBackgroundIndex);
                    getContentResolver().update(mUri, values, null, null);
                }
            }
            return;
        }

        if (requestCode != REQUEST_PICK_IMAGE) {
            return;
        }
        mLaunchingPicker = false;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }

        final Uri source = data.getData();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String path = null;
                String error = null;
                try {
                    path = MediaFiles.importImage(NoteEditor.this, source);
                } catch (IOException e) {
                    error = e.getMessage();
                } catch (RuntimeException e) {
                    error = e.getMessage();
                }

                final String finalPath = path;
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (finalPath != null) {
                            mMediaPath = finalPath;
                            mType = NotePad.Notes.TYPE_IMAGE;
                            applyType();
                            applyFonts();
                        } else {
                            Toast.makeText(NoteEditor.this,
                                    getString(R.string.image_import_failed,
                                            finalError == null ? "" : finalError),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void performPaste() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            return;
        }
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text != null) {
            mType = NotePad.Notes.TYPE_TEXT;
            mNote.setTextKeepState(text.toString());
            applyType();
            applyFonts();
        }
    }

    private void saveAndFinish() {
        if (mState == STATE_INSERT && isEmptyNote()) {
            deleteNote();
            return;
        }
        if (save()) {
            mLoaded = false;
            finish();
        }
    }

    /**
     * 保存当前笔记。
     */
    private boolean save() {
        if (!mLoaded || mDeleted) {
            return false;
        }

        String title = mTitle.getText().toString().trim();
        String text = mNote.getText().toString();
        String caption = mCaption.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            title = deriveTitle(text, caption);
        }

        long now = System.currentTimeMillis();
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, now);
        values.put(NotePad.Notes.COLUMN_NAME_CATEGORY_ID, mCategoryId);
        values.put(NotePad.Notes.COLUMN_NAME_TYPE, mType);
        values.put(NotePad.Notes.COLUMN_NAME_CHECK_ITEMS, CheckItems.toJson(mChecks));
        values.put(NotePad.Notes.COLUMN_NAME_MEDIA_PATH, mMediaPath);
        values.put(NotePad.Notes.COLUMN_NAME_BACKGROUND, mBackgroundIndex);

        if (mType == NotePad.Notes.TYPE_IMAGE) {
            values.put(NotePad.Notes.COLUMN_NAME_NOTE, caption);
        } else if (mType == NotePad.Notes.TYPE_TEXT) {
            values.put(NotePad.Notes.COLUMN_NAME_NOTE, text);
        } else {
            values.put(NotePad.Notes.COLUMN_NAME_NOTE, "");
        }

        int updated = getContentResolver().update(mUri, values, null, null);
        if (updated <= 0) {
            return false;
        }

        mModified = now;
        mState = STATE_EDIT;
        updateMeta();
        return true;
    }

    private String deriveTitle(String text, String caption) {
        if (mType == NotePad.Notes.TYPE_IMAGE && !TextUtils.isEmpty(caption)) {
            return clip(caption, 20);
        }
        if (mType == NotePad.Notes.TYPE_CHECKLIST) {
            for (CheckItems.Item item : mChecks) {
                if (item.text != null && !item.text.trim().isEmpty()) {
                    return clip(item.text.trim(), 20);
                }
            }
        }
        if (!TextUtils.isEmpty(text) && !text.trim().isEmpty()) {
            String firstLine = text.trim().split("\n")[0].trim();
            return clip(firstLine, 20);
        }
        return getString(R.string.untitled);
    }

    private String clip(String value, int max) {
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max).trim();
    }

    private boolean isEmptyNote() {
        return mTitle.getText().toString().trim().isEmpty()
                && mNote.getText().toString().trim().isEmpty()
                && mCaption.getText().toString().trim().isEmpty()
                && mMediaPath == null
                && !hasCheckContent();
    }

    private boolean hasCheckContent() {
        for (CheckItems.Item item : mChecks) {
            if (item.text != null && !item.text.trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this, R.style.P3R_Dialog)
                .setTitle(R.string.delete_note_title)
                .setMessage(R.string.delete_note_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteNote();
                    }
                })
                .show();
    }

    private void deleteNote() {
        mDeleted = true;
        mLoaded = false;
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
        getContentResolver().delete(mUri, null, null);
        setResult(RESULT_CANCELED);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mLaunchingSettings = false;
        applyNoteBackground();
        if (mLoaded) {
            applyFonts();
            updateMeta();
        }
    }

    private void applyNoteBackground() {
        Appearance.applyNoteBackground(findViewById(R.id.root), mBackgroundIndex);
    }

    private void openAppearance(int section) {
        mLaunchingSettings = true;
        Intent intent = new Intent(this, AppearanceActivity.class);
        intent.putExtra(AppearanceActivity.EXTRA_NOTE_MODE, true);
        intent.putExtra(AppearanceActivity.EXTRA_BACKGROUND, mBackgroundIndex);
        intent.putExtra(AppearanceActivity.EXTRA_SECTION, section);
        startActivityForResult(intent, REQUEST_APPEARANCE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!mLoaded || mDeleted || mLaunchingPicker) {
            return;
        }
        if (mLaunchingSettings) {
            // 去外观设置时不结束编辑：保留当前编辑状态，返回后继续写。
            return;
        }
        if (mState == STATE_INSERT && isEmptyNote()) {
            deleteNote();
            return;
        }
        save();
    }

    @Override
    protected void onDestroy() {
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
        super.onDestroy();
    }
}
