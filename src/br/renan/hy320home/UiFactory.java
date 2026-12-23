package br.renan.hy320home;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.widget.TextView;

/** Pequenos utilitarios de interface, sem bibliotecas externas. */
final class UiFactory {

    static final int COLOR_BG = Color.rgb(10, 12, 16);
    static final int COLOR_CARD = Color.rgb(24, 28, 38);
    static final int COLOR_CARD_FOCUSED = Color.rgb(38, 44, 60);
    static final int COLOR_ACCENT = Color.rgb(255, 255, 255);
    static final int COLOR_TEXT = Color.rgb(245, 248, 255);
    static final int COLOR_MUTED = Color.rgb(160, 170, 185);

    private static Typeface regular;
    private static Typeface medium;

    private UiFactory() {
    }

    static int dp(Context context, int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    /**
     * Fundo com foco bem visivel para D-pad: borda clara e fundo
     * mais claro quando focado ou pressionado.
     */
    static StateListDrawable focusBackground(Context context, int cornerDp) {
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.argb(70, 255, 255, 255));
        focused.setCornerRadius(dp(context, cornerDp));
        focused.setStroke(dp(context, 3), COLOR_ACCENT);

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.argb(24, 255, 255, 255));
        normal.setCornerRadius(dp(context, cornerDp));
        normal.setStroke(dp(context, 1), Color.argb(80, 255, 255, 255));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{android.R.attr.state_selected}, focused);
        states.addState(new int[]{android.R.attr.state_pressed}, focused);
        states.addState(new int[]{}, normal);
        return states;
    }

    static TextView text(Context context, String value, float sizeSp,
                         int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        try {
            if (regular == null) {
                regular = Typeface.createFromAsset(context.getAssets(),
                        "fonts/Montserrat-Regular.ttf");
                medium = Typeface.createFromAsset(context.getAssets(),
                        "fonts/Montserrat-Medium.ttf");
            }
            view.setTypeface(bold ? medium : regular);
        } catch (Exception ignored) {
            if (bold) view.setTypeface(view.getTypeface(), Typeface.BOLD);
        }
        view.setIncludeFontPadding(false);
        return view;
    }
}
