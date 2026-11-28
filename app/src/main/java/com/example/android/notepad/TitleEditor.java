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
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;

/**
 * 供其他应用通过 alternative action 快速修改笔记标题的小窗口。
 */
public class TitleEditor extends Activity {

    /**
     * This is a special intent action that means "edit the title of a note".
     */
    public static final String EDIT_TITLE_ACTION = "com.android.notepad.action.EDIT_TITLE";

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID, // 0
            NotePad.Notes.COLUMN_NAME_TITLE, // 1
    };

    private static final int COLUMN_INDEX_TITLE = 1;

    private Cursor mCursor;
    private EditText mText;
    private Uri mUri;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.title_editor);

        mUri = getIntent().getData();
        if (mUri == null) {
            finish();
            return;
        }

        mCursor = getContentResolver().query(mUri, PROJECTION, null, null, null);
        mText = (EditText) this.findViewById(R.id.title);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mCursor != null && mCursor.moveToFirst()) {
            mText.setText(mCursor.getString(COLUMN_INDEX_TITLE));
            mText.setSelection(mText.getText().length());
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (mCursor != null && mText != null) {
            ContentValues values = new ContentValues();
            String title = mText.getText().toString().trim();
            values.put(NotePad.Notes.COLUMN_NAME_TITLE,
                    TextUtils.isEmpty(title) ? getString(R.string.untitled) : title);
            getContentResolver().update(mUri, values, null, null);
        }
    }

    @Override
    protected void onDestroy() {
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
        super.onDestroy();
    }

    public void onClickOk(View v) {
        finish();
    }
}
