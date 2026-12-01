package com.ashtonmodder;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class UiSupport {
    static final int CARD = 0xff18212b;
    static final int BORDER = 0xff2b3743;
    static final int TEXT = 0xffeaf0f5;
    static final int MUTED = 0xffaab6c2;
    static final int ACCENT = 0xff33b5e5;
    static final int WARNING = 0xffffb74d;

    private UiSupport() {
    }

    static void addHeading(Context context, LinearLayout parent, String title) {
        addText(context, parent, title, 22, true, ACCENT);
        addSpacer(context, parent, 10);
    }

    static void addCard(Context context, LinearLayout parent, String title, String message, int accentColor) {
        LinearLayout card = newCard(context);
        GradientDrawable background = new GradientDrawable();
        background.setColor(CARD);
        background.setCornerRadius(dp(context, 3));
        background.setStroke(dp(context, 1), accentColor == WARNING ? WARNING : BORDER);
        card.setBackgroundDrawable(background);
        addText(context, card, title, 16, true, TEXT);
        addSpacer(context, card, 5);
        addText(context, card, message, 14, false, MUTED);
        parent.addView(card, matchWrap());
        addSpacer(context, parent, 8);
    }

    static LinearLayout newCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 12), dp(context, 11), dp(context, 12), dp(context, 11));
        GradientDrawable background = new GradientDrawable();
        background.setColor(CARD);
        background.setCornerRadius(dp(context, 3));
        background.setStroke(dp(context, 1), BORDER);
        card.setBackgroundDrawable(background);
        return card;
    }

    static void addText(Context context, LinearLayout parent, String value, int size, boolean bold, int color) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        text.setLineSpacing(dp(context, 2), 1.0f);
        parent.addView(text, matchWrap());
    }

    static void addButton(Context context, LinearLayout parent, String label, View.OnClickListener listener) {
        Button button = new Button(context);
        button.setText(label);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(context, 3);
        params.bottomMargin = dp(context, 6);
        parent.addView(button, params);
    }

    static void addSpacer(Context context, LinearLayout parent, int heightDp) {
        View spacer = new View(context);
        parent.addView(spacer, new LinearLayout.LayoutParams(1, dp(context, heightDp)));
    }

    static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}
