package com.nexora.mobile;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int NAVY = Color.rgb(11, 36, 82);
    static final int BLUE = Color.rgb(30, 111, 242);
    static final int ORANGE = Color.rgb(245, 154, 35);
    static final int PAPER = Color.rgb(244, 247, 252);
    static final int BORDER = Color.rgb(223, 230, 241);
    static final int MUTED = Color.rgb(95, 114, 140);
    static final int GREEN = Color.rgb(30, 158, 98);
    static final int SOFT_BLUE = Color.rgb(235, 243, 255);
    final Context context;
    private final Integer previewTextSize;
    private final Boolean previewContrast;

    Ui(Context context) {
        this(context, null, null);
    }

    Ui(Context context, Integer previewTextSize, Boolean previewContrast) {
        this.context = context;
        this.previewTextSize = previewTextSize;
        this.previewContrast = previewContrast;
    }

    static boolean darkMode(Context context) {
        return context.getSharedPreferences("acessibilidade", 0).getBoolean("temaEscuro", false);
    }

    int paper() { return darkMode(context) ? 0xff111b2c : PAPER; }
    int surface() { return darkMode(context) ? 0xff1b2940 : Color.WHITE; }
    int border() { return darkMode(context) ? 0xff415473 : BORDER; }
    int softBlue() { return darkMode(context) ? 0xff253b61 : SOFT_BLUE; }
    int softGreen() { return darkMode(context) ? 0xff193e34 : 0xffebfaf2; }
    int softOrange() { return darkMode(context) ? 0xff493522 : 0xfffff4e2; }
    int softRed() { return darkMode(context) ? 0xff492732 : 0xffffe7ea; }
    int greenText() { return darkMode(context) ? 0xff8ce0b4 : 0xff167048; }
    int orangeText() { return darkMode(context) ? 0xffffce91 : 0xff8f4e09; }
    int redText() { return darkMode(context) ? 0xffffa9b3 : 0xff9e2a34; }
    int primaryFill() {
        return darkMode(context) || highContrast() ? 0xff0041a5 : BLUE;
    }

    int textColor(int color) {
        if (darkMode(context)) {
            if (color == NAVY) return highContrast() ? Color.WHITE : 0xffedf4ff;
            if (color == MUTED) return highContrast() ? 0xffe3edff : 0xffbecce2;
            if (color == BLUE) return highContrast() ? 0xffd0e4ff : 0xff99c4ff;
        }
        if (highContrast() && color == MUTED) return 0xff1e2d41;
        if (highContrast() && color == BLUE) return 0xff0041a5;
        return color;
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    LinearLayout column() {
        LinearLayout result = new LinearLayout(context);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    LinearLayout row() {
        LinearLayout result = new LinearLayout(context);
        result.setGravity(Gravity.CENTER_VERTICAL);
        return result;
    }

    TextView text(String value, int size, int color, boolean bold) {
        TextView result = new TextView(context);
        result.setText(value);
        result.setTextSize(size * fontScale());
        result.setTextColor(textColor(color));
        result.setFontFeatureSettings("kern");
        result.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        result.setLineSpacing(dp(2), 1);
        return result;
    }

    void addText(LinearLayout parent, String value, int size, boolean bold) {
        TextView text = text(value, size, NAVY, bold);
        parent.addView(text);
        space(parent, 8);
    }

    void space(LinearLayout parent, int height) {
        parent.addView(new View(context), new LinearLayout.LayoutParams(1, dp(height)));
    }

    GradientDrawable background(int color, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(radius));
        return result;
    }

    GradientDrawable outlined(int color, int radius) {
        return outlined(color, radius, border());
    }

    private GradientDrawable outlined(int color, int radius, int stroke) {
        GradientDrawable result = background(color, radius);
        result.setStroke(dp(1), stroke);
        return result;
    }

    void divider(LinearLayout parent) {
        View line = new View(context);
        line.setBackgroundColor(border());
        parent.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }

    LinearLayout card(LinearLayout parent) {
        LinearLayout result = column();
        result.setPadding(dp(16), dp(16), dp(16), dp(16));
        result.setBackground(outlined(surface(), 20));
        result.setElevation(dp(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        parent.addView(result, params);
        return result;
    }

    Button button(String title, boolean primary) {
        Button result = new Button(context);
        result.setText(title);
        result.setAllCaps(false);
        result.setTextSize(15 * fontScale());
        result.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        int actionBlue = textColor(BLUE);
        int[][] states = {{-android.R.attr.state_enabled}, {android.R.attr.state_pressed}, {}};
        result.setTextColor(new ColorStateList(states, new int[]{textColor(MUTED), primary ? Color.WHITE : actionBlue,
                primary ? Color.WHITE : actionBlue}));
        StateListDrawable background = new StateListDrawable();
        background.addState(states[0], outlined(softBlue(), 14));
        background.addState(states[1], outlined(primary ? NAVY : softBlue(), 14, actionBlue));
        background.addState(states[2], outlined(primary ? primaryFill() : surface(), 14, actionBlue));
        result.setBackgroundTintList(null);
        result.setBackground(background);
        result.setMinHeight(dp(48));
        result.setPadding(dp(14), dp(8), dp(14), dp(8));
        return result;
    }

    Button addButton(LinearLayout parent, String title, boolean primary, Runnable action) {
        Button result = button(title, primary);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(50 * fontScale()));
        params.bottomMargin = dp(10);
        parent.addView(result, params);
        result.setOnClickListener(view -> action.run());
        return result;
    }

    EditText field(LinearLayout parent, String label, int inputType) {
        TextView caption = text(label, 12, NAVY, true);
        parent.addView(caption);
        space(parent, 7);
        EditText result = new EditText(context);
        result.setInputType(inputType);
        result.setSingleLine(true);
        result.setTextSize(15 * fontScale());
        result.setTextColor(textColor(NAVY));
        result.setHintTextColor(textColor(MUTED));
        result.setPadding(dp(14), 0, dp(14), 0);
        StateListDrawable fieldBackground = new StateListDrawable();
        fieldBackground.addState(new int[]{android.R.attr.state_focused}, outlined(surface(), 14, textColor(BLUE)));
        fieldBackground.addState(new int[]{}, outlined(surface(), 14));
        result.setBackground(fieldBackground);
        result.setContentDescription(label);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(50 * fontScale()));
        params.bottomMargin = dp(16);
        parent.addView(result, params);
        return result;
    }

    EditText campoNome(LinearLayout parent, String label) {
        EditText nome = field(parent, label, InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nome.setImeHintLocales(new android.os.LocaleList(java.util.Locale.forLanguageTag("pt-BR")));
        return nome;
    }

    EditText passwordField(LinearLayout parent, String label) {
        EditText field = field(parent, label, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        PasswordTransformationMethod masked = PasswordTransformationMethod.getInstance();
        field.setTransformationMethod(masked);
        int index = parent.indexOfChild(field);
        LinearLayout.LayoutParams size = (LinearLayout.LayoutParams) field.getLayoutParams();
        parent.removeViewAt(index);
        FrameLayout box = new FrameLayout(context);
        parent.addView(box, index, size);
        field.setPaddingRelative(field.getPaddingStart(), field.getPaddingTop(), dp(52), field.getPaddingBottom());
        box.addView(field, new FrameLayout.LayoutParams(-1, -1));

        Icon eye = new Icon(context, "eye", MUTED);
        eye.setSelected(true);
        eye.setContentDescription("Mostrar senha");
        eye.setFocusable(true);
        eye.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        box.addView(eye, new FrameLayout.LayoutParams(dp(48), -1, Gravity.END | Gravity.CENTER_VERTICAL));
        eye.setOnClickListener(view -> {
            boolean reveal = field.getTransformationMethod() != null;
            int start = field.getSelectionStart();
            int end = field.getSelectionEnd();
            field.setTransformationMethod(reveal ? null : masked);
            if (start >= 0 && end >= 0) field.setSelection(start, end);
            eye.setSelected(!reveal);
            eye.setContentDescription(reveal ? "Ocultar senha" : "Mostrar senha");
            eye.invalidate();
        });
        return field;
    }

    static int textSizeLevel(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences("acessibilidade", 0);
        int saved = prefs.getInt("tamanhoTexto", prefs.getBoolean("fontes", false) ? 2 : 0);
        return Math.max(0, Math.min(2, saved));
    }

    float fontScale() {
        int level = previewTextSize == null ? textSizeLevel(context) : previewTextSize;
        return level == 2 ? 1.25f : level == 1 ? 1.12f : 1f;
    }

    private boolean highContrast() {
        return previewContrast == null
                ? context.getSharedPreferences("acessibilidade", 0).getBoolean("contraste", false)
                : previewContrast;
    }

    TextView statusBadge(String label) {
        int foreground = BLUE;
        int background = softBlue();
        switch (label) {
            case "Em execução": case "Em pausa": case "Pausada": case "Pendente":
                foreground = orangeText(); background = softOrange(); break;
            case "Concluída": case "Encerrada": case "Aprovado": case "Ativo":
                foreground = greenText(); background = softGreen(); break;
            case "Cancelada": case "Reprovado": case "Inativo":
                foreground = redText(); background = softRed(); break;
        }
        TextView badge = text(label, 12, foreground, true);
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        badge.setBackground(background(background, 10));
        return badge;
    }

    void info(LinearLayout parent, String title, String description, String icon) {
        LinearLayout card = card(parent);
        Icon symbol = new Icon(context, icon, BLUE);
        card.addView(symbol, new LinearLayout.LayoutParams(dp(36), dp(36)));
        space(card, 12);
        addText(card, title, 17, true);
        card.addView(text(description, 14, MUTED, false));
    }

    void item(LinearLayout parent, String title, String subtitle, String status, String icon, Runnable action) {
        LinearLayout card = card(parent);
        LinearLayout row = row();
        Icon symbol = new Icon(context, icon, BLUE);
        symbol.setBackground(background(softBlue(), 13));
        row.addView(symbol, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout details = column();
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        params.leftMargin = dp(12);
        row.addView(details, params);
        details.addView(text(title, 15, NAVY, true));
        space(details, 4);
        details.addView(text(subtitle, 12, MUTED, false));
        if (!status.isEmpty()) {
            space(details, 7);
            details.addView(statusBadge(status), new LinearLayout.LayoutParams(-2, -2));
        }
        row.addView(new Icon(context, "arrow", MUTED), new LinearLayout.LayoutParams(dp(18), dp(18)));
        card.addView(row);
        card.setContentDescription(title + ". " + subtitle + ". " + status);
        card.setFocusable(true);
        card.setOnClickListener(view -> action.run());
    }

    static final class Icon extends View {
        private final String name;
        private final Paint paint = new Paint(3);
        private final Path path = new Path();

        Icon(Context context, String name, int color) {
            super(context);
            this.name = name;
            paint.setColor(new Ui(context).textColor(color));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.7f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.save();
            float unit = Math.min(getWidth(), getHeight()) / 32f;
            canvas.translate((getWidth() - 24 * unit) / 2, (getHeight() - 24 * unit) / 2);
            canvas.scale(unit, unit);
            path.reset();
            switch (name) {
                case "home":
                case "house":
                    path.moveTo(2, 11); path.lineTo(12, 3); path.lineTo(22, 11);
                    path.moveTo(5, 10); path.lineTo(5, 21); path.lineTo(19, 21); path.lineTo(19, 10);
                    path.moveTo(9, 21); path.lineTo(9, 14); path.lineTo(15, 14); path.lineTo(15, 21);
                    canvas.drawPath(path, paint);
                    break;
                case "person":
                case "users":
                    canvas.drawCircle(12, 7, 4, paint);
                    canvas.drawArc(4, 13, 20, 28, 180, 180, false, paint);
                    break;
                case "eye":
                    path.reset();
                    path.moveTo(2, 12);
                    path.quadTo(12, 0, 22, 12);
                    path.quadTo(12, 24, 2, 12);
                    path.close();
                    canvas.drawPath(path, paint);
                    canvas.drawCircle(12, 12, 3, paint);
                    if (isSelected()) canvas.drawLine(3, 3, 21, 21, paint);
                    break;
                case "guide":
                    canvas.drawCircle(12, 12, 9, paint);
                    path.moveTo(9, 9);
                    path.cubicTo(9, 5, 16, 5, 15.5f, 9);
                    path.cubicTo(15.5f, 11, 12, 11, 12, 14);
                    canvas.drawPath(path, paint);
                    canvas.drawPoint(12, 17, paint);
                    break;
                case "bell":
                    path.moveTo(5, 17); path.lineTo(7, 14); path.lineTo(7, 8);
                    path.cubicTo(7, 1, 17, 1, 17, 8); path.lineTo(17, 14); path.lineTo(19, 17); path.close();
                    canvas.drawPath(path, paint);
                    canvas.drawArc(10, 17, 14, 22, 0, 180, false, paint);
                    break;
                case "plus":
                    canvas.drawLine(12, 5, 12, 19, paint); canvas.drawLine(5, 12, 19, 12, paint);
                    break;
                case "back":
                    path.moveTo(15, 5); path.lineTo(8, 12); path.lineTo(15, 19);
                    canvas.drawPath(path, paint);
                    break;
                case "arrow":
                    path.moveTo(9, 5); path.lineTo(16, 12); path.lineTo(9, 19);
                    canvas.drawPath(path, paint);
                    break;
                case "shield":
                    path.moveTo(12, 2); path.lineTo(21, 6); path.lineTo(19, 17); path.lineTo(12, 22);
                    path.lineTo(5, 17); path.lineTo(3, 6); path.close();
                    canvas.drawPath(path, paint);
                    path.reset(); path.moveTo(8, 12); path.lineTo(11, 15); path.lineTo(16, 9);
                    canvas.drawPath(path, paint);
                    break;
                case "more":
                    for (int i = 5; i <= 19; i += 7) canvas.drawCircle(i, 12, 1, paint);
                    break;
                default:
                    canvas.drawRoundRect(4, 3, 20, 21, 2, 2, paint);
                    canvas.drawLine(8, 8, 16, 8, paint); canvas.drawLine(8, 12, 16, 12, paint);
                    canvas.drawLine(8, 16, 13, 16, paint);
            }
            canvas.restore();
        }
    }
}
