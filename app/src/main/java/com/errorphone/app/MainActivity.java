package com.errorphone.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity {
    private EditText serverInput;
    private TextView statusText;
    private TextView screenText;
    private TextView latencyText;

    private final int background = Color.rgb(8, 10, 18);
    private final int card = Color.rgb(18, 21, 34);
    private final int purple = Color.rgb(124, 77, 255);
    private final int text = Color.rgb(246, 247, 251);
    private final int muted = Color.rgb(155, 159, 177);

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        root.setBackgroundColor(background);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = label("ERRORPHONE", 24, text, false);
        title.setPadding(0, 0, 0, dp(2));
        root.addView(title);

        TextView subtitle = label("Cloud Android Console", 13, muted, false);
        root.addView(subtitle);

        root.addView(dpSpace(16));
        root.addView(buildConnectionCard());
        root.addView(dpSpace(12));
        root.addView(buildScreenCard());
        root.addView(dpSpace(12));
        root.addView(buildKeyboardCard());
    }

    private LinearLayout buildConnectionCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView heading = label("SERVER CONNECTION", 12, muted, true);
        cardView.addView(heading);
        cardView.addView(dpSpace(10));

        serverInput = new EditText(this);
        serverInput.setHint("wss://server.example.com");
        serverInput.setHintTextColor(Color.rgb(111, 115, 133));
        serverInput.setTextColor(text);
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        serverInput.setSingleLine(true);
        serverInput.setTextSize(14);
        serverInput.setPadding(dp(12), dp(11), dp(12), dp(11));
        serverInput.setBackground(createRounded(Color.rgb(11, 13, 24), dp(10), Color.rgb(43, 47, 68)));
        cardView.addView(serverInput);

        cardView.addView(dpSpace(10));
        Button connect = primaryButton("CONNECT");
        cardView.addView(connect);

        statusText = label("Disconnected", 13, Color.rgb(255, 200, 87), false);
        statusText.setPadding(0, dp(10), 0, 0);
        cardView.addView(statusText);

        connect.setOnClickListener(v -> connect());
        return cardView;
    }

    private LinearLayout buildScreenCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView heading = label("REMOTE SCREEN", 12, muted, true);
        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        header.addView(heading, headingParams);

        latencyText = label("0 ms", 11, Color.rgb(111, 222, 158), true);
        latencyText.setPadding(dp(8), dp(5), dp(8), dp(5));
        latencyText.setBackground(createRounded(Color.rgb(20, 48, 43), dp(20), 0));
        header.addView(latencyText);
        cardView.addView(header);

        cardView.addView(dpSpace(10));
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setGravity(Gravity.CENTER);
        screen.setBackground(createRounded(Color.rgb(12, 14, 24), dp(14), Color.rgb(38, 42, 61)));
        LinearLayout.LayoutParams screenParams =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(220));
        screen.setLayoutParams(screenParams);

        TextView monitor = label("PHONE", 34, Color.rgb(47, 51, 73), true);
        monitor.setGravity(Gravity.CENTER);
        screen.addView(monitor);

        screenText = label("Waiting for a cloud connection", 12, muted, false);
        screenText.setGravity(Gravity.CENTER);
        screenText.setPadding(dp(18), dp(8), dp(18), 0);
        screen.addView(screenText);

        cardView.addView(screen);
        return cardView;
    }

    private LinearLayout buildKeyboardCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView heading = label("REMOTE KEYBOARD", 12, muted, true);
        cardView.addView(heading);
        cardView.addView(dpSpace(10));

        LinearLayout keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        cardView.addView(keyboard);

        addKeyRow(keyboard, "ESC", "TAB", "CTRL", "ALT", "SHIFT");
        addKeyRow(keyboard, "←", "↑", "↓", "→", "ENTER");
        addKeyRow(keyboard, "FN", "HOME", "END", "PGUP", "PGDN");
        addKeyRow(keyboard, "BACK", "DEL", "SPACE");
        return cardView;
    }

    private LinearLayout card() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setBackground(createRounded(card, dp(16), Color.rgb(31, 35, 54)));
        return view;
    }

    private Button primaryButton(String textValue) {
        Button button = new Button(this);
        button.setText(textValue);
        button.setTextSize(13);
        button.setAllCaps(true);
        button.setTextColor(Color.WHITE);
        button.setBackground(createRounded(purple, dp(10), 0));
        button.setStateListAnimator(null);
        return button;
    }

    private void addKeyRow(LinearLayout keyboard, String... labels) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String label : labels) {
            Button button = new Button(this);
            button.setText(label);
            button.setTextSize(10);
            button.setTextColor(text);
            button.setBackground(createRounded(Color.rgb(38, 42, 61), dp(8), 0));
            button.setStateListAnimator(null);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(42), 1);
            params.setMargins(dp(2), dp(2), dp(2), dp(2));
            row.addView(button, params);
            button.setOnClickListener(v -> {
                statusText.setText(String.format(Locale.US, "Key selected: %s", label));
                statusText.setTextColor(Color.rgb(255, 200, 87));
            });
        }
        keyboard.addView(row);
    }

    private void connect() {
        String url = serverInput.getText().toString().trim();
        if (url.isEmpty()) {
            statusText.setText("Enter a server URL first");
            statusText.setTextColor(Color.rgb(255, 200, 87));
            return;
        }
        if (!(url.startsWith("ws://") || url.startsWith("wss://"))) {
            statusText.setText("Use a ws:// or wss:// server address");
            statusText.setTextColor(Color.rgb(255, 107, 107));
            return;
        }

        statusText.setText("Server target saved — no streaming bridge installed");
        statusText.setTextColor(Color.rgb(255, 200, 87));
        screenText.setText("Configure a secure WebRTC or WebSocket bridge to stream the device");
        latencyText.setText("-- ms");
    }

    private TextView label(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable createRounded(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radius);
        drawable.setColor(fill);
        if (stroke != 0) {
            drawable.setStroke(dp(1), stroke);
        }
        return drawable;
    }

    private View dpSpace(int size) {
        View view = new View(this);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(size)));
        return view;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }
}
