package com.example.android.notepad;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.android.notepad.ui.P3RFonts;
import com.example.android.notepad.ui.UiUtils;
import com.example.android.notepad.util.Appearance;

/**
 * 外观设置。
 * <p>
 * 交互规则：
 * - 背景只对“当前笔记”生效，从编辑器进入时才会显示背景分组；
 * - 字体是全局偏好；
 * - 选择只是临时预览，点击右上角「完成」才写入偏好/回传笔记背景；
 * 点击左上角返回或系统返回均放弃本次修改。
 */
public class AppearanceActivity extends Activity {

    public static final String EXTRA_NOTE_MODE = "note_mode";
    public static final String EXTRA_BACKGROUND = "background";
    public static final String EXTRA_SELECTED_BACKGROUND = "selected_background";
    public static final String EXTRA_SECTION = "section";
    public static final int SECTION_BACKGROUND = 0;
    public static final int SECTION_FONT = 1;

    private LinearLayout mContent;
    private ScrollView mScroll;
    private View mFontSection;

    private boolean mNoteMode;
    private int mSelectedBackground = Appearance.DEFAULT_BACKGROUND;
    private int mSelectedFont;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appearance);

        Intent intent = getIntent();
        mNoteMode = intent.getBooleanExtra(EXTRA_NOTE_MODE, false);
        mSelectedBackground = Appearance.clampBackground(
                intent.getIntExtra(EXTRA_BACKGROUND, Appearance.DEFAULT_BACKGROUND));
        mSelectedFont = Appearance.getFont(this);

        mContent = (LinearLayout) findViewById(R.id.appearance_content);
        mScroll = (ScrollView) findViewById(R.id.appearance_scroll);
        TextView title = (TextView) findViewById(R.id.appearance_title);
        title.setTypeface(P3RFonts.display(this));

        findViewById(R.id.appearance_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                cancelAndFinish();
            }
        });
        findViewById(R.id.appearance_done).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                commitAndFinish();
            }
        });

        applyPreviewBackground();
        buildContent();

        if (intent.getIntExtra(EXTRA_SECTION, SECTION_BACKGROUND) == SECTION_FONT
                && mFontSection != null) {
            mScroll.post(new Runnable() {
                @Override
                public void run() {
                    mScroll.scrollTo(0, mFontSection.getTop());
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyPreviewBackground();
    }

    @Override
    public void onBackPressed() {
        cancelAndFinish();
    }

    private void applyPreviewBackground() {
        if (mNoteMode) {
            Appearance.applyNoteBackground(findViewById(R.id.root), mSelectedBackground);
        } else {
            Appearance.applyDefaultBackground(this);
        }
    }

    private void commitAndFinish() {
        Appearance.setFont(this, mSelectedFont);
        if (mNoteMode) {
            Intent data = new Intent();
            data.putExtra(EXTRA_SELECTED_BACKGROUND, mSelectedBackground);
            setResult(RESULT_OK, data);
        }
        finish();
    }

    private void cancelAndFinish() {
        setResult(RESULT_CANCELED);
        finish();
    }

    private void buildContent() {
        final int scrollY = mScroll == null ? 0 : mScroll.getScrollY();
        mContent.removeAllViews();

        TextView hint = new TextView(this);
        hint.setText(mNoteMode ? R.string.appearance_hint_note : R.string.appearance_hint_font);
        hint.setTextColor(getResources().getColor(R.color.p3r_ink_soft));
        hint.setTextSize(12f);
        hint.setLineSpacing(UiUtils.dp(this, 3), 1.1f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        hintParams.bottomMargin = UiUtils.dp(this, 6);
        mContent.addView(hint, hintParams);

        if (mNoteMode) {
            addSection(R.string.appearance_background_note);
            int[] bgNames = Appearance.backgroundNames();
            for (int i = 0; i < Appearance.BACKGROUNDS.length; i++) {
                addBackgroundRow(i, getString(bgNames[i]), i == mSelectedBackground);
            }
        }

        mFontSection = addSection(R.string.appearance_font);
        int[] fontNames = Appearance.fontNames();
        for (int i = 0; i < Appearance.FONT_KEYS.length; i++) {
            addFontRow(i, getString(fontNames[i]), i == mSelectedFont);
        }

        if (mScroll != null) {
            mScroll.post(new Runnable() {
                @Override
                public void run() {
                    mScroll.scrollTo(0, scrollY);
                }
            });
        }
    }

    private TextView addSection(int titleRes) {
        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(getResources().getColor(R.color.p3r_blue));
        title.setTextSize(10f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.2f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = UiUtils.dp(this, 18);
        params.bottomMargin = UiUtils.dp(this, 10);
        mContent.addView(title, params);
        return title;
    }

    private void addBackgroundRow(final int index, String name, boolean selected) {
        LinearLayout row = createRow(selected);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundResource(R.drawable.bg_preview_border);
        int inset = UiUtils.dp(this, 1);
        frame.setPadding(inset, inset, inset, inset);

        View swatch = new View(this);
        swatch.setBackgroundResource(Appearance.BACKGROUNDS[index]);
        frame.addView(swatch, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        row.addView(frame, new LinearLayout.LayoutParams(
                UiUtils.dp(this, 58), UiUtils.dp(this, 58)));

        TextView label = new TextView(this);
        label.setText(name);
        label.setTextColor(getResources().getColor(R.color.p3r_ink));
        label.setTextSize(15f);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.leftMargin = UiUtils.dp(this, 14);
        row.addView(label, labelParams);

        addCheck(row, selected);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mSelectedBackground = index;
                applyPreviewBackground();
                buildContent();
            }
        });

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = UiUtils.dp(this, 10);
        mContent.addView(row, params);
    }

    private void addFontRow(final int index, String name, boolean selected) {
        LinearLayout row = createRow(selected);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        TextView preview = new TextView(this);
        preview.setText(R.string.font_preview);
        preview.setTextColor(getResources().getColor(R.color.p3r_ink));
        preview.setTextSize(17f);
        preview.setSingleLine(true);
        preview.setEllipsize(TextUtils.TruncateAt.END);
        preview.setTypeface(Typeface.create(Appearance.FONT_KEYS[index], Typeface.NORMAL));
        column.addView(preview);

        TextView label = new TextView(this);
        label.setText(name);
        label.setTextColor(getResources().getColor(R.color.p3r_ink_soft));
        label.setTextSize(11f);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = UiUtils.dp(this, 2);
        column.addView(label, labelParams);

        LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(column, columnParams);

        addCheck(row, selected);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mSelectedFont = index;
                buildContent();
            }
        });

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = UiUtils.dp(this, 10);
        mContent.addView(row, params);
    }

    private LinearLayout createRow(boolean selected) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiUtils.dp(this, 14), UiUtils.dp(this, 12),
                UiUtils.dp(this, 14), UiUtils.dp(this, 12));
        row.setBackgroundResource(selected
                ? R.drawable.bg_option_selected : R.drawable.bg_option);
        row.setClickable(true);
        row.setFocusable(true);
        return row;
    }

    private void addCheck(LinearLayout row, boolean selected) {
        TextView check = new TextView(this);
        check.setText("✓");
        check.setTextSize(17f);
        check.setTextColor(getResources().getColor(R.color.p3r_blue));
        check.setTypeface(Typeface.DEFAULT_BOLD);
        check.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
        row.addView(check, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }
}
