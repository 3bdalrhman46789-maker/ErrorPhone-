package com.errorphone.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends Activity {
    private static final MediaType JSON = MediaType.parse("application/json");

    private EditText serverInput;
    private EditText tokenInput;
    private TextView statusText;
    private TextView latencyText;
    private ImageView screenView;
    private Button sessionButton;

    private final OkHttpClient http = new OkHttpClient();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final int background = Color.rgb(8, 10, 18);
    private final int card = Color.rgb(18, 21, 34);
    private final int purple = Color.rgb(124, 77, 255);
    private final int text = Color.rgb(246, 247, 251);
    private final int muted = Color.rgb(155, 159, 177);

    private String sessionId;
    private boolean streaming;

    @Override
    public void onCreate(Bundle saved) {
        super.onCreate(saved);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        root.setBackgroundColor(background);
        scroll.addView(root);
        setContentView(scroll);

        TextView title = label("ERRORPHONE", 24, text, true);
        title.setPadding(0, 0, 0, dp(2));
        root.addView(title);
        root.addView(label("Self-hosted Cloud Android", 13, muted, false));
        root.addView(dpSpace(16));

        root.addView(buildProviderCard());
        root.addView(dpSpace(12));
        root.addView(buildConnectionCard());
        root.addView(dpSpace(12));
        root.addView(buildScreenCard());
        root.addView(dpSpace(12));
        root.addView(buildKeyboardCard());
    }

    private LinearLayout buildProviderCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));
        cardView.addView(label("NO SERVER? USE UGPHONE", 12, muted, true));
        cardView.addView(dpSpace(8));

        Button openProvider = primaryButton("OPEN UGPHONE");
        cardView.addView(openProvider);
        openProvider.setOnClickListener(v -> openUgphone());

        TextView note = label(
                "Opens the UGPhone app or website. UGPhone runs separately; this app cannot control it without an official API.",
                12, muted, false);
        note.setPadding(0, dp(8), 0, 0);
        cardView.addView(note);
        return cardView;
    }

    private void openUgphone() {
        Intent providerApp = getPackageManager().getLaunchIntentForPackage("com.tykeji.ugphone");
        try {
            if (providerApp != null) {
                startActivity(providerApp);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://ugphone.com/")));
            }
        } catch (ActivityNotFoundException error) {
            statusText.setText("Could not open UGPhone or a web browser");
            statusText.setTextColor(Color.rgb(255, 107, 107));
        }
    }

    private LinearLayout buildConnectionCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));
        cardView.addView(label("CONTROL SERVER", 12, muted, true));
        cardView.addView(dpSpace(10));

        serverInput = input("http://192.168.1.10:8080");
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        cardView.addView(serverInput);
        cardView.addView(dpSpace(8));

        tokenInput = input("API token");
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        cardView.addView(tokenInput);
        cardView.addView(dpSpace(10));

        sessionButton = primaryButton("START CLOUD PHONE");
        cardView.addView(sessionButton);

        statusText = label("Disconnected", 13, Color.rgb(255, 200, 87), false);
        statusText.setPadding(0, dp(10), 0, 0);
        cardView.addView(statusText);

        sessionButton.setOnClickListener(v -> {
            if (sessionId == null) startSession();
            else stopSession();
        });
        return cardView;
    }

    private LinearLayout buildScreenCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label("REMOTE SCREEN", 12, muted, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        latencyText = label("OFFLINE", 11, Color.rgb(155, 159, 177), true);
        latencyText.setPadding(dp(8), dp(5), dp(8), dp(5));
        latencyText.setBackground(createRounded(Color.rgb(35, 38, 56), dp(20), 0));
        header.addView(latencyText);
        cardView.addView(header);
        cardView.addView(dpSpace(10));

        screenView = new ImageView(this);
        screenView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        screenView.setBackground(createRounded(Color.rgb(12, 14, 24), dp(14),
                Color.rgb(38, 42, 61)));
        screenView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(360)));
        screenView.setOnTouchListener((view, event) -> {
            if (sessionId != null && event.getAction() == MotionEvent.ACTION_UP) {
                float x = event.getX() / view.getWidth();
                float y = event.getY() / view.getHeight();
                sendTouch(x, y);
            }
            return true;
        });
        cardView.addView(screenView);
        return cardView;
    }

    private LinearLayout buildKeyboardCard() {
        LinearLayout cardView = card();
        cardView.setPadding(dp(14), dp(14), dp(14), dp(14));
        cardView.addView(label("REMOTE CONTROLS", 12, muted, true));
        cardView.addView(dpSpace(10));

        EditText textInput = input("Type text");
        cardView.addView(textInput);
        cardView.addView(dpSpace(8));

        Button textButton = primaryButton("SEND TEXT");
        cardView.addView(textButton);
        textButton.setOnClickListener(v -> sendText(textInput.getText().toString()));
        cardView.addView(dpSpace(10));

        LinearLayout keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        cardView.addView(keyboard);
        addKeyRow(keyboard, "BACK", 4, "HOME", 3, "MENU", 82);
        addKeyRow(keyboard, "POWER", 26, "VOL+", 24, "VOL-", 25);
        addKeyRow(keyboard, "APP", 64, "ENTER", 66, "DELETE", 67);
        return cardView;
    }

    private void addKeyRow(LinearLayout keyboard, Object... items) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < items.length; i += 2) {
            String label = String.valueOf(items[i]);
            int keycode = (Integer) items[i + 1];
            Button button = new Button(this);
            button.setText(label);
            button.setTextSize(11);
            button.setTextColor(text);
            button.setBackground(createRounded(Color.rgb(38, 42, 61), dp(8), 0));
            button.setStateListAnimator(null);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(44), 1);
            params.setMargins(dp(2), dp(2), dp(2), dp(2));
            row.addView(button, params);
            button.setOnClickListener(v -> sendKey(keycode));
        }
        keyboard.addView(row);
    }

    private void startSession() {
        statusText.setText("Starting a cloud Android instance...");
        statusText.setTextColor(Color.rgb(255, 200, 87));
        sessionButton.setEnabled(false);

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions")
                        .post(RequestBody.create(new byte[0], null))
                        .header("Authorization", "Bearer " + tokenInput.getText().toString().trim())
                        .build();
                try (Response response = http.newCall(request).execute()) {
                    if (!response.isSuccessful()) throw new IOException(response.body().string());
                    JSONObject body = new JSONObject(response.body().string());
                    sessionId = body.getString("id");
                }
                runOnUiThread(() -> {
                    sessionButton.setEnabled(true);
                    sessionButton.setText("STOP CLOUD PHONE");
                    statusText.setText("Cloud phone connected");
                    statusText.setTextColor(Color.rgb(111, 222, 158));
                    streaming = true;
                    pollScreen();
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    sessionButton.setEnabled(true);
                    statusText.setText(error.getMessage());
                    statusText.setTextColor(Color.rgb(255, 107, 107));
                });
            }
        }).start();
    }

    private void stopSession() {
        streaming = false;
        String id = sessionId;
        sessionId = null;
        statusText.setText("Stopped");
        latencyText.setText("OFFLINE");
        sessionButton.setText("START CLOUD PHONE");
        if (id == null) return;

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions/" + id)
                        .delete()
                        .header("Authorization", "Bearer " + tokenInput.getText().toString().trim())
                        .build();
                http.newCall(request).execute().close();
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void pollScreen() {
        if (!streaming || sessionId == null) return;
        String id = sessionId;
        long started = System.currentTimeMillis();

        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions/" + id + "/screen")
                        .header("Authorization", "Bearer " + tokenInput.getText().toString().trim())
                        .build();
                try (Response response = http.newCall(request).execute()) {
                    if (!response.isSuccessful()) throw new IOException();
                    byte[] bytes = response.body().bytes();
                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    int latency = (int) (System.currentTimeMillis() - started);
                    runOnUiThread(() -> {
                        if (bitmap != null) screenView.setImageBitmap(bitmap);
                        latencyText.setText(latency + " ms");
                        latencyText.setBackground(createRounded(Color.rgb(20, 48, 43), dp(20), 0));
                        latencyText.setTextColor(Color.rgb(111, 222, 158));
                    });
                }
            } catch (Exception ignored) {
                runOnUiThread(() -> latencyText.setText("RETRY"));
            }
            handler.postDelayed(this::pollScreen, 500);
        }).start();
    }

    private void sendTouch(float x, float y) {
        postControl("/touch", "{\"x\":" + x + ",\"y\":" + y + "}");
    }

    private void sendKey(int key) {
        postControl("/key", "{\"key\":" + key + "}");
    }

    private void sendText(String value) {
        if (value.isEmpty()) return;
        postControl("/text", "{\"text\":" + JSONObject.quote(value) + "}");
    }

    private void postControl(String action, String body) {
        if (sessionId == null) return;
        String id = sessionId;
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions/" + id + action)
                        .post(RequestBody.create(body, JSON))
                        .header("Authorization", "Bearer " + tokenInput.getText().toString().trim())
                        .build();
                http.newCall(request).execute().close();
            } catch (Exception ignored) {
            }
        }).start();
    }

    private String baseUrl() {
        String value = serverInput.getText().toString().trim();
        while (value.endsWith("/")) value = value.substring(0, value.length() - 1);
        return value;
    }

    private LinearLayout card() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setBackground(createRounded(card, dp(16), Color.rgb(31, 35, 54)));
        return view;
    }

    private EditText input(String hint) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setHintTextColor(Color.rgb(111, 115, 133));
        view.setTextColor(text);
        view.setSingleLine(true);
        view.setTextSize(14);
        view.setPadding(dp(12), dp(11), dp(12), dp(11));
        view.setBackground(createRounded(Color.rgb(11, 13, 24), dp(10),
                Color.rgb(43, 47, 68)));
        return view;
    }

    private Button primaryButton(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextSize(13);
        button.setTextColor(Color.WHITE);
        button.setBackground(createRounded(purple, dp(10), 0));
        button.setStateListAnimator(null);
        return button;
    }

    private TextView label(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        return view;
    }

    private GradientDrawable createRounded(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radius);
        drawable.setColor(fill);
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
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
