package com.errorphone.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends Activity {
    private static final MediaType JSON = MediaType.parse("application/json");
    private static final String PREFS = "errorphone";

    private final OkHttpClient http = new OkHttpClient.Builder()
            .retryOnConnectionFailure(true)
            .build();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private EditText serverInput;
    private EditText tokenInput;
    private TextView statusText;
    private TextView statsText;
    private ImageView screenView;
    private Button sessionButton;
    private EditText packageInput;
    private EditText apkInput;

    private String sessionId;
    private boolean streaming;
    private long lastFrameAt;
    private int frameCount;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(7, 9, 16));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(18), dp(14), dp(24));
        root.setBackgroundColor(Color.rgb(7, 9, 16));
        scroll.addView(root);
        setContentView(scroll);

        root.addView(label("ERRORPHONE", 25, Color.WHITE, true));
        root.addView(label("Cloud Android Studio", 13, muted(), false));
        root.addView(space(14));
        root.addView(buildConnectionCard());
        root.addView(space(12));
        root.addView(buildScreenCard());
        root.addView(space(12));
        root.addView(buildAppCard());
        root.addView(space(12));
        root.addView(buildControlCard());

        serverInput.setText(prefs.getString("server", "http://192.168.1.10:8080"));
        tokenInput.setText(prefs.getString("token", ""));

        handler.postDelayed(this::startSession, 350);
    }

    @Override
    protected void onDestroy() {
        streaming = false;
        super.onDestroy();
    }

    private LinearLayout buildConnectionCard() {
        LinearLayout card = card();
        card.addView(label("CONNECTION", 12, muted(), true));
        card.addView(space(9));

        serverInput = input("Server URL");
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        card.addView(serverInput);
        card.addView(space(7));

        tokenInput = input("API token");
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(tokenInput);
        card.addView(space(10));

        sessionButton = primaryButton("START CLOUD PHONE");
        card.addView(sessionButton);

        statusText = label("Connecting...", 13, Color.rgb(255, 201, 85), false);
        statusText.setPadding(0, dp(10), 0, 0);
        card.addView(statusText);

        sessionButton.setOnClickListener(v -> {
            if (sessionId == null) startSession();
            else stopSession();
        });
        return card;
    }

    private LinearLayout buildScreenCard() {
        LinearLayout card = card();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label("REMOTE SCREEN", 12, muted(), true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        statsText = label("OFFLINE", 11, Color.rgb(155, 159, 177), true);
        statsText.setPadding(dp(8), dp(5), dp(8), dp(5));
        statsText.setBackground(rounded(Color.rgb(35, 38, 56), dp(20), 0));
        header.addView(statsText);
        card.addView(header);
        card.addView(space(9));

        screenView = new ImageView(this);
        screenView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        screenView.setBackground(rounded(Color.rgb(12, 14, 24), dp(12),
                Color.rgb(38, 42, 61)));
        screenView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(380)));
        screenView.setOnTouchListener((view, event) -> {
            if (sessionId == null) return true;
            if (event.getAction() == MotionEvent.ACTION_DOWN ||
                    event.getAction() == MotionEvent.ACTION_MOVE ||
                    event.getAction() == MotionEvent.ACTION_UP) {
                sendTouch(event.getX() / view.getWidth(), event.getY() / view.getHeight());
            }
            return true;
        });
        card.addView(screenView);
        return card;
    }

    private LinearLayout buildAppCard() {
        LinearLayout card = card();
        card.addView(label("APPS", 12, muted(), true));
        card.addView(space(9));

        packageInput = input("Android package name (com.example.app)");
        card.addView(packageInput);
        card.addView(space(7));
        Button launch = primaryButton("LAUNCH PACKAGE");
        card.addView(launch);
        launch.setOnClickListener(v -> postControl("/launch",
                "{\"package\":" + JSONObject.quote(packageInput.getText().toString().trim()) + "}"));

        card.addView(space(10));
        apkInput = input("Direct APK download URL");
        card.addView(apkInput);
        card.addView(space(7));
        Button install = primaryButton("INSTALL APK");
        card.addView(install);
        install.setOnClickListener(v -> postControl("/install",
                "{\"url\":" + JSONObject.quote(apkInput.getText().toString().trim()) + "}"));

        card.addView(space(7));
        Button apps = secondaryButton("LIST INSTALLED THIRD-PARTY APPS");
        card.addView(apps);
        apps.setOnClickListener(v -> listApps());
        return card;
    }

    private LinearLayout buildControlCard() {
        LinearLayout card = card();
        card.addView(label("CONTROLS", 12, muted(), true));
        card.addView(space(9));

        EditText textInput = input("Text to type");
        card.addView(textInput);
        card.addView(space(7));
        Button sendText = primaryButton("SEND TEXT");
        card.addView(sendText);
        sendText.setOnClickListener(v ->
                postControl("/text", "{\"text\":" +
                        JSONObject.quote(textInput.getText().toString()) + "}"));
        card.addView(space(10));

        LinearLayout keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        card.addView(keyboard);
        addKeyRow(keyboard, "BACK", 4, "HOME", 3, "MENU", 82);
        addKeyRow(keyboard, "POWER", 26, "VOL+", 24, "VOL-", 25);
        addKeyRow(keyboard, "ENTER", 66, "DELETE", 67, "APP", 64);
        return card;
    }

    private void addKeyRow(LinearLayout keyboard, Object... items) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < items.length; i += 2) {
            Button button = new Button(this);
            button.setText(String.valueOf(items[i]));
            button.setTextSize(11);
            button.setTextColor(Color.WHITE);
            button.setBackground(rounded(Color.rgb(38, 42, 61), dp(8), 0));
            button.setStateListAnimator(null);
            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(0, dp(44), 1);
            params.setMargins(dp(2), dp(2), dp(2), dp(2));
            row.addView(button, params);
            int keycode = (Integer) items[i + 1];
            button.setOnClickListener(v -> postControl("/key",
                    "{\"key\":" + keycode + "}"));
        }
        keyboard.addView(row);
    }

    private void startSession() {
        prefs.edit()
                .putString("server", serverInput.getText().toString().trim())
                .putString("token", tokenInput.getText().toString().trim())
                .apply();

        statusText.setText("Starting cloud Android...");
        statusText.setTextColor(Color.rgb(255, 201, 85));
        sessionButton.setEnabled(false);
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions")
                        .post(RequestBody.create(new byte[0], null))
                        .header("Authorization", "Bearer " + token())
                        .build();
                try (Response response = http.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        throw new IOException(response.body().string());
                    }
                    JSONObject body = new JSONObject(response.body().string());
                    sessionId = body.getString("id");
                }
                runOnUiThread(() -> {
                    sessionButton.setEnabled(true);
                    sessionButton.setText("STOP CLOUD PHONE");
                    statusText.setText("Cloud phone ready");
                    statusText.setTextColor(Color.rgb(111, 222, 158));
                    streaming = true;
                    lastFrameAt = 0;
                    frameCount = 0;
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
        statsText.setText("OFFLINE");
        sessionButton.setText("START CLOUD PHONE");
        if (id == null) return;
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions/" + id)
                        .delete()
                        .header("Authorization", "Bearer " + token())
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
                        .header("Authorization", "Bearer " + token())
                        .build();
                try (Response response = http.newCall(request).execute()) {
                    if (!response.isSuccessful()) throw new IOException();
                    byte[] bytes = response.body().bytes();
                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    int latency = (int) (System.currentTimeMillis() - started);
                    frameCount++;
                    runOnUiThread(() -> {
                        if (bitmap != null) {
                            screenView.setImageBitmap(bitmap);
                            long now = System.currentTimeMillis();
                            if (lastFrameAt == 0) lastFrameAt = now;
                            if (now - lastFrameAt >= 1000) {
                                statsText.setText(frameCount + " FPS  " + latency + " ms");
                                frameCount = 0;
                                lastFrameAt = now;
                            }
                        }
                    });
                }
            } catch (Exception ignored) {
                runOnUiThread(() -> statsText.setText("RETRY"));
            }
            handler.postDelayed(this::pollScreen, 70);
        }).start();
    }

    private void sendTouch(float x, float y) {
        postControl("/touch", "{\"x\":" + x + ",\"y\":" + y + "}");
    }

    private void postControl(String action, String body) {
        if (sessionId == null) {
            statusText.setText("Start the cloud phone first");
            return;
        }
        String id = sessionId;
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions/" + id + action)
                        .post(RequestBody.create(body, JSON))
                        .header("Authorization", "Bearer " + token())
                        .build();
                http.newCall(request).execute().close();
            } catch (Exception error) {
                runOnUiThread(() -> statusText.setText(error.getMessage()));
            }
        }).start();
    }

    private void listApps() {
        if (sessionId == null) return;
        String id = sessionId;
        new Thread(() -> {
            try {
                Request request = new Request.Builder()
                        .url(baseUrl() + "/api/sessions/" + id + "/apps")
                        .header("Authorization", "Bearer " + token())
                        .build();
                try (Response response = http.newCall(request).execute()) {
                    if (!response.isSuccessful()) throw new IOException();
                    JSONObject body = new JSONObject(response.body().string());
                    JSONArray apps = body.getJSONArray("apps");
                    runOnUiThread(() -> {
                        if (apps.length() > 0) {
                            packageInput.setText(apps.optString(0));
                            statusText.setText(apps.length() + " third-party apps; first package selected");
                        } else {
                            statusText.setText("No third-party apps found");
                        }
                    });
                }
            } catch (Exception ignored) {
                runOnUiThread(() -> statusText.setText("Could not list apps"));
            }
        }).start();
    }

    private String baseUrl() {
        String value = serverInput.getText().toString().trim();
        while (value.endsWith("/")) value = value.substring(0, value.length() - 1);
        return value;
    }

    private String token() {
        return tokenInput.getText().toString().trim();
    }

    private LinearLayout card() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(dp(14), dp(14), dp(14), dp(14));
        view.setBackground(rounded(Color.rgb(18, 21, 34), dp(16),
                Color.rgb(31, 35, 54)));
        return view;
    }

    private EditText input(String hint) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setHintTextColor(Color.rgb(111, 115, 133));
        view.setTextColor(Color.WHITE);
        view.setSingleLine(true);
        view.setTextSize(14);
        view.setPadding(dp(12), dp(11), dp(12), dp(11));
        view.setBackground(rounded(Color.rgb(11, 13, 24), dp(10),
                Color.rgb(43, 47, 68)));
        return view;
    }

    private Button primaryButton(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextSize(13);
        button.setTextColor(Color.WHITE);
        button.setBackground(rounded(Color.rgb(124, 77, 255), dp(10), 0));
        button.setStateListAnimator(null);
        return button;
    }

    private Button secondaryButton(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextSize(12);
        button.setTextColor(Color.rgb(210, 213, 226));
        button.setBackground(rounded(Color.rgb(38, 42, 61), dp(10), 0));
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

    private GradientDrawable rounded(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radius);
        drawable.setColor(fill);
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private View space(int size) {
        View view = new View(this);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(size)));
        return view;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private int muted() {
        return Color.rgb(155, 159, 177);
    }
}
