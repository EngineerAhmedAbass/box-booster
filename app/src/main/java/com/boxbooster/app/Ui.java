package com.boxbooster.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** مساعد صغير يبني شاشات بسيطة تمشي بالريموت (D-pad) من غير ملفات layout. */
public final class Ui {

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static int color(Context c, int res) {
        return c.getColor(res);
    }

    /** صفحة فيها عنوان ووصف، وبترجّع المكان اللي بنحط فيه المحتوى. */
    public static LinearLayout page(Activity a, String title, String subtitle) {
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = dp(a, 32);
        root.setPadding(pad, dp(a, 24), pad, dp(a, 24));
        scroll.addView(root);

        TextView t = text(a, title, 30, R.color.accent);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(t);
        if (subtitle != null) {
            TextView s = text(a, subtitle, 16, R.color.muted);
            s.setPadding(0, dp(a, 4), 0, dp(a, 16));
            root.addView(s);
        }
        a.setContentView(scroll);
        return root;
    }

    public static TextView text(Context c, String s, float sp, int colorRes) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color(c, colorRes));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.START);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    public static TextView section(Context c, String s) {
        TextView t = text(c, s, 20, R.color.text);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(c, 18), 0, dp(c, 8));
        return t;
    }

    /** زرار كبير بعنوان ووصف. */
    public static LinearLayout button(Context c, String title, String subtitle, View.OnClickListener onClick) {
        LinearLayout b = card(c);
        TextView t = text(c, title, 20, R.color.text);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        b.addView(t);
        if (subtitle != null) {
            b.addView(text(c, subtitle, 14, R.color.muted));
        }
        b.setOnClickListener(onClick);
        return b;
    }

    static LinearLayout card(Context c) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackgroundResource(R.drawable.card_bg);
        b.setFocusable(true);
        b.setClickable(true);
        int p = dp(c, 16);
        b.setPadding(p, dp(c, 12), p, dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 10);
        b.setLayoutParams(lp);
        return b;
    }

    public interface OnCheck {
        void changed(boolean checked);
    }

    /** صف فيه علامة صح: الريموت يقف عليه وOK يغيّر العلامة. */
    public static LinearLayout checkRow(Context c, Drawable icon, String title, String subtitle, boolean checked, OnCheck onCheck) {
        LinearLayout row = card(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        CheckBox box = new CheckBox(c);
        box.setChecked(checked);
        box.setFocusable(false);
        box.setClickable(false);
        row.addView(box);

        if (icon != null) {
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(icon);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 64), dp(c, 36));
            lp.setMarginStart(dp(c, 8));
            lp.setMarginEnd(dp(c, 12));
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            row.addView(iv);
        }

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(c, 8), 0, 0, 0);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView t = text(c, title, 18, R.color.text);
        texts.addView(t);
        if (subtitle != null && !subtitle.isEmpty()) texts.addView(text(c, subtitle, 13, R.color.muted));
        row.addView(texts);

        row.setOnClickListener(v -> {
            box.setChecked(!box.isChecked());
            if (onCheck != null) onCheck.changed(box.isChecked());
        });
        return row;
    }

    /** مربع للسجل (log) بيتكتب فيه اللي بيحصل خطوة بخطوة. */
    public static TextView logBox(Context c) {
        TextView t = text(c, "", 15, R.color.text);
        t.setBackgroundColor(0xFF121A29);
        int p = dp(c, 14);
        t.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 12);
        t.setLayoutParams(lp);
        t.setVisibility(View.GONE);
        return t;
    }

    public static void append(Activity a, TextView log, String line) {
        a.runOnUiThread(() -> {
            log.setVisibility(View.VISIBLE);
            log.append((log.length() == 0 ? "" : "\n") + line);
        });
    }
}
