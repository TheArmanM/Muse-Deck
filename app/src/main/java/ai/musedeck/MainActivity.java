package ai.musedeck;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Base64;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewOutlineProvider;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.webkit.Profile;
import androidx.webkit.ProfileStore;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Muse Deck for Android.
 *
 * Each named Muse account gets its own AndroidX WebKit WebView profile.
 * A profile has its own cookies and web storage, so switching accounts does
 * not log the previous account out. Login itself happens on muse.ai; this
 * app never asks for or stores a password.
 */
public class MainActivity extends Activity {
    private static final String HOME_URL = "https://muse.ai";
    private static final String PREFS = "muse_deck";
    private static final int FILE_CHOOSER_REQUEST = 1001;
    private static final int AVATAR_REQUEST = 1002;
    private static final int MAX_LIVE_WEBVIEWS = 4;
    private static final int APP_VERSION_CODE = 12;
    private static final String APP_VERSION_NAME = "0.4.7";
    private static final String UPDATE_JSON_URL =
            "https://raw.githubusercontent.com/TheArmanM/Multi-Agent-Muse/main/update.json";

    private static final int ACCENT = Color.rgb(217, 58, 43);
    private static final int PIRATE_RED = Color.rgb(217, 58, 43);
    private static final int PIRATE_GOLD = Color.rgb(227, 172, 63);
    private static final int PIRATE_WOOD = Color.rgb(109, 68, 35);
    private static final int PIRATE_SEA = Color.rgb(13, 43, 76);

    // Jolly Roger catalog: name, group, role, accessory kind, accent color.
    private static final String[][] JOLLY_ROGERS = {
            {"Luffy", "Kru Topi Jerami", "Kapten", "hat", "#F2C94C"},
            {"Zoro", "Kru Topi Jerami", "Pendekar pedang", "bandana", "#2E7D4F"},
            {"Nami", "Kru Topi Jerami", "Navigator", "orange", "#F08C2E"},
            {"Usopp", "Kru Topi Jerami", "Penembak jitu", "goggles", "#B08A4F"},
            {"Sanji", "Kru Topi Jerami", "Koki kapal", "swirl", "#3A6EA5"},
            {"Chopper", "Kru Topi Jerami", "Dokter kapal", "antler", "#E56B9F"},
            {"Robin", "Kru Topi Jerami", "Arkeolog", "flower", "#7B4FA6"},
            {"Franky", "Kru Topi Jerami", "Tukang kapal", "star", "#2EA8C9"},
            {"Brook", "Kru Topi Jerami", "Musisi", "afro", "#3A3A3A"},
            {"Jinbe", "Kru Topi Jerami", "Juru mudi", "wave", "#2E6EA8"},
            {"Shanks", "Yonko & Legenda", "Yonko", "scar", "#C0392B"},
            {"Whitebeard", "Yonko & Legenda", "Yonko", "moon", "#D9D9D9"},
            {"Roger", "Yonko & Legenda", "Raja Bajak Laut", "stache", "#8E2F2F"},
            {"Kaido", "Yonko & Legenda", "Yonko", "horns", "#4A6FA5"},
            {"Big Mom", "Yonko & Legenda", "Yonko", "bigmom", "#E56B9F"},
            {"Teach", "Yonko & Legenda", "Yonko", "beard", "#4A3728"},
            {"Rayleigh", "Yonko & Legenda", "Raja Kegelapan", "glasses", "#C9A227"},
            {"Ace", "Yonko & Legenda", "Komandan Divisi 2", "flame", "#E67E22"},
            {"Sabo", "Yonko & Legenda", "Kepala Staf Revolusioner", "sabohat", "#2C5F8A"},
            {"Hancock", "Shichibukai & Supernova", "Ratu Bajak Laut", "snake", "#C94F7C"},
            {"Mihawk", "Shichibukai & Supernova", "Pendekar Terkuat", "cross", "#5D6D7E"},
            {"Law", "Shichibukai & Supernova", "Dokter Bedah Kematian", "spots", "#8A8A8A"},
            {"Kid", "Shichibukai & Supernova", "Kapten Kid Pirates", "gear", "#8E2F2F"},
            {"Buggy", "Shichibukai & Supernova", "Badut Bajak Laut", "nose", "#3A7BD5"},
            {"Doflamingo", "Shichibukai & Supernova", "Joker", "feather", "#E56B9F"},
            {"Crocodile", "Shichibukai & Supernova", "Raja Gurun", "hook", "#2E7D4F"},
            {"Kuma", "Shichibukai & Supernova", "Tiran", "paw", "#C94F7C"},
    };

    private static int jrIndex(String name) {
        if (name != null) {
            for (int i = 0; i < JOLLY_ROGERS.length; i++) {
                if (JOLLY_ROGERS[i][0].equals(name)) return i;
            }
        }
        return 0;
    }

    private static String jrRole(String name) {
        return JOLLY_ROGERS[jrIndex(name)][2];
    }
    private static final int TEAL = Color.rgb(45, 212, 191);
    private static final int PINK = Color.rgb(244, 114, 182);
    private static final int GREEN = Color.rgb(74, 222, 128);

    private static final int[] COLOR_CHOICES = {
            Color.rgb(124, 92, 255), // purple
            Color.rgb(14, 165, 164), // teal
            Color.rgb(245, 158, 11), // amber
            Color.rgb(236, 72, 153), // pink
            Color.rgb(59, 130, 246), // blue
            Color.rgb(34, 197, 94)   // green
    };

    private static class Account {
        String id;
        String profileName;
        String name;
        String note;
        int color;
        long lastOpenedAt;
        String avatarPath = "";
        String jollyRoger = "";
        String avatarUrl = "";
        long estimatedTokens;
        long lastActiveAt;
        boolean working;
        boolean loading;
        boolean seenLoggedIn;
        int lastTextLength;

        Account(String id, String profileName, String name, String note, int color, long lastOpenedAt) {
            this.id = id;
            this.profileName = profileName;
            this.name = name;
            this.note = note;
            this.color = color;
            this.lastOpenedAt = lastOpenedAt;
        }

        JSONObject toJson() throws JSONException {
            JSONObject obj = new JSONObject();
            obj.put("id", id);
            obj.put("profileName", profileName);
            obj.put("name", name);
            obj.put("note", note);
            obj.put("color", color);
            obj.put("lastOpenedAt", lastOpenedAt);
            obj.put("avatarPath", avatarPath);
            obj.put("jollyRoger", jollyRoger);
            obj.put("avatarUrl", avatarUrl);
            obj.put("estimatedTokens", estimatedTokens);
            obj.put("lastActiveAt", lastActiveAt);
            return obj;
        }

        static Account fromJson(JSONObject obj) {
            Account account = new Account(
                    obj.optString("id", UUID.randomUUID().toString()),
                    obj.optString("profileName", "muse_" + UUID.randomUUID().toString().replace("-", "")),
                    obj.optString("name", "Muse"),
                    obj.optString("note", ""),
                    obj.optInt("color", ACCENT),
                    obj.optLong("lastOpenedAt", 0L)
            );
            account.avatarPath = obj.optString("avatarPath", "");
            account.jollyRoger = obj.optString("jollyRoger", "");
            account.avatarUrl = obj.optString("avatarUrl", "");
            account.estimatedTokens = obj.optLong("estimatedTokens", 0L);
            account.lastActiveAt = obj.optLong("lastActiveAt", 0L);
            return account;
        }
    }

    private final List<Account> accounts = new ArrayList<>();
    private final LinkedHashMap<String, WebView> webViews = new LinkedHashMap<>(16, 0.75f, true);
    private String activeId;

    private FrameLayout webContainer;
    private FrameLayout pickerOverlay;
    private FrameLayout homeOverlay;
    private LinearLayout homeContent;
    private FrameLayout monitorOverlay;
    private LinearLayout monitorContent;
    private FrameLayout themeOverlay;
    private LinearLayout themeContent;
    private LinearLayout bottomNav;
    private final Map<String, TextView> navIcons = new LinkedHashMap<>();
    private final Map<String, TextView> navLabels = new LinkedHashMap<>();
    private final Map<String, LinearLayout> navItems = new LinkedHashMap<>();
    private String currentTab = "home";
    private int topInsetPx;
    private int bottomInsetPx;
    private TextView vpnTitleText;
    private TextView vpnLocationText;
    private TextView vpnStateText;
    private TextView vpnIpText;
    private String vpnLocation = "";
    private String vpnIp = "";
    private boolean vpnActive;
    private String pendingAvatarAccountId;
    private final Handler monitorHandler = new Handler(Looper.getMainLooper());
    private int updateVersionCode = 0;
    private String updateVersionName = "";
    private String updateNotes = "";
    private String updateApkUrl = "";
    private String updateSha256 = "";
    private boolean updateChecking = false;
    private boolean updateDownloading = false;
    private long lastUpdateCheckAt = 0;
    private final Runnable monitorRunnable = new Runnable() {
        @Override public void run() {
            pollWebViews();
            monitorHandler.postDelayed(this, 4000);
        }
    };
    private FrameLayout popupOverlay;
    private FrameLayout popupContainer;
    private LinearLayout accountList;
    private EditText searchInput;
    private TextView activeTitle;
    private TextView activeSubtitle;
    private TextView activeAvatarText;
    private FrameLayout activeAvatarBox;
    private LinearLayout pickerPanel;
    private TextView agentCountChip;
    private ProgressBar loadProgress;
    private String themeMode = "system"; // system | light | dark
    private boolean darkTheme = true;
    private int bgColor;
    private int panelColor;
    private int cardColor;
    private int cardActiveColor;
    private int borderColor;
    private int textColor;
    private int mutedColor;
    private int noteColor;
    private int accentColor = PIRATE_RED;
    private int accentLightColor = PIRATE_GOLD;
    private WebView popupWebView;
    private ValueCallback<Uri[]> filePathCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        loadTheme();
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            setContentView(buildUnsupportedView());
            return;
        }

        loadAccounts();
        setContentView(buildMainView());
        switchAccount(activeId);
        showHome();
        monitorHandler.postDelayed(monitorRunnable, 2500);
        checkForUpdate(false);
    }

    // ------------------------------------------------------------------ UI

    

    private void loadTheme() {
        themeMode = getSharedPreferences(PREFS, MODE_PRIVATE).getString("theme_mode", "system");
        accentColor = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getInt("accent_color", PIRATE_RED);
        accentLightColor = lighten(accentColor, 0.28f);
        applyThemePalette();
    }

    private void applyThemePalette() {
        boolean systemDark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        darkTheme = "dark".equals(themeMode) || ("system".equals(themeMode) && systemDark);
        if (darkTheme) {
            // Grand Line malam
            bgColor = Color.rgb(10, 30, 54);
            panelColor = Color.rgb(16, 35, 60);
            cardColor = Color.rgb(22, 44, 73);
            cardActiveColor = Color.rgb(29, 58, 95);
            borderColor = Color.rgb(90, 74, 44);
            textColor = Color.rgb(243, 231, 207);
            mutedColor = Color.rgb(184, 168, 136);
            noteColor = Color.rgb(216, 201, 168);
        } else {
            // East Blue siang: kertas perkamen
            bgColor = Color.rgb(247, 234, 208);
            panelColor = Color.rgb(255, 247, 227);
            cardColor = Color.rgb(255, 247, 227);
            cardActiveColor = Color.rgb(243, 227, 188);
            borderColor = Color.rgb(217, 201, 168);
            textColor = Color.rgb(43, 33, 24);
            mutedColor = Color.rgb(122, 106, 85);
            noteColor = Color.rgb(92, 77, 58);
        }
        getWindow().setStatusBarColor(bgColor);
        getWindow().setNavigationBarColor(bgColor);
        int flags = getWindow().getDecorView().getSystemUiVisibility();
        if (darkTheme) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    private void setThemeMode(String mode) {
        if (mode.equals(themeMode)) return;
        themeMode = mode;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("theme_mode", mode).apply();
        applyThemePalette();
        applyWebViewDarkening();
        rebuildUiKeepingWebViews();
        reopenCurrentSurface();
    }

    private void rebuildUiKeepingWebViews() {
        closePopup();
        for (WebView webView : webViews.values()) {
            if (webView.getParent() instanceof ViewGroup) {
                ((ViewGroup) webView.getParent()).removeView(webView);
            }
        }
        setContentView(buildMainView());
        switchAccount(activeId);
    }

    private void applyWebViewDarkening() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) return;
        for (WebView webView : webViews.values()) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.getSettings(), darkTheme);
        }
        if (popupWebView != null) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(popupWebView.getSettings(), darkTheme);
        }
    }

    private LinearLayout buildThemeSelector() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setPadding(dp(4), dp(4), dp(4), dp(4));
        container.setBackground(rounded(
                darkTheme ? Color.rgb(16, 35, 60) : Color.rgb(243, 227, 188),
                borderColor, 999));
        String[][] options = {
                {"light", "☀  Terang"},
                {"system", "◐  Sistem"},
                {"dark", "☾  Gelap"}
        };
        for (String[] option : options) {
            boolean selected = option[0].equals(themeMode);
            Button button = new Button(this);
            button.setText(option[1]);
            button.setTextSize(12);
            button.setTypeface(Typeface.DEFAULT_BOLD);
            button.setAllCaps(false);
            button.setTextColor(selected ? contrastOn(accentColor) : mutedColor);
            button.setBackground(selected
                    ? rounded(accentColor, accentColor, 999)
                    : rounded(Color.TRANSPARENT, Color.TRANSPARENT, 999));
            button.setPadding(0, 0, 0, 0);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setOnClickListener(v -> setThemeMode(option[0]));
            container.addView(button, new LinearLayout.LayoutParams(0, dp(36), 1f));
        }
        return container;
    }


    private int contrastOn(int color) {
        double luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color)
                + 0.114 * Color.blue(color)) / 255.0;
        return luminance > 0.62 ? Color.rgb(16, 14, 8) : Color.WHITE;
    }

    private void setAccentColor(int color) {
        accentColor = color;
        accentLightColor = lighten(color, 0.28f);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("accent_color", color).apply();
        rebuildUiKeepingWebViews();
        reopenCurrentSurface();
    }

    private LinearLayout buildAccentSelector() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);

        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(this);
        label.setText("Warna aksen");
        label.setTextColor(mutedColor);
        label.setTextSize(10);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        
        labelRow.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView hint = new TextView(this);
        hint.setText("Ketuk + untuk warna bebas");
        hint.setTextColor(mutedColor);
        hint.setTextSize(11);
        labelRow.addView(hint);
        container.addView(labelRow);

        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setGravity(Gravity.CENTER_VERTICAL);
        swatches.setPadding(0, dp(7), 0, 0);
        int[] presets = {
                Color.rgb(201, 162, 39),   // emas
                Color.rgb(139, 92, 246),   // ungu
                Color.rgb(20, 184, 166),   // teal
                Color.rgb(220, 38, 38),    // merah
                Color.rgb(59, 130, 246),   // biru
                Color.rgb(236, 72, 153),   // pink
                Color.rgb(34, 197, 94),    // hijau
                Color.rgb(192, 192, 200)   // perak
        };
        for (int preset : presets) {
            FrameLayout ring = new FrameLayout(this);
            boolean selected = preset == accentColor;
            ring.setBackground(rounded(Color.TRANSPARENT,
                    selected ? preset : Color.TRANSPARENT, 999));
            View dot = new View(this);
            dot.setBackground(rounded(preset, preset, 999));
            FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(dp(26), dp(26),
                    Gravity.CENTER);
            ring.addView(dot, dotParams);
            ring.setOnClickListener(v -> setAccentColor(preset));
            LinearLayout.LayoutParams ringParams = new LinearLayout.LayoutParams(dp(36), dp(36));
            ringParams.rightMargin = dp(5);
            swatches.addView(ring, ringParams);
        }
        Button custom = new Button(this);
        custom.setText("+");
        custom.setTextSize(17);
        custom.setTypeface(Typeface.DEFAULT_BOLD);
        custom.setTextColor(textColor);
        custom.setBackground(rounded(Color.TRANSPARENT, borderColor, 999));
        custom.setPadding(0, 0, 0, 0);
        custom.setMinWidth(0);
        custom.setMinimumWidth(0);
        custom.setContentDescription("Warna aksen bebas");
        custom.setOnClickListener(v -> showAccentColorPicker());
        swatches.addView(custom, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView customLabel = new TextView(this);
        customLabel.setText("Custom");
        customLabel.setTextColor(textColor);
        customLabel.setTextSize(12);
        customLabel.setTypeface(Typeface.DEFAULT_BOLD);
        customLabel.setPadding(dp(7), 0, 0, 0);
        swatches.addView(customLabel);
        container.addView(swatches);
        return container;
    }

    private void showAccentColorPicker() {
        final int[] rgb = {Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)};

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(22), dp(10), dp(22), 0);

        FrameLayout previewRing = new FrameLayout(this);
        previewRing.setBackground(rounded(Color.TRANSPARENT, borderColor, 999));
        final View preview = new View(this);
        preview.setBackground(rounded(accentColor, accentColor, 999));
        previewRing.addView(preview, new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER));
        LinearLayout.LayoutParams ringParams = new LinearLayout.LayoutParams(dp(68), dp(68));
        ringParams.gravity = Gravity.CENTER_HORIZONTAL;
        ringParams.bottomMargin = dp(12);
        form.addView(previewRing, ringParams);

        final EditText hexInput = dialogInput("Kode hex, mis. C9A227");
        hexInput.setText(String.format(Locale.US, "#%06X", accentColor & 0xFFFFFF));
        form.addView(label("Kode warna (hex)"));
        form.addView(hexInput);

        String[] names = {"Merah (R)", "Hijau (G)", "Biru (B)"};
        final SeekBar[] sliders = new SeekBar[3];
        for (int i = 0; i < 3; i++) {
            final int index = i;
            form.addView(label(names[i] + "  ·  " + rgb[i]));
            SeekBar slider = new SeekBar(this);
            slider.setMax(255);
            slider.setProgress(rgb[i]);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    rgb[index] = progress;
                    int color = Color.rgb(rgb[0], rgb[1], rgb[2]);
                    preview.setBackground(rounded(color, color, 999));
                    hexInput.setText(String.format(Locale.US, "#%06X", color & 0xFFFFFF));
                }

                @Override public void onStartTrackingTouch(SeekBar seekBar) { }
                @Override public void onStopTrackingTouch(SeekBar seekBar) { }
            });
            sliders[i] = slider;
            form.addView(slider);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Warna aksen bebas")
                .setView(form)
                .setPositiveButton("Pakai warna ini", null)
                .setNegativeButton("Batal", null)
                .create();
        dialog.setOnShowListener(d -> {
            styleDialog(dialog);
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                int color = Color.rgb(rgb[0], rgb[1], rgb[2]);
                String hex = hexInput.getText().toString().trim().replace("#", "");
                try {
                    if (hex.length() == 6) {
                        color = Color.parseColor("#" + hex);
                    }
                } catch (IllegalArgumentException ignored) {
                    // Keep the slider color when the hex text is not valid.
                }
                dialog.dismiss();
                setAccentColor(color);
            });
        });
        dialog.show();
    }

    private View buildMainView() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(bgColor);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setBackgroundColor(bgColor);
        root.addView(column, matchParent());

        column.addView(buildTopBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));

        loadProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        loadProgress.setMax(100);
        loadProgress.setProgress(0);
        loadProgress.setVisibility(View.INVISIBLE);
        loadProgress.getProgressDrawable().setTint(accentColor);
        column.addView(loadProgress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        webContainer = new FrameLayout(this);
        webContainer.setBackgroundColor(bgColor);
        webContainer.setPadding(0, 0, 0, dp(96));
        column.addView(webContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        homeOverlay = buildHomeOverlay();
        homeOverlay.setVisibility(View.GONE);
        root.addView(homeOverlay, matchParent());

        monitorOverlay = buildMonitorOverlay();
        monitorOverlay.setVisibility(View.GONE);
        root.addView(monitorOverlay, matchParent());

        themeOverlay = buildThemeOverlay();
        themeOverlay.setVisibility(View.GONE);
        root.addView(themeOverlay, matchParent());

        bottomNav = buildBottomNav();
        FrameLayout.LayoutParams navParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navParams.gravity = Gravity.BOTTOM;
        navParams.leftMargin = dp(14);
        navParams.rightMargin = dp(14);
        navParams.bottomMargin = dp(10);
        root.addView(bottomNav, navParams);

        pickerOverlay = buildPickerOverlay();
        pickerOverlay.setVisibility(View.GONE);
        root.addView(pickerOverlay, matchParent());

        popupOverlay = buildPopupOverlay();
        popupOverlay.setVisibility(View.GONE);
        root.addView(popupOverlay, matchParent());

        // Keep everything clear of the notch/status bar and gesture bar.
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            topInsetPx = insets.getSystemWindowInsetTop();
            bottomInsetPx = insets.getSystemWindowInsetBottom();
            column.setPadding(0, topInsetPx, 0, 0);
            if (bottomNav != null) {
                FrameLayout.LayoutParams p =
                        (FrameLayout.LayoutParams) bottomNav.getLayoutParams();
                p.bottomMargin = dp(10) + bottomInsetPx;
                bottomNav.setLayoutParams(p);
            }
            if (webContainer != null) {
                webContainer.setPadding(0, 0, 0, dp(96) + bottomInsetPx);
            }
            if (homeOverlay != null) homeOverlay.setPadding(0, topInsetPx, 0, 0);
            if (monitorOverlay != null) monitorOverlay.setPadding(0, topInsetPx, 0, 0);
            if (themeOverlay != null) themeOverlay.setPadding(0, topInsetPx, 0, 0);
            if (popupOverlay != null) popupOverlay.setPadding(0, topInsetPx, 0, bottomInsetPx);
            return insets;
        });
        root.requestApplyInsets();
        updateNavSelection();
        return root;
    }

    private void reopenCurrentSurface() {
        if ("home".equals(currentTab)) {
            showHome();
        } else if ("monitor".equals(currentTab)) {
            showMonitor();
        } else if ("agent".equals(currentTab)) {
            showPicker();
        } else if ("tema".equals(currentTab)) {
            showThemePage();
        }
        updateNavSelection();
    }

    private void hideOverlays() {
        if (homeOverlay != null) homeOverlay.setVisibility(View.GONE);
        if (monitorOverlay != null) monitorOverlay.setVisibility(View.GONE);
        if (themeOverlay != null) themeOverlay.setVisibility(View.GONE);
        if (pickerOverlay != null) pickerOverlay.setVisibility(View.GONE);
    }

    private LinearLayout buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        nav.setBackground(gradient(Color.rgb(124, 81, 40), Color.rgb(93, 58, 27), 30));
        nav.setElevation(dp(16));
        navIcons.clear();
        navLabels.clear();
        navItems.clear();

        nav.addView(navItem("home", "⚓", "Kapal"), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nav.addView(navItem("agent", "☠", "Kru"), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button add = new Button(this);
        add.setText("+");
        add.setTextSize(28);
        add.setTypeface(Typeface.DEFAULT_BOLD);
        add.setTextColor(Color.WHITE);
        add.setAllCaps(false);
        add.setPadding(0, 0, 0, dp(4));
        add.setMinWidth(0);
        add.setMinimumWidth(0);
        add.setBackground(roundedStroke(PIRATE_RED, PIRATE_GOLD, 999, 3));
        add.setElevation(dp(8));
        add.setContentDescription("Rekrut kru baru");
        add.setOnClickListener(v -> showAccountDialog(null));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(dp(52), dp(52));
        addParams.leftMargin = dp(6);
        addParams.rightMargin = dp(6);
        nav.addView(add, addParams);

        nav.addView(navItem("monitor", "◎", "Monitor"), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nav.addView(navItem("tema", "✦", "Peta"), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return nav;
    }

    private LinearLayout navItem(String tab, String icon, String label) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(4), dp(5), dp(4), dp(5));
        TextView iconView = new TextView(this);
        iconView.setText(icon);
        iconView.setTextSize(19);
        iconView.setTypeface(Typeface.DEFAULT_BOLD);
        iconView.setGravity(Gravity.CENTER);
        item.addView(iconView);
        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(11);
        labelView.setTypeface(Typeface.DEFAULT_BOLD);
        labelView.setGravity(Gravity.CENTER);
        labelView.setPadding(dp(6), dp(2), dp(6), 0);
        item.addView(labelView);
        navIcons.put(tab, iconView);
        navLabels.put(tab, labelView);
        navItems.put(tab, item);
        item.setContentDescription(label);
        item.setOnClickListener(v -> {
            if ("home".equals(tab)) showHome();
            else if ("agent".equals(tab)) showPicker();
            else if ("monitor".equals(tab)) showMonitor();
            else if ("tema".equals(tab)) showThemePage();
        });
        return item;
    }

    private void updateNavSelection() {
        for (Map.Entry<String, TextView> entry : navIcons.entrySet()) {
            boolean selected = entry.getKey().equals(currentTab);
            int color = selected ? Color.WHITE : Color.rgb(233, 217, 189);
            entry.getValue().setTextColor(color);
            TextView label = navLabels.get(entry.getKey());
            if (label != null) label.setTextColor(color);
            LinearLayout item = navItems.get(entry.getKey());
            if (item != null) {
                item.setBackground(selected
                        ? rounded(Color.argb(46, 255, 247, 227), Color.TRANSPARENT, 16)
                        : rounded(Color.TRANSPARENT, Color.TRANSPARENT, 16));
            }
        }
    }

    private FrameLayout buildThemeOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(bgColor);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        themeContent = new LinearLayout(this);
        themeContent.setOrientation(LinearLayout.VERTICAL);
        themeContent.setPadding(dp(18), dp(10), dp(18), dp(112));
        scroll.addView(themeContent);
        overlay.addView(scroll, matchParent());
        return overlay;
    }

    private void showThemePage() {
        currentTab = "tema";
        hideOverlays();
        renderThemePage();
        if (themeOverlay != null) {
            themeOverlay.setVisibility(View.VISIBLE);
            if (bottomNav != null) bottomNav.bringToFront();
        }
        updateNavSelection();
    }

    private void renderThemePage() {
        if (themeContent == null) return;
        themeContent.removeAllViews();
        themeContent.addView(homeText("Peta", 22, textColor, true));
        TextView sub = homeText("Atur arah pelayaran Muse Deck: mode tampilan, "
                + "warna aksen, dan update aplikasi.", 13, mutedColor, false);
        sub.setPadding(0, dp(6), dp(12), dp(16));
        themeContent.addView(sub);

        LinearLayout modeCard = new LinearLayout(this);
        modeCard.setOrientation(LinearLayout.VERTICAL);
        modeCard.setPadding(dp(16), dp(14), dp(16), dp(16));
        modeCard.setBackground(rounded(cardColor, borderColor, 18));
        modeCard.setElevation(dp(3));
        TextView modeTitle = homeText("Mode tampilan", 15, textColor, true);
        modeTitle.setPadding(dp(2), 0, dp(2), dp(4));
        modeCard.addView(modeTitle);
        TextView modeSub = homeText("East Blue terang, Grand Line gelap", 12, mutedColor, false);
        modeSub.setPadding(dp(2), 0, dp(2), dp(10));
        modeCard.addView(modeSub);
        modeCard.addView(buildThemeSelector());
        themeContent.addView(modeCard);

        LinearLayout accentCard = new LinearLayout(this);
        accentCard.setOrientation(LinearLayout.VERTICAL);
        accentCard.setPadding(dp(16), dp(14), dp(16), dp(16));
        accentCard.setBackground(rounded(cardColor, borderColor, 18));
        accentCard.setElevation(dp(3));
        LinearLayout.LayoutParams accentCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        accentCardParams.topMargin = dp(14);
        accentCard.addView(buildAccentSelector());
        themeContent.addView(accentCard, accentCardParams);

        LinearLayout updateCard = new LinearLayout(this);
        updateCard.setOrientation(LinearLayout.VERTICAL);
        updateCard.setPadding(dp(16), dp(14), dp(16), dp(16));
        updateCard.setBackground(rounded(cardColor, borderColor, 18));
        updateCard.setElevation(dp(3));
        LinearLayout.LayoutParams updateCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        updateCardParams.topMargin = dp(14);
        TextView updateTitle = homeText("Update aplikasi", 15, textColor, true);
        updateTitle.setPadding(dp(2), 0, dp(2), dp(4));
        updateCard.addView(updateTitle);
        TextView versionText = homeText(updateVersionCode > APP_VERSION_CODE
                ? "Versi " + APP_VERSION_NAME + " · Update " + updateVersionName + " tersedia"
                : "Versi " + APP_VERSION_NAME + " · Update otomatis via GitHub",
                13, mutedColor, false);
        versionText.setPadding(dp(2), 0, dp(2), dp(12));
        updateCard.addView(versionText);
        Button updateButton = new Button(this);
        updateButton.setText(updateVersionCode > APP_VERSION_CODE
                ? "Download & install update " + updateVersionName
                : "Cek update sekarang");
        updateButton.setAllCaps(false);
        updateButton.setTextColor(Color.WHITE);
        updateButton.setTypeface(Typeface.DEFAULT_BOLD);
        updateButton.setTextSize(14);
        updateButton.setPadding(dp(22), dp(11), dp(22), dp(11));
        updateButton.setBackground(gradient(PIRATE_RED, lighten(PIRATE_RED, 0.18f), 999));
        updateButton.setOnClickListener(v -> {
            if (updateVersionCode > APP_VERSION_CODE) downloadAndInstallUpdate();
            else checkForUpdate(true);
        });
        updateCard.addView(updateButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        themeContent.addView(updateCard, updateCardParams);
    }


    
private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(5), dp(10), dp(5));
        bar.setBackgroundColor(bgColor);
        bar.setElevation(dp(6));

        // Tapping the active agent identity opens the character-select sheet.
        LinearLayout identity = new LinearLayout(this);
        identity.setOrientation(LinearLayout.HORIZONTAL);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        identity.setPadding(dp(4), dp(4), dp(10), dp(4));
        identity.setOnClickListener(v -> showHome());
        identity.setContentDescription("Ke Kapal");

        activeAvatarBox = new FrameLayout(this);
        identity.addView(activeAvatarBox, new LinearLayout.LayoutParams(dp(38), dp(38)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(9), 0, dp(2), 0);

        activeTitle = new TextView(this);
        activeTitle.setTextColor(textColor);
        activeTitle.setTextSize(16);
        activeTitle.setTypeface(Typeface.DEFAULT_BOLD);
        activeTitle.setSingleLine(true);
        titles.addView(activeTitle);

        activeSubtitle = new TextView(this);
        activeSubtitle.setTextColor(noteColor);
        activeSubtitle.setTextSize(12);
        activeSubtitle.setSingleLine(true);
        titles.addView(activeSubtitle);
        identity.addView(titles, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView chevron = new TextView(this);
        chevron.setText("⌄");
        chevron.setTextColor(textColor);
        chevron.setTextSize(17);
        chevron.setGravity(Gravity.CENTER);
        identity.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(34)));

        bar.addView(identity, new LinearLayout.LayoutParams(0, dp(47), 1f));

        Button reload = iconButton("↻", "Muat ulang");
        reload.setOnClickListener(v -> {
            WebView webView = webViews.get(activeId);
            if (webView != null) webView.reload();
        });
        LinearLayout.LayoutParams reloadParams = new LinearLayout.LayoutParams(dp(42), dp(42));
        reloadParams.leftMargin = dp(8);
        bar.addView(reload, reloadParams);

        return bar;
    }

    
private FrameLayout buildPickerOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(160, 8, 24, 44));
        overlay.setOnClickListener(v -> showHome());

        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int panelHeight = (int) (screenHeight * 0.88f);

        pickerPanel = new LinearLayout(this);
        pickerPanel.setOrientation(LinearLayout.VERTICAL);
        pickerPanel.setBackground(roundedTop(gradient(panelColor, bgColor, 28), 28));
        pickerPanel.setPadding(dp(18), dp(10), dp(18), dp(16) + bottomInsetPx);
        pickerPanel.setElevation(dp(18));
        pickerPanel.setOnClickListener(v -> { /* consume taps */ });

        View handle = new View(this);
        handle.setBackground(rounded(Color.rgb(92, 100, 130), Color.rgb(92, 100, 130), 999));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(46), dp(5));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.bottomMargin = dp(12);
        pickerPanel.addView(handle, handleParams);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = iconButton("←", "Kembali");
        back.setTextSize(20);
        back.setOnClickListener(v -> showHome());
        header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout.LayoutParams emblemParams = new LinearLayout.LayoutParams(dp(38), dp(38));
        emblemParams.leftMargin = dp(10);
        header.addView(emblemView(), emblemParams);

        LinearLayout headerTexts = new LinearLayout(this);
        headerTexts.setOrientation(LinearLayout.VERTICAL);
        headerTexts.setPadding(dp(10), 0, dp(6), 0);
        TextView title = new TextView(this);
        title.setText("Pilih Kru");
        title.setTextColor(textColor);
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        headerTexts.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("Ketuk poster buat ganti agent aktif");
        subtitle.setTextColor(mutedColor);
        subtitle.setTextSize(13);
        subtitle.setPadding(0, dp(3), 0, 0);
        headerTexts.addView(subtitle);
        header.addView(headerTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        agentCountChip = chip("0 kru", PIRATE_GOLD);
        header.addView(agentCountChip);
        pickerPanel.addView(header);

        LinearLayout.LayoutParams themeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        themeParams.topMargin = dp(14);
        pickerPanel.addView(buildThemeSelector(), themeParams);

        LinearLayout.LayoutParams accentParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        accentParams.topMargin = dp(14);
        pickerPanel.addView(buildAccentSelector(), accentParams);

        searchInput = new EditText(this);
        searchInput.setHint("Cari nama, peran, atau Jolly Roger…");
        searchInput.setHintTextColor(mutedColor);
        searchInput.setTextColor(textColor);
        searchInput.setTextSize(14);
        searchInput.setSingleLine(true);
        searchInput.setBackground(rounded(cardColor, borderColor, 999));
        searchInput.setPadding(dp(20), dp(12), dp(20), dp(12));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderAccountList(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.topMargin = dp(11);
        pickerPanel.addView(searchInput, searchParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        accountList = new LinearLayout(this);
        accountList.setOrientation(LinearLayout.VERTICAL);
        accountList.setPadding(0, dp(12), 0, dp(10));
        scroll.addView(accountList);
        pickerPanel.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button add = new Button(this);
        add.setText("+   Rekrut Kru Baru");
        add.setTextColor(Color.WHITE);
        add.setTextSize(15);
        add.setTypeface(Typeface.DEFAULT_BOLD);
        add.setAllCaps(false);
        add.setPadding(dp(24), dp(12), dp(24), dp(12));
        add.setBackground(gradient(PIRATE_RED, lighten(PIRATE_RED, 0.18f), 999));
        add.setElevation(dp(6));
        add.setOnClickListener(v -> showAccountDialog(null));
        pickerPanel.addView(add, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        TextView hint = new TextView(this);
        hint.setText("Sesi tiap kru tersimpan terpisah di HP ini. Password tidak disimpan Muse Deck.");
        hint.setTextColor(mutedColor);
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), dp(9), dp(8), 0);
        pickerPanel.addView(hint);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, panelHeight, Gravity.BOTTOM);
        overlay.addView(pickerPanel, params);
        return overlay;
    }


    private FrameLayout buildHomeOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(bgColor);
        homeContent = new LinearLayout(this);
        homeContent.setOrientation(LinearLayout.VERTICAL);
        homeContent.setPadding(dp(18), dp(10), dp(18), 0);
        overlay.addView(homeContent, matchParent());
        return overlay;
    }

    private void showHome() {
        currentTab = "home";
        hideOverlays();
        renderHome();
        if (homeOverlay != null) homeOverlay.setVisibility(View.VISIBLE);
        if (bottomNav != null) bottomNav.bringToFront();
        updateNavSelection();
        refreshVpnStatus();
    }

    private TextView homeText(String text, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    private void renderHome() {
        if (homeContent == null) return;
        homeContent.removeAllViews();
        Account active = activeAccount();

        // Header band follows the chosen theme and accent color.
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(16), dp(12), dp(14), dp(12));
        header.setBackground(roundedStroke(cardActiveColor, accentColor, 24, 1));
        header.setElevation(dp(6));
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = homeText("MUSE DECK", 16, accentColor, true);
        brand.setLetterSpacing(0.14f);
        brandRow.addView(brand, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView edition = chip("GRAND LINE EDITION", accentColor);
        edition.setTextSize(9);
        brandRow.addView(edition);
        header.addView(brandRow);
        TextView hello = homeText("Selamat berlayar,", 13, mutedColor, false);
        hello.setPadding(0, dp(8), 0, 0);
        header.addView(hello);
        header.addView(homeText("Kapten Nixia", 20, textColor, true));
        TextView sailing = homeText(active == null ? ""
                : "Lagi berlayar bareng " + active.name + " · Jolly Roger " + active.jollyRoger,
                13, mutedColor, false);
        sailing.setPadding(0, dp(4), dp(8), 0);
        header.addView(sailing);
        homeContent.addView(header);

        if (active != null) {
            LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            heroParams.topMargin = dp(10);
            homeContent.addView(buildHomeHero(active), heroParams);
        }

        if (updateVersionCode > APP_VERSION_CODE) {
            LinearLayout.LayoutParams updateParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            updateParams.topMargin = dp(10);
            homeContent.addView(buildUpdateCard(), updateParams);
        }

        // VPN (left) and Bounty Board (right) side by side.
        LinearLayout duoRow = new LinearLayout(this);
        duoRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams duoParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        duoParams.topMargin = dp(10);
        LinearLayout.LayoutParams leftParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        leftParams.rightMargin = dp(6);
        duoRow.addView(buildVpnCard(), leftParams);
        LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        rightParams.leftMargin = dp(6);
        if (active != null) duoRow.addView(buildActiveBountyCard(active), rightParams);
        homeContent.addView(duoRow, duoParams);

        LinearLayout agentHeader = sectionHeader("Kru Kamu", accounts.size() + " kru");
        LinearLayout.LayoutParams ahParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ahParams.topMargin = dp(14);
        ahParams.bottomMargin = dp(8);
        homeContent.addView(agentHeader, ahParams);

        // Only the crew list scrolls; everything above stays put.
        ScrollView crewScroll = new ScrollView(this);
        crewScroll.setVerticalScrollBarEnabled(false);
        LinearLayout crewList = new LinearLayout(this);
        crewList.setOrientation(LinearLayout.VERTICAL);
        crewList.setPadding(0, 0, 0, dp(112));
        // Crew as square cards, three per row: Jolly Roger, name, status.
        int screenDp = (int) (getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density);
        int cellDp = Math.max(84, (screenDp - 36 - 20) / 3);
        for (int i = 0; i < accounts.size(); i += 3) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = 0; j < 3; j++) {
                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                        0, dp(cellDp), 1f);
                if (j > 0) cellParams.leftMargin = dp(10);
                if (i + j < accounts.size()) {
                    gridRow.addView(buildCrewGridCard(accounts.get(i + j)), cellParams);
                } else {
                    gridRow.addView(new View(this), cellParams);
                }
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = dp(10);
            crewList.addView(gridRow, rowParams);
        }
        TextView note = homeText("Bounty adalah estimasi token dari aktivitas yang terlihat di Muse Deck, "
                + "bukan sisa kuota resmi Muse.", 11, mutedColor, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(10), dp(8), dp(10), 0);
        crewList.addView(note);
        crewScroll.addView(crewList);
        homeContent.addView(crewScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private View buildCrewGridCard(Account account) {
        boolean active = account.id.equals(activeId);
        boolean working = account.working || account.loading;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(10), dp(8), dp(10));
        card.setBackground(roundedStroke(cardColor,
                active ? PIRATE_GOLD : borderColor, 18, active ? 2 : 1));
        card.setElevation(active ? dp(6) : dp(2));
        card.setOnClickListener(v -> switchAccount(account.id));
        card.setOnLongClickListener(v -> {
            showAccountDialog(account);
            return true;
        });

        card.addView(avatarView(account, 52, active),
                new LinearLayout.LayoutParams(dp(52), dp(52)));

        TextView name = homeText(account.name, 14, textColor, true);
        name.setGravity(Gravity.CENTER);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(dp(2), dp(8), dp(2), 0);
        card.addView(name, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView status = homeText((working ? "● " : "○ ") + statusLabel(account), 11,
                working ? Color.rgb(22, 163, 74) : mutedColor, true);
        status.setGravity(Gravity.CENTER);
        status.setSingleLine(true);
        status.setPadding(dp(2), dp(3), dp(2), 0);
        card.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private LinearLayout sectionHeader(String title, String right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(homeText(title, 17, textColor, true), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(homeText(right, 13, PIRATE_GOLD, true));
        return row;
    }

    private View buildHomeHero(Account account) {
        LinearLayout poster = new LinearLayout(this);
        poster.setOrientation(LinearLayout.HORIZONTAL);
        poster.setGravity(Gravity.CENTER_VERTICAL);
        poster.setPadding(dp(14), dp(12), dp(14), dp(12));
        poster.setBackground(roundedStroke(cardColor, PIRATE_WOOD, 18, 2));
        poster.setElevation(dp(6));

        poster.addView(avatarView(account, 64, true),
                new LinearLayout.LayoutParams(dp(64), dp(64)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(14), 0, 0, 0);

        LinearLayout wantedRow = new LinearLayout(this);
        wantedRow.setOrientation(LinearLayout.HORIZONTAL);
        wantedRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView wanted = homeText("WANTED", 13, textColor, true);
        wanted.setTypeface(Typeface.SERIF, Typeface.BOLD);
        wanted.setLetterSpacing(0.18f);
        wantedRow.addView(wanted, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        boolean working = account.working || account.loading;
        TextView status = chip((working ? "●  " : "○  ") + statusLabel(account)
                + (working ? "" : " · di dek"),
                working ? Color.rgb(30, 122, 67) : mutedColor);
        status.setTextSize(10);
        wantedRow.addView(status);
        texts.addView(wantedRow);

        TextView name = homeText(account.name, 21, textColor, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, dp(3), dp(6), 0);
        texts.addView(name);

        TextView role = homeText("Jolly Roger " + account.jollyRoger + " · "
                + (account.note == null || account.note.isEmpty()
                        ? jrRole(account.jollyRoger) : account.note), 12, mutedColor, false);
        role.setSingleLine(true);
        role.setEllipsize(android.text.TextUtils.TruncateAt.END);
        role.setPadding(0, dp(2), dp(6), 0);
        texts.addView(role);

        LinearLayout bountyRow = new LinearLayout(this);
        bountyRow.setOrientation(LinearLayout.HORIZONTAL);
        bountyRow.setGravity(Gravity.CENTER_VERTICAL);
        bountyRow.setPadding(0, dp(8), 0, 0);
        TextView bounty = homeText("Bounty " + bountyLabel(account.estimatedTokens),
                14, PIRATE_GOLD, true);
        bountyRow.addView(bounty, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button chat = new Button(this);
        chat.setText("Buka Agent");
        chat.setTextSize(13);
        chat.setTypeface(Typeface.DEFAULT_BOLD);
        chat.setAllCaps(false);
        chat.setTextColor(Color.WHITE);
        chat.setBackground(rounded(PIRATE_RED, PIRATE_RED, 10));
        chat.setPadding(dp(16), dp(7), dp(16), dp(7));
        chat.setMinWidth(0);
        chat.setMinimumWidth(0);
        chat.setMinHeight(0);
        chat.setMinimumHeight(0);
        chat.setOnClickListener(v -> {
            currentTab = "chat";
            hideOverlays();
            updateNavSelection();
        });
        bountyRow.addView(chat);
        texts.addView(bountyRow);

        poster.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return poster;
    }

    private View buildVpnCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(rounded(cardColor, borderColor, 18));
        card.setElevation(dp(3));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView icon = homeText("◎", 15, PIRATE_GOLD, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(rounded(Color.TRANSPARENT, PIRATE_GOLD, 999));
        titleRow.addView(icon, new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView title = homeText("Log Pose", 14, textColor, true);
        title.setPadding(dp(9), 0, 0, 0);
        titleRow.addView(title);
        card.addView(titleRow);

        vpnTitleText = homeText(vpnActive ? "VPN Aktif" : "VPN Tidak Aktif",
                15, textColor, true);
        vpnTitleText.setPadding(0, dp(10), 0, 0);
        vpnTitleText.setSingleLine(true);
        card.addView(vpnTitleText);

        vpnLocationText = homeText(vpnLocation.isEmpty() ? "Mengecek lokasi IP…" : vpnLocation,
                12, mutedColor, false);
        vpnLocationText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        vpnLocationText.setPadding(0, dp(3), 0, 0);
        vpnLocationText.setSingleLine(true);
        card.addView(vpnLocationText);

        // Status and IP stacked so neither gets clipped in the half-width card.
        vpnStateText = homeText(vpnActive ? "● Terhubung" : "○ Tidak terhubung", 12,
                vpnActive ? Color.rgb(22, 163, 74) : mutedColor, true);
        vpnStateText.setSingleLine(true);
        vpnStateText.setPadding(0, dp(8), 0, 0);
        card.addView(vpnStateText);
        vpnIpText = homeText(vpnIp.isEmpty() ? "" : "IP " + maskIp(vpnIp), 11, mutedColor, false);
        vpnIpText.setSingleLine(true);
        vpnIpText.setPadding(0, dp(2), 0, 0);
        card.addView(vpnIpText);
        return card;
    }

    private String maskIp(String ip) {
        String[] parts = ip.split("\\.");
        if (parts.length == 4) return parts[0] + "." + parts[1] + ".••.••";
        return ip;
    }


    // ------------------------------------------------------------ updater

    private View buildUpdateCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(18), dp(16), dp(14), dp(16));
        card.setBackground(rounded(cardActiveColor, PIRATE_GOLD, 18));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(homeText("News Coo · Update tersedia", 16, textColor, true));
        TextView sub = homeText("Versi " + updateVersionName
                + (updateNotes.isEmpty() ? "" : " · " + updateNotes), 13, mutedColor, false);
        sub.setPadding(0, dp(3), dp(8), 0);
        texts.addView(sub);
        card.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button button = new Button(this);
        button.setText(updateDownloading ? "Mengunduh…" : "Update");
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextSize(14);
        button.setPadding(dp(20), dp(10), dp(20), dp(10));
        button.setBackground(gradient(PIRATE_RED, lighten(PIRATE_RED, 0.18f), 999));
        button.setOnClickListener(v -> downloadAndInstallUpdate());
        card.addView(button, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private void checkForUpdate(boolean announce) {
        if (updateChecking) return;
        updateChecking = true;
        lastUpdateCheckAt = System.currentTimeMillis();
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        UPDATE_JSON_URL + "?t=" + System.currentTimeMillis()).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("User-Agent", "MuseDeck/" + APP_VERSION_NAME);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                int code = json.optInt("versionCode", 0);
                runOnUiThread(() -> {
                    updateChecking = false;
                    updateVersionCode = code;
                    updateVersionName = json.optString("versionName", "");
                    updateNotes = json.optString("notes", "");
                    updateApkUrl = json.optString("apkUrl", "");
                    updateSha256 = json.optString("sha256", "");
                    if (code > APP_VERSION_CODE) {
                        if (homeOverlay != null
                                && homeOverlay.getVisibility() == View.VISIBLE) renderHome();
                        if (announce) Toast.makeText(this,
                                "Update " + updateVersionName + " tersedia di Kapal.",
                                Toast.LENGTH_LONG).show();
                    } else if (announce) {
                        Toast.makeText(this, "Sudah versi terbaru (" + APP_VERSION_NAME + ").",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    updateChecking = false;
                    if (announce) Toast.makeText(this,
                            "Gagal mengecek update. Periksa koneksi internet.",
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void downloadAndInstallUpdate() {
        if (updateDownloading || updateApkUrl.isEmpty()) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this, "Izinkan Muse Deck menginstall update, lalu ketuk Update lagi.",
                    Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName())));
            } catch (ActivityNotFoundException e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES));
            }
            return;
        }
        updateDownloading = true;
        if (homeOverlay != null && homeOverlay.getVisibility() == View.VISIBLE) renderHome();
        Toast.makeText(this, "Mengunduh update " + updateVersionName + "…",
                Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                File dir = new File(getCacheDir(), "updates");
                if (!dir.exists()) dir.mkdirs();
                File apk = new File(dir, "muse-deck-update.apk");
                HttpURLConnection conn = (HttpURLConnection) new URL(updateApkUrl)
                        .openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setInstanceFollowRedirects(true);
                conn.setRequestProperty("User-Agent", "MuseDeck/" + APP_VERSION_NAME);
                boolean base64 = updateApkUrl.contains(".b64");
                try (InputStream in = conn.getInputStream();
                     FileOutputStream out = new FileOutputStream(apk)) {
                    if (base64) {
                        StringBuilder sb = new StringBuilder();
                        byte[] buffer = new byte[16384];
                        int read;
                        while ((read = in.read(buffer)) > 0) {
                            sb.append(new String(buffer, 0, read, "UTF-8"));
                        }
                        out.write(Base64.decode(sb.toString(), Base64.DEFAULT));
                    } else {
                        byte[] buffer = new byte[16384];
                        int read;
                        while ((read = in.read(buffer)) > 0) out.write(buffer, 0, read);
                    }
                }
                if (!updateSha256.isEmpty()
                        && !updateSha256.equalsIgnoreCase(sha256Hex(apk))) {
                    apk.delete();
                    throw new IllegalStateException("checksum");
                }
                runOnUiThread(() -> {
                    updateDownloading = false;
                    installApk(apk);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    updateDownloading = false;
                    if (homeOverlay != null
                            && homeOverlay.getVisibility() == View.VISIBLE) renderHome();
                    Toast.makeText(this, "Gagal mengunduh update. Coba lagi nanti.",
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private String sha256Hex(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[16384];
            int read;
            while ((read = in.read(buffer)) > 0) digest.update(buffer, 0, read);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : digest.digest()) sb.append(String.format(Locale.ROOT, "%02x", b));
        return sb.toString();
    }

    private void installApk(File apk) {
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", apk);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Tidak bisa membuka installer update.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void refreshVpnStatus() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            boolean active = false;
            if (cm != null) {
                Network network = cm.getActiveNetwork();
                NetworkCapabilities caps = network == null ? null : cm.getNetworkCapabilities(network);
                active = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
            }
            vpnActive = active;
        } catch (RuntimeException ignored) {
            // Status stays as last known.
        }
        updateVpnTexts();
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL("https://ipapi.co/json/")
                        .openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("User-Agent", "MuseDeck/0.2");
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                JSONObject json = new JSONObject(body.toString());
                String city = json.optString("city", "");
                String country = json.optString("country_name", "");
                String ip = json.optString("ip", "");
                runOnUiThread(() -> {
                    vpnIp = ip;
                    vpnLocation = country.isEmpty() ? city
                            : (city.isEmpty() ? country : country + " · " + city);
                    updateVpnTexts();
                });
            } catch (Exception ignored) {
                runOnUiThread(() -> {
                    if (vpnLocation.isEmpty()) vpnLocation = "Lokasi IP belum terdeteksi";
                    updateVpnTexts();
                });
            }
        }).start();
    }

    private void updateVpnTexts() {
        if (vpnTitleText != null) vpnTitleText.setText(vpnActive ? "VPN Aktif" : "VPN Tidak Aktif");
        if (vpnStateText != null) {
            vpnStateText.setText(vpnActive ? "● Terhubung" : "○ Tidak terhubung");
            vpnStateText.setTextColor(vpnActive ? Color.rgb(22, 163, 74) : mutedColor);
        }
        if (vpnLocationText != null && !vpnLocation.isEmpty()) vpnLocationText.setText(vpnLocation);
        if (vpnIpText != null) vpnIpText.setText(vpnIp.isEmpty() ? "" : "IP " + maskIp(vpnIp));
    }

    private String statusLabel(Account account) {
        if (account.working || account.loading) return "Bekerja";
        if (!account.seenLoggedIn && account.lastOpenedAt == 0) return "Belum login";
        return "Idle";
    }

    private String tokenLabel(long tokens) {
        if (tokens <= 0) return "0 token";
        if (tokens < 1000) return "~" + tokens + " token";
        return String.format(Locale.US, "~%.1f rb token", tokens / 1000.0).replace('.', ',');
    }


    private View buildActiveBountyCard(Account account) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        boolean working = account.working || account.loading;
        card.setBackground(rounded(cardColor, working ? PIRATE_GOLD : borderColor, 18));
        card.setElevation(dp(3));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(homeText("Bounty Board", 14, textColor, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleRow.addView(homeText("Live", 12, PIRATE_GOLD, true));
        card.addView(titleRow);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, 0);
        row.addView(avatarView(account, 34, true),
                new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(10), 0, 0, 0);
        TextView name = homeText(account.name, 14, textColor, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(name);
        TextView status = homeText((working ? "● " : "○ ") + statusLabel(account), 12,
                working ? Color.rgb(22, 163, 74) : mutedColor, true);
        status.setPadding(0, dp(2), 0, 0);
        texts.addView(status);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);

        TextView bounty = homeText(bountyLabel(account.estimatedTokens), 16, PIRATE_GOLD, true);
        bounty.setPadding(0, dp(8), 0, 0);
        card.addView(bounty);

        long maxTokens = 1;
        for (Account other : accounts) maxTokens = Math.max(maxTokens, other.estimatedTokens);
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress((int) Math.min(100, account.estimatedTokens * 100 / maxTokens));
        bar.getProgressDrawable().setTint(PIRATE_GOLD);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        barParams.topMargin = dp(8);
        card.addView(bar, barParams);
        card.setOnClickListener(v -> showMonitor());
        return card;
    }

    private View buildMonitoringStrip() {
        android.widget.HorizontalScrollView hscroll = new android.widget.HorizontalScrollView(this);
        hscroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        long maxTokens = 1;
        for (Account account : accounts) maxTokens = Math.max(maxTokens, account.estimatedTokens);
        for (Account account : accounts) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            boolean working = account.working || account.loading;
            card.setBackground(rounded(cardColor, working ? PIRATE_GOLD : borderColor, 18));
            card.setElevation(dp(3));
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);
            topRow.addView(avatarView(account, 36, account.id.equals(activeId)),
                    new LinearLayout.LayoutParams(dp(36), dp(36)));
            TextView name = homeText(account.name, 14, textColor, true);
            name.setSingleLine(true);
            name.setPadding(dp(10), 0, 0, 0);
            topRow.addView(name);
            card.addView(topRow);
            TextView status = homeText((working ? "● " : "○ ") + statusLabel(account), 13,
                    working ? Color.rgb(22, 163, 74) : mutedColor, true);
            status.setPadding(0, dp(9), 0, 0);
            card.addView(status);
            TextView tokens = homeText(bountyLabel(account.estimatedTokens), 12, noteColor, false);
            tokens.setPadding(0, dp(4), 0, 0);
            card.addView(tokens);
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress((int) Math.min(100, account.estimatedTokens * 100 / maxTokens));
            bar.getProgressDrawable().setTint(PIRATE_GOLD);
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
            barParams.topMargin = dp(10);
            card.addView(bar, barParams);
            card.setOnClickListener(v -> switchAccount(account.id));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(dp(164),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.rightMargin = dp(10);
            row.addView(card, cardParams);
        }
        hscroll.addView(row);
        return hscroll;
    }

    private FrameLayout buildMonitorOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(bgColor);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        monitorContent = new LinearLayout(this);
        monitorContent.setOrientation(LinearLayout.VERTICAL);
        monitorContent.setPadding(dp(18), dp(10), dp(18), dp(112));
        scroll.addView(monitorContent);
        overlay.addView(scroll, matchParent());
        return overlay;
    }

    private void showMonitor() {
        currentTab = "monitor";
        hideOverlays();
        renderMonitor();
        if (monitorOverlay != null) {
            monitorOverlay.setVisibility(View.VISIBLE);
            if (bottomNav != null) bottomNav.bringToFront();
        }
        updateNavSelection();
        pollWebViews();
    }

    private void renderMonitor() {
        if (monitorContent == null) return;
        monitorContent.removeAllViews();
        monitorContent.addView(homeText("Bounty Board", 22, textColor, true));
        TextView sub = homeText("Peringkat bounty kru dari estimasi token. "
                + "Bounty adalah estimasi, bukan sisa kuota resmi Muse.", 13, mutedColor, false);
        sub.setPadding(0, dp(6), dp(12), dp(16));
        monitorContent.addView(sub);

        long total = 0;
        int workingCount = 0;
        int idleCount = 0;
        int notLoggedIn = 0;
        long maxTokens = 1;
        for (Account account : accounts) {
            total += Math.max(0, account.estimatedTokens);
            maxTokens = Math.max(maxTokens, account.estimatedTokens);
            if (account.working || account.loading) workingCount++;
            else if (!account.seenLoggedIn && account.lastOpenedAt == 0) notLoggedIn++;
            else idleCount++;
        }
        LinearLayout totalCard = new LinearLayout(this);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER_HORIZONTAL);
        totalCard.setPadding(dp(18), dp(16), dp(18), dp(16));
        totalCard.setBackground(roundedStroke(cardColor, PIRATE_GOLD, 18, 2));
        totalCard.setElevation(dp(4));
        TextView totalLabel = homeText("TOTAL BOUNTY SELURUH KRU", 10, mutedColor, true);
        totalLabel.setLetterSpacing(0.18f);
        totalLabel.setGravity(Gravity.CENTER);
        totalCard.addView(totalLabel);
        TextView totalValue = homeText(bountyLabel(total), 29, textColor, true);
        totalValue.setGravity(Gravity.CENTER);
        totalValue.setPadding(0, dp(5), 0, 0);
        totalCard.addView(totalValue);
        TextView totalSub = homeText(workingCount + " kru sedang bekerja · " + idleCount
                + " idle · " + notLoggedIn + " belum login", 12, mutedColor, false);
        totalSub.setGravity(Gravity.CENTER);
        totalSub.setPadding(0, dp(5), 0, 0);
        totalCard.addView(totalSub);
        LinearLayout.LayoutParams totalParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        totalParams.bottomMargin = dp(14);
        monitorContent.addView(totalCard, totalParams);

        List<Account> ranked = new ArrayList<>(accounts);
        Collections.sort(ranked, new Comparator<Account>() {
            @Override public int compare(Account a, Account b) {
                return Long.compare(b.estimatedTokens, a.estimatedTokens);
            }
        });
        int rank = 1;
        for (Account account : ranked) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            boolean working = account.working || account.loading;
            card.setBackground(rounded(cardColor, working ? PIRATE_GOLD : borderColor, 18));
            card.setElevation(dp(3));
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView rankText = homeText("#" + rank, 18, PIRATE_GOLD, true);
            rankText.setTypeface(Typeface.SERIF, Typeface.BOLD);
            rankText.setGravity(Gravity.CENTER);
            top.addView(rankText, new LinearLayout.LayoutParams(dp(34), dp(48)));
            top.addView(avatarView(account, 46, account.id.equals(activeId)),
                    new LinearLayout.LayoutParams(dp(46), dp(46)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(12), 0, dp(10), 0);
            texts.addView(homeText(account.name + " · " + account.jollyRoger, 15, textColor, true));
            TextView roleText = homeText(account.note == null || account.note.isEmpty()
                    ? jrRole(account.jollyRoger) : account.note, 12, mutedColor, false);
            roleText.setSingleLine(true);
            texts.addView(roleText);
            top.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout right = new LinearLayout(this);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.END);
            TextView value = homeText(bountyLabel(account.estimatedTokens), 14, textColor, true);
            value.setGravity(Gravity.END);
            right.addView(value);
            TextView status = homeText(statusLabel(account), 12,
                    working ? Color.rgb(22, 163, 74) : mutedColor, true);
            status.setGravity(Gravity.END);
            status.setPadding(0, dp(3), 0, 0);
            right.addView(status);
            top.addView(right);
            card.addView(top);
            if (account.lastActiveAt != 0) {
                TextView lastActive = homeText("Terakhir aktif "
                        + new SimpleDateFormat("d MMM, HH:mm", new Locale("id", "ID"))
                                .format(new Date(account.lastActiveAt)), 12, noteColor, false);
                lastActive.setPadding(dp(46), dp(10), dp(8), 0);
                card.addView(lastActive);
            }
            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress((int) Math.min(100, account.estimatedTokens * 100 / maxTokens));
            bar.getProgressDrawable().setTint(PIRATE_GOLD);
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(7));
            barParams.topMargin = dp(10);
            card.addView(bar, barParams);
            card.setOnClickListener(v -> switchAccount(account.id));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(12);
            monitorContent.addView(card, cardParams);
            rank++;
        }
    }

    private void pollWebViews() {
        for (Map.Entry<String, WebView> entry : new ArrayList<>(webViews.entrySet())) {
            Account account = findAccount(entry.getKey());
            if (account != null) pollAccount(account, entry.getValue());
        }
    }

    private void pollAccount(Account account, WebView webView) {
        String js = "(function(){try{"
                + "var t=document.body?document.body.innerText:'';"
                + "var stop=!!document.querySelector('[aria-label*=\"Stop\" i],[aria-label*=\"Berhenti\" i]');"
                + "var login=/login|sign in|masuk/i.test(location.pathname+' '+t.slice(0,400));"
                + "var imgs=document.images;var av='';"
                + "for(var i=0;i<imgs.length;i++){var im=imgs[i];"
                + "var hint=((im.alt||'')+' '+(im.src||'')).toLowerCase();"
                + "if(hint.indexOf('avatar')>=0||hint.indexOf('profile')>=0){av=im.src;break;}}"
                + "return JSON.stringify({len:t.length,stop:stop,login:login,avatar:av});"
                + "}catch(e){return '{}';}})()";
        webView.evaluateJavascript(js, value -> {
            try {
                if (value == null || "null".equals(value)) return;
                String unquoted = new org.json.JSONTokener(value).nextValue().toString();
                JSONObject json = new JSONObject(unquoted);
                int len = json.optInt("len", 0);
                boolean stop = json.optBoolean("stop", false);
                boolean login = json.optBoolean("login", false);
                String avatar = json.optString("avatar", "");
                boolean grew = len > account.lastTextLength + 40;
                account.lastTextLength = len;
                boolean wasWorking = account.working;
                account.working = stop || grew;
                if (account.working) account.lastActiveAt = System.currentTimeMillis();
                if (!login && len > 200) {
                    account.seenLoggedIn = true;
                    long estimate = len / 4L;
                    if (estimate > account.estimatedTokens) account.estimatedTokens = estimate;
                }
                if (!avatar.isEmpty() && !avatar.equals(account.avatarUrl)
                        && avatar.startsWith("http")) {
                    account.avatarUrl = avatar;
                    downloadAvatar(account, avatar);
                }
                saveAccounts();
                if (wasWorking != account.working) refreshVisibleLists();
            } catch (Exception ignored) {
                // Monitoring is best-effort.
            }
        });
    }

    private void refreshVisibleLists() {
        if (homeOverlay != null && homeOverlay.getVisibility() == View.VISIBLE) renderHome();
        if (monitorOverlay != null && monitorOverlay.getVisibility() == View.VISIBLE) renderMonitor();
        if (pickerOverlay != null && pickerOverlay.getVisibility() == View.VISIBLE) renderAccountList();
    }

    private void downloadAvatar(Account account, String url) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "MuseDeck/0.2");
                File dir = new File(getFilesDir(), "avatars");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, account.id + ".img");
                try (InputStream in = conn.getInputStream();
                     FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) > 0) fos.write(buffer, 0, read);
                }
                if (BitmapFactory.decodeFile(out.getAbsolutePath()) != null) {
                    account.avatarPath = out.getAbsolutePath();
                    runOnUiThread(() -> {
                        saveAccounts();
                        updateTopBar();
                        refreshVisibleLists();
                    });
                }
            } catch (Exception ignored) {
                // Fall back to initials avatar.
            }
        }).start();
    }

    private FrameLayout buildPopupOverlay() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(bgColor);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        overlay.addView(column, matchParent());

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), 0, dp(8), 0);
        bar.setBackgroundColor(panelColor);

        TextView label = new TextView(this);
        label.setText("Jendela login / tautan");
        label.setTextColor(textColor);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button close = iconButton("✕", "Tutup jendela");
        close.setOnClickListener(v -> closePopup());
        bar.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
        column.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        popupContainer = new FrameLayout(this);
        popupContainer.setBackgroundColor(Color.WHITE);
        column.addView(popupContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        return overlay;
    }

    private View buildUnsupportedView() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(28), dp(28), dp(28), dp(28));
        layout.setBackground(gradient(panelColor, bgColor, 0));

        TextView title = new TextView(this);
        title.setText("WebView di HP ini belum mendukung multi-profil");
        title.setTextColor(textColor);
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        layout.addView(title);

        TextView body = new TextView(this);
        body.setText("\nMuse Deck butuh fitur MULTI_PROFILE supaya cookies tiap akun Muse benar-benar terpisah. "
                + "Perbarui Android System WebView (atau Chrome, tergantung HP-nya), lalu buka Muse Deck lagi.\n");
        body.setTextColor(mutedColor);
        body.setTextSize(15);
        layout.addView(body);

        Button update = new Button(this);
        update.setText("Perbarui Android System WebView");
        update.setAllCaps(false);
        update.setTextColor(Color.WHITE);
        update.setBackground(rounded(accentColor, accentColor, 999));
        update.setTextColor(contrastOn(accentColor));
        update.setOnClickListener(v -> openExternal(Uri.parse(
                "https://play.google.com/store/apps/details?id=com.google.android.webview")));
        layout.addView(update, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        return layout;
    }

    
private void showPicker() {
        currentTab = "agent";
        if (homeOverlay != null) homeOverlay.setVisibility(View.GONE);
        if (monitorOverlay != null) monitorOverlay.setVisibility(View.GONE);
        if (themeOverlay != null) themeOverlay.setVisibility(View.GONE);
        renderAccountList();
        updateNavSelection();
        pickerOverlay.setVisibility(View.VISIBLE);
        pickerOverlay.bringToFront();
        if (pickerPanel != null) {
            pickerPanel.setTranslationY(dp(90));
            pickerPanel.setAlpha(0f);
            pickerPanel.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(280)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    
private void renderAccountList() {
        if (accountList == null) return;
        accountList.removeAllViews();
        if (agentCountChip != null) {
            agentCountChip.setText(accounts.size() + " kru");
        }
        String query = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);

        int animationIndex = 0;
        if (query.isEmpty()) {
            Account active = activeAccount();
            if (active != null) {
                View hero = buildHeroCard(active);
                accountList.addView(hero);
                animateIn(hero, animationIndex++);
            }
            TextView section = new TextView(this);
            section.setText("Kru kamu");
            section.setTextColor(mutedColor);
            section.setTextSize(15);
            section.setTypeface(Typeface.DEFAULT_BOLD);
            
            section.setPadding(dp(4), dp(14), dp(4), dp(8));
            accountList.addView(section);
        }

        int shown = 0;
        for (Account account : accounts) {
            String haystack = (account.name + " " + account.note + " " + account.jollyRoger).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !haystack.contains(query)) continue;
            View card = buildAccountCard(account);
            accountList.addView(card);
            animateIn(card, animationIndex++);
            shown++;
        }

        if (shown == 0) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(34), dp(20), dp(34));
            empty.setBackground(rounded(cardColor, borderColor, 22));
            TextView icon = new TextView(this);
            icon.setText("⌕");
            icon.setTextColor(accentColor);
            icon.setTextSize(34);
            icon.setGravity(Gravity.CENTER);
            empty.addView(icon);
            TextView emptyText = new TextView(this);
            emptyText.setText("Kru tidak ditemukan");
            emptyText.setTextColor(textColor);
            emptyText.setTypeface(Typeface.DEFAULT_BOLD);
            emptyText.setGravity(Gravity.CENTER);
            empty.addView(emptyText);
            TextView emptyHint = new TextView(this);
            emptyHint.setText("Coba kata kunci nama, peran, atau Jolly Roger lain.");
            emptyHint.setTextColor(mutedColor);
            emptyHint.setGravity(Gravity.CENTER);
            empty.addView(emptyHint);
            accountList.addView(empty);
        }
    }

    private void animateIn(View view, int index) {
        view.setAlpha(0f);
        view.setTranslationY(dp(18));
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.min(index, 8) * 45L)
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private View buildHeroCard(Account account) {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(18), dp(16), dp(14), dp(16));
        hero.setBackground(roundedStroke(cardColor, PIRATE_GOLD, 18, 2));
        hero.setElevation(dp(6));

        hero.addView(avatarView(account, 64, true), new LinearLayout.LayoutParams(dp(64), dp(64)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(14), 0, dp(6), 0);

        TextView badge = chip("●  AGENT AKTIF", PIRATE_GOLD);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeParams.bottomMargin = dp(5);
        texts.addView(badge, badgeParams);

        TextView name = new TextView(this);
        name.setText(account.name);
        name.setTextColor(textColor);
        name.setTextSize(20);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setSingleLine(true);
        texts.addView(name);

        TextView note = new TextView(this);
        note.setText("Jolly Roger " + account.jollyRoger + " · "
                + (account.note == null || account.note.isEmpty()
                        ? jrRole(account.jollyRoger) : account.note));
        note.setTextColor(noteColor);
        note.setTextSize(13);
        note.setSingleLine(true);
        texts.addView(note);

        TextView last = new TextView(this);
        last.setText(account.lastOpenedAt == 0
                ? "Siap untuk login pertama"
                : "Terakhir dibuka " + new SimpleDateFormat("d MMM, HH:mm", new Locale("id", "ID"))
                        .format(new Date(account.lastOpenedAt)));
        last.setTextColor(mutedColor);
        last.setTextSize(12);
        last.setPadding(0, dp(4), 0, 0);
        texts.addView(last);

        hero.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button edit = iconButton("✎", "Edit " + account.name);
        edit.setOnClickListener(v -> showAccountDialog(account));
        hero.addView(edit, new LinearLayout.LayoutParams(dp(38), dp(38)));
        return hero;
    }

private View buildAccountCard(Account account) {
        boolean active = account.id.equals(activeId);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(15), dp(12), dp(15));
        card.setMinimumHeight(dp(82));
        card.setBackground(roundedStroke(cardColor, active ? PIRATE_GOLD : borderColor, 18, active ? 2 : 1));
        card.setElevation(active ? dp(6) : dp(2));
        card.setOnClickListener(v -> switchAccount(account.id));

        card.addView(avatarView(account, 50, active), new LinearLayout.LayoutParams(dp(50), dp(50)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(14), 0, dp(8), 0);

        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText(account.name);
        name.setTextColor(textColor);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextSize(16);
        name.setSingleLine(true);
        nameRow.addView(name, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (active) {
            TextView activeChip = chip("Aktif", PIRATE_GOLD);
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.leftMargin = dp(8);
            nameRow.addView(activeChip, chipParams);
        }
        texts.addView(nameRow);

        TextView note = new TextView(this);
        note.setText(account.jollyRoger + " · " + (account.note == null || account.note.isEmpty()
                ? jrRole(account.jollyRoger) : account.note));
        note.setTextColor(noteColor);
        note.setTextSize(13);
        note.setSingleLine(true);
        note.setPadding(0, dp(2), 0, 0);
        texts.addView(note);

        TextView last = new TextView(this);
        last.setText((account.working || account.loading)
                ? "● Bekerja · " + bountyLabel(account.estimatedTokens)
                : account.lastOpenedAt == 0
                        ? "Belum login · belum naik kapal"
                        : "Terakhir dibuka " + new SimpleDateFormat("d MMM, HH:mm", new Locale("id", "ID"))
                                .format(new Date(account.lastOpenedAt)));
        last.setTextColor(mutedColor);
        last.setTextSize(12);
        last.setSingleLine(true);
        texts.addView(last);

        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button edit = iconButton("✎", "Edit " + account.name);
        edit.setOnClickListener(v -> showAccountDialog(account));
        card.addView(edit, new LinearLayout.LayoutParams(dp(38), dp(40)));

        TextView arrow = new TextView(this);
        arrow.setText(active ? "✓" : "›");
        arrow.setTextColor(active ? PIRATE_GOLD : mutedColor);
        arrow.setTextSize(active ? 16 : 22);
        arrow.setTypeface(Typeface.DEFAULT_BOLD);
        arrow.setGravity(Gravity.CENTER);
        card.addView(arrow, new LinearLayout.LayoutParams(dp(24), dp(40)));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        card.setLayoutParams(params);
        return card;
    }

    private FrameLayout avatarView(Account account, int sizeDp, boolean active) {
        FrameLayout box = new FrameLayout(this);
        JollyRogerView medallion = new JollyRogerView(this, account.jollyRoger);
        box.addView(medallion, matchParent());
        // Jolly Roger only; the Muse account avatar is not shown.
        addStatusDot(box, account);
        return box;
    }

    /** Medallion avatar: black flag, gold ring, skull and the character's accessory. */
    private class JollyRogerView extends View {
        private final String kind;
        private final int accent;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        JollyRogerView(android.content.Context context, String jollyRoger) {
            super(context);
            String[] entry = JOLLY_ROGERS[jrIndex(jollyRoger)];
            kind = entry[3];
            accent = Color.parseColor(entry[4]);
            setContentDescription("Jolly Roger " + entry[0]);
        }

        private void fill(int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
        }

        private void stroke(int color, float width) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(color);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float size = Math.min(getWidth(), getHeight());
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = size / 2f - Math.max(2f, size * 0.035f);
            int bone = Color.rgb(245, 239, 224);
            int skull = Color.rgb(247, 242, 226);
            int ink = Color.rgb(20, 20, 20);

            fill(ink);
            canvas.drawCircle(cx, cy, r, paint);
            stroke(PIRATE_GOLD, Math.max(2f, r * 0.07f));
            canvas.drawCircle(cx, cy, r - Math.max(1f, r * 0.035f), paint);

            // accessories behind the skull
            if ("afro".equals(kind)) {
                fill(accent);
                canvas.drawCircle(cx - 0.34f * r, cy - 0.5f * r, 0.27f * r, paint);
                canvas.drawCircle(cx, cy - 0.64f * r, 0.31f * r, paint);
                canvas.drawCircle(cx + 0.34f * r, cy - 0.5f * r, 0.27f * r, paint);
            } else if ("antler".equals(kind) || "horns".equals(kind)) {
                stroke(accent, r * 0.11f);
                canvas.drawLine(cx - 0.4f * r, cy - 0.38f * r, cx - 0.64f * r, cy - 0.8f * r, paint);
                canvas.drawLine(cx + 0.4f * r, cy - 0.38f * r, cx + 0.64f * r, cy - 0.8f * r, paint);
            } else if ("flame".equals(kind)) {
                fill(accent);
                Path flame = new Path();
                flame.moveTo(cx, cy - 0.95f * r);
                flame.quadTo(cx + 0.24f * r, cy - 0.6f * r, cx + 0.06f * r, cy - 0.42f * r);
                flame.quadTo(cx - 0.1f * r, cy - 0.62f * r, cx - 0.3f * r, cy - 0.38f * r);
                flame.quadTo(cx - 0.34f * r, cy - 0.16f * r, cx - 0.12f * r, cy - 0.14f * r);
                flame.lineTo(cx + 0.2f * r, cy - 0.14f * r);
                flame.quadTo(cx + 0.36f * r, cy - 0.4f * r, cx + 0.18f * r, cy - 0.66f * r);
                flame.close();
                canvas.drawPath(flame, paint);
            } else if ("star".equals(kind)) {
                fill(accent);
                Path star = new Path();
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float rad = (i % 2 == 0 ? 0.3f : 0.13f) * r;
                    float x = cx + (float) Math.cos(ang) * rad;
                    float y = cy - 0.7f * r + (float) Math.sin(ang) * rad;
                    if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
                }
                star.close();
                canvas.drawPath(star, paint);
            } else if ("feather".equals(kind)) {
                stroke(accent, r * 0.13f);
                canvas.drawArc(new RectF(cx - 0.75f * r, cy - 0.85f * r, cx + 0.75f * r, cy + 0.55f * r),
                        200, 140, false, paint);
            }

            // crossbones
            stroke(bone, r * 0.13f);
            canvas.drawLine(cx - 0.55f * r, cy + 0.62f * r, cx + 0.55f * r, cy + 0.28f * r, paint);
            canvas.drawLine(cx + 0.55f * r, cy + 0.62f * r, cx - 0.55f * r, cy + 0.28f * r, paint);
            fill(bone);
            canvas.drawCircle(cx - 0.55f * r, cy + 0.62f * r, 0.11f * r, paint);
            canvas.drawCircle(cx + 0.55f * r, cy + 0.28f * r, 0.11f * r, paint);
            canvas.drawCircle(cx + 0.55f * r, cy + 0.62f * r, 0.11f * r, paint);
            canvas.drawCircle(cx - 0.55f * r, cy + 0.28f * r, 0.11f * r, paint);

            // skull
            fill(skull);
            canvas.drawOval(new RectF(cx - 0.52f * r, cy - 0.53f * r, cx + 0.52f * r, cy + 0.43f * r), paint);
            canvas.drawRoundRect(new RectF(cx - 0.24f * r, cy + 0.3f * r, cx + 0.24f * r, cy + 0.56f * r),
                    0.1f * r, 0.1f * r, paint);
            fill(ink);
            canvas.drawCircle(cx - 0.2f * r, cy - 0.04f * r, 0.13f * r, paint);
            canvas.drawCircle(cx + 0.2f * r, cy - 0.04f * r, 0.13f * r, paint);
            Path nose = new Path();
            nose.moveTo(cx, cy + 0.08f * r);
            nose.lineTo(cx - 0.08f * r, cy + 0.24f * r);
            nose.lineTo(cx + 0.08f * r, cy + 0.24f * r);
            nose.close();
            canvas.drawPath(nose, paint);
            stroke(ink, Math.max(1.2f, r * 0.045f));
            for (float dx : new float[]{-0.12f, 0f, 0.12f}) {
                canvas.drawLine(cx + dx * r, cy + 0.34f * r, cx + dx * r, cy + 0.52f * r, paint);
            }

            // accessories in front
            switch (kind) {
                case "hat": {
                    fill(accent);
                    canvas.drawOval(new RectF(cx - 0.68f * r, cy - 0.6f * r, cx + 0.68f * r, cy - 0.24f * r), paint);
                    canvas.drawArc(new RectF(cx - 0.38f * r, cy - 0.8f * r, cx + 0.38f * r, cy - 0.12f * r),
                            180, 180, true, paint);
                    fill(PIRATE_RED);
                    canvas.drawRect(cx - 0.38f * r, cy - 0.52f * r, cx + 0.38f * r, cy - 0.42f * r, paint);
                    break;
                }
                case "bigmom": {
                    fill(accent);
                    canvas.drawOval(new RectF(cx - 0.62f * r, cy - 0.58f * r, cx + 0.62f * r, cy - 0.26f * r), paint);
                    canvas.drawArc(new RectF(cx - 0.34f * r, cy - 0.86f * r, cx + 0.34f * r, cy - 0.14f * r),
                            180, 180, true, paint);
                    fill(Color.rgb(217, 58, 43));
                    canvas.drawCircle(cx, cy - 0.62f * r, 0.09f * r, paint);
                    break;
                }
                case "sabohat": {
                    fill(accent);
                    canvas.drawOval(new RectF(cx - 0.6f * r, cy - 0.56f * r, cx + 0.6f * r, cy - 0.28f * r), paint);
                    canvas.drawRect(cx - 0.3f * r, cy - 0.88f * r, cx + 0.3f * r, cy - 0.42f * r, paint);
                    stroke(Color.rgb(90, 60, 30), r * 0.07f);
                    canvas.drawCircle(cx - 0.16f * r, cy - 0.58f * r, 0.11f * r, paint);
                    canvas.drawCircle(cx + 0.16f * r, cy - 0.58f * r, 0.11f * r, paint);
                    break;
                }
                case "bandana": {
                    fill(accent);
                    canvas.drawArc(new RectF(cx - 0.54f * r, cy - 0.64f * r, cx + 0.54f * r, cy + 0.08f * r),
                            180, 180, true, paint);
                    break;
                }
                case "orange": {
                    fill(accent);
                    canvas.drawCircle(cx + 0.48f * r, cy - 0.48f * r, 0.2f * r, paint);
                    fill(Color.rgb(46, 125, 79));
                    canvas.drawOval(new RectF(cx + 0.44f * r, cy - 0.76f * r, cx + 0.72f * r, cy - 0.62f * r), paint);
                    break;
                }
                case "antler": {
                    fill(accent);
                    canvas.drawOval(new RectF(cx - 0.54f * r, cy - 0.58f * r, cx + 0.54f * r, cy - 0.22f * r), paint);
                    break;
                }
                case "flower": {
                    fill(accent);
                    for (float[] o : new float[][]{{0, -0.14f}, {0.14f, 0}, {0, 0.14f}, {-0.14f, 0}}) {
                        canvas.drawCircle(cx + (0.52f + o[0]) * r, cy + (-0.42f + o[1]) * r, 0.12f * r, paint);
                    }
                    fill(Color.rgb(242, 201, 76));
                    canvas.drawCircle(cx + 0.52f * r, cy - 0.42f * r, 0.08f * r, paint);
                    break;
                }
                case "scar": {
                    stroke(accent, r * 0.07f);
                    for (int i = 0; i < 3; i++) {
                        canvas.drawLine(cx + (-0.34f + i * 0.14f) * r, cy - 0.24f * r,
                                cx + (-0.2f + i * 0.14f) * r, cy + 0.06f * r, paint);
                    }
                    break;
                }
                case "spots": {
                    fill(accent);
                    canvas.drawCircle(cx - 0.4f * r, cy - 0.4f * r, 0.1f * r, paint);
                    canvas.drawCircle(cx + 0.42f * r, cy - 0.34f * r, 0.08f * r, paint);
                    canvas.drawCircle(cx + 0.3f * r, cy + 0.62f * r, 0.08f * r, paint);
                    break;
                }
                case "snake": {
                    stroke(accent, r * 0.12f);
                    canvas.drawArc(new RectF(cx + 0.3f * r, cy - 0.62f * r, cx + 0.88f * r, cy + 0.58f * r),
                            300, 220, false, paint);
                    break;
                }
                case "moon": {
                    fill(accent);
                    canvas.drawArc(new RectF(cx - 0.62f * r, cy + 0.14f * r, cx + 0.62f * r, cy + 0.88f * r),
                            15, 150, true, paint);
                    break;
                }
                case "nose": {
                    fill(PIRATE_RED);
                    canvas.drawCircle(cx, cy + 0.14f * r, 0.16f * r, paint);
                    break;
                }
                case "gear": {
                    stroke(accent, r * 0.12f);
                    canvas.drawCircle(cx + 0.52f * r, cy - 0.52f * r, 0.2f * r, paint);
                    break;
                }
                case "beard": {
                    fill(accent);
                    canvas.drawArc(new RectF(cx - 0.44f * r, cy + 0.02f * r, cx + 0.44f * r, cy + 0.98f * r),
                            10, 160, true, paint);
                    break;
                }
                case "stache": {
                    fill(accent);
                    canvas.drawOval(new RectF(cx - 0.5f * r, cy + 0.18f * r, cx - 0.02f * r, cy + 0.4f * r), paint);
                    canvas.drawOval(new RectF(cx + 0.02f * r, cy + 0.18f * r, cx + 0.5f * r, cy + 0.4f * r), paint);
                    break;
                }
                case "swirl": {
                    stroke(accent, r * 0.08f);
                    canvas.drawArc(new RectF(cx + 0.16f * r, cy - 0.44f * r, cx + 0.54f * r, cy - 0.06f * r),
                            0, 300, false, paint);
                    break;
                }
                case "goggles": {
                    stroke(accent, r * 0.08f);
                    canvas.drawCircle(cx - 0.24f * r, cy - 0.34f * r, 0.17f * r, paint);
                    canvas.drawCircle(cx + 0.24f * r, cy - 0.34f * r, 0.17f * r, paint);
                    canvas.drawLine(cx - 0.07f * r, cy - 0.34f * r, cx + 0.07f * r, cy - 0.34f * r, paint);
                    break;
                }
                case "glasses": {
                    stroke(accent, r * 0.06f);
                    canvas.drawRoundRect(new RectF(cx - 0.42f * r, cy - 0.18f * r, cx - 0.04f * r, cy + 0.1f * r),
                            0.06f * r, 0.06f * r, paint);
                    canvas.drawRoundRect(new RectF(cx + 0.04f * r, cy - 0.18f * r, cx + 0.42f * r, cy + 0.1f * r),
                            0.06f * r, 0.06f * r, paint);
                    break;
                }
                case "wave": {
                    stroke(accent, r * 0.11f);
                    Path wave = new Path();
                    for (int i = 0; i <= 24; i++) {
                        float x = cx + (-0.6f + 0.05f * i) * r;
                        float y = cy + 0.62f * r + (float) Math.sin(i * 0.9) * 0.07f * r;
                        if (i == 0) wave.moveTo(x, y); else wave.lineTo(x, y);
                    }
                    canvas.drawPath(wave, paint);
                    break;
                }
                case "cross": {
                    stroke(accent, r * 0.12f);
                    canvas.drawLine(cx, cy - 0.84f * r, cx, cy - 0.34f * r, paint);
                    canvas.drawLine(cx - 0.22f * r, cy - 0.64f * r, cx + 0.22f * r, cy - 0.64f * r, paint);
                    break;
                }
                case "hook": {
                    stroke(Color.rgb(192, 192, 200), r * 0.1f);
                    canvas.drawArc(new RectF(cx + 0.34f * r, cy + 0.1f * r, cx + 0.82f * r, cy + 0.66f * r),
                            90, 270, false, paint);
                    break;
                }
                case "paw": {
                    fill(accent);
                    canvas.drawOval(new RectF(cx + 0.34f * r, cy + 0.34f * r, cx + 0.68f * r, cy + 0.62f * r), paint);
                    canvas.drawCircle(cx + 0.36f * r, cy + 0.28f * r, 0.08f * r, paint);
                    canvas.drawCircle(cx + 0.52f * r, cy + 0.22f * r, 0.08f * r, paint);
                    canvas.drawCircle(cx + 0.68f * r, cy + 0.3f * r, 0.08f * r, paint);
                    break;
                }
                default:
                    break;
            }
        }
    }

    private void addStatusDot(FrameLayout box) {
        addStatusDot(box, null);
    }

    private void addStatusDot(FrameLayout box, Account account) {
        View dot = new View(this);
        int dotColor = account != null && (account.working || account.loading)
                ? Color.rgb(34, 197, 94)
                : account != null && !account.seenLoggedIn && account.lastOpenedAt == 0
                        ? Color.rgb(245, 158, 11) : Color.rgb(34, 197, 94);
        dot.setBackground(rounded(dotColor, bgColor, 999));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(13), dp(13),
                Gravity.TOP | Gravity.END);
        params.topMargin = dp(2);
        params.rightMargin = dp(2);
        box.addView(dot, params);
    }

    private FrameLayout emblemView() {
        FrameLayout emblem = new FrameLayout(this);
        emblem.addView(new JollyRogerView(this, "Luffy"), matchParent());
        return emblem;
    }

    private TextView chip(String text, int color) {
        TextView chip = new TextView(this);
        chip.setText(text);
        chip.setTextColor(color);
        chip.setTextSize(11);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setLetterSpacing(0.06f);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(14), dp(6), dp(14), dp(6));
        chip.setBackground(rounded(Color.argb(36, Color.red(color), Color.green(color), Color.blue(color)),
                Color.argb(70, Color.red(color), Color.green(color), Color.blue(color)), 999));
        return chip;
    }

    private void showAccountDialog(Account existing) {
        boolean isNew = existing == null;

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(22), dp(8), dp(22), dp(6));

        EditText nameInput = dialogInput("Nama agent, mis. Piko");
        nameInput.setText(isNew ? "Muse " + (accounts.size() + 1) : existing.name);
        form.addView(label("Nama agent"));
        form.addView(nameInput);

        EditText noteInput = dialogInput("Peran / proyek, mis. SapaCare");
        noteInput.setText(isNew ? "" : existing.note);
        form.addView(label("Peran / catatan"));
        form.addView(noteInput);

        // Jolly Roger picker: one flag per crew member.
        form.addView(label("Jolly Roger (avatar agent)"));
        final String[] selectedJr = {isNew ? nextFreeJollyRoger() : existing.jollyRoger};
        LinearLayout jrRow = new LinearLayout(this);
        jrRow.setOrientation(LinearLayout.HORIZONTAL);
        jrRow.setGravity(Gravity.CENTER_VERTICAL);
        jrRow.setPadding(dp(14), dp(10), dp(14), dp(10));
        jrRow.setBackground(rounded(cardColor, borderColor, 16));
        final FrameLayout jrPreview = new FrameLayout(this);
        jrPreview.addView(new JollyRogerView(this, selectedJr[0]), matchParent());
        jrRow.addView(jrPreview, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout jrTexts = new LinearLayout(this);
        jrTexts.setOrientation(LinearLayout.VERTICAL);
        jrTexts.setPadding(dp(12), 0, dp(8), 0);
        final TextView jrName = new TextView(this);
        jrName.setText(selectedJr[0]);
        jrName.setTextColor(textColor);
        jrName.setTextSize(15);
        jrName.setTypeface(Typeface.DEFAULT_BOLD);
        jrTexts.addView(jrName);
        final TextView jrRoleText = new TextView(this);
        jrRoleText.setText(jrRole(selectedJr[0]) + " · ketuk buat ganti bendera");
        jrRoleText.setTextColor(mutedColor);
        jrRoleText.setTextSize(12);
        jrTexts.addView(jrRoleText);
        jrRow.addView(jrTexts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView jrChevron = new TextView(this);
        jrChevron.setText("›");
        jrChevron.setTextColor(mutedColor);
        jrChevron.setTextSize(22);
        jrChevron.setTypeface(Typeface.DEFAULT_BOLD);
        jrRow.addView(jrChevron);
        jrRow.setOnClickListener(v -> showJollyRogerPicker(existing, picked -> {
            selectedJr[0] = picked;
            jrPreview.removeAllViews();
            jrPreview.addView(new JollyRogerView(this, picked), matchParent());
            jrName.setText(picked);
            jrRoleText.setText(jrRole(picked) + " · ketuk buat ganti bendera");
        }));
        form.addView(jrRow);

        if (!isNew) {
            Button avatarButton = new Button(this);
            avatarButton.setText("Pilih foto akun dari galeri (stempel kecil)");
            avatarButton.setAllCaps(false);
            avatarButton.setTextColor(accentColor);
            avatarButton.setTypeface(Typeface.DEFAULT_BOLD);
            avatarButton.setBackground(rounded(cardActiveColor, borderColor, 999));
            avatarButton.setPadding(dp(22), dp(10), dp(22), dp(10));
            avatarButton.setOnClickListener(v -> {
                pendingAvatarAccountId = existing.id;
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.setType("image/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(intent, AVATAR_REQUEST);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(this, "Tidak ada aplikasi galeri.", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            avatarParams.topMargin = dp(14);
            form.addView(avatarButton, avatarParams);
        }

        form.addView(label("Warna"));
        LinearLayout colors = new LinearLayout(this);
        colors.setOrientation(LinearLayout.HORIZONTAL);
        int[] selectedColor = {isNew ? COLOR_CHOICES[accounts.size() % COLOR_CHOICES.length] : existing.color};
        List<Button> colorButtons = new ArrayList<>();
        for (int color : COLOR_CHOICES) {
            Button dot = new Button(this);
            dot.setText(color == selectedColor[0] ? "✓" : "");
            dot.setTextColor(Color.WHITE);
            dot.setBackground(rounded(color, color, 999));
            dot.setOnClickListener(v -> {
                selectedColor[0] = color;
                for (Button b : colorButtons) b.setText("");
                dot.setText("✓");
            });
            colorButtons.add(dot);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(42), dp(42));
            p.rightMargin = dp(8);
            colors.addView(dot, p);
        }
        form.addView(colors);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(isNew ? "Rekrut Kru Baru" : "Edit " + existing.name)
                .setView(scroll)
                .setNegativeButton("Batal", null)
                .setPositiveButton(isNew ? "Rekrut" : "Simpan", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    if (name.isEmpty()) name = "Muse";
                    String note = noteInput.getText().toString().trim();
                    if (isNew) {
                        String id = UUID.randomUUID().toString();
                        Account account = new Account(
                                id,
                                "muse_" + id.replace("-", ""),
                                name, note, selectedColor[0], 0L);
                        account.jollyRoger = selectedJr[0];
                        accounts.add(account);
                        saveAccounts();
                        switchAccount(account.id);
                    } else {
                        existing.name = name;
                        existing.note = note;
                        existing.color = selectedColor[0];
                        existing.jollyRoger = selectedJr[0];
                        saveAccounts();
                        updateTopBar();
                        refreshVisibleLists();
                    }
                });

        if (!isNew && accounts.size() > 1) {
            builder.setNeutralButton("Hapus kru", (dialog, which) -> confirmDelete(existing));
        }
        AlertDialog dialog = builder.show();
        styleDialog(dialog);
    }

    private String nextFreeJollyRoger() {
        for (String[] entry : JOLLY_ROGERS) {
            boolean used = false;
            for (Account account : accounts) {
                if (entry[0].equals(account.jollyRoger)) { used = true; break; }
            }
            if (!used) return entry[0];
        }
        return JOLLY_ROGERS[accounts.size() % JOLLY_ROGERS.length][0];
    }

    private void showJollyRogerPicker(Account existing, Consumer<String> onPick) {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(18), dp(8), dp(18), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pilih Jolly Roger")
                .setView(scroll)
                .setNegativeButton("Batal", null)
                .create();

        String currentGroup = "";
        for (String[] entry : JOLLY_ROGERS) {
            if (!entry[1].equals(currentGroup)) {
                currentGroup = entry[1];
                TextView group = new TextView(this);
                group.setText(currentGroup);
                group.setTextColor(mutedColor);
                group.setTextSize(12);
                group.setTypeface(Typeface.DEFAULT_BOLD);
                group.setLetterSpacing(0.08f);
                group.setPadding(dp(4), dp(16), dp(4), dp(8));
                list.addView(group);
            }
            Account owner = null;
            for (Account account : accounts) {
                if (entry[0].equals(account.jollyRoger)
                        && (existing == null || !account.id.equals(existing.id))) {
                    owner = account;
                    break;
                }
            }
            final Account usedBy = owner;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(9), dp(14), dp(9));
            row.setBackground(rounded(cardColor, borderColor, 16));
            if (usedBy != null) row.setAlpha(0.45f);
            FrameLayout medal = new FrameLayout(this);
            medal.addView(new JollyRogerView(this, entry[0]), matchParent());
            row.addView(medal, new LinearLayout.LayoutParams(dp(46), dp(46)));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(dp(12), 0, dp(8), 0);
            TextView name = new TextView(this);
            name.setText(entry[0]);
            name.setTextColor(textColor);
            name.setTextSize(15);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            texts.addView(name);
            TextView role = new TextView(this);
            role.setText(usedBy != null ? "Dipakai " + usedBy.name : entry[2]);
            role.setTextColor(mutedColor);
            role.setTextSize(12);
            texts.addView(role);
            row.addView(texts, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.setOnClickListener(v -> {
                if (usedBy != null) {
                    Toast.makeText(this, "Jolly Roger " + entry[0] + " sudah dipakai "
                            + usedBy.name + ". Satu bendera buat satu kru.",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                dialog.dismiss();
                onPick.accept(entry[0]);
            });
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = dp(8);
            list.addView(row, rowParams);
        }
        dialog.setOnShowListener(d -> styleDialog(dialog));
        dialog.show();
    }

    private void confirmDelete(Account account) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus " + account.name + "?")
                .setMessage("Kru ini dihapus dari Muse Deck dan sesi login lokalnya dibersihkan. Akun Muse-nya sendiri tidak dihapus.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) -> deleteAccount(account))
                .show();
    }

    private void deleteAccount(Account account) {
        WebView webView = webViews.remove(account.id);
        if (webView != null) {
            webContainer.removeView(webView);
            webView.destroy();
        }
        try {
            ProfileStore.getInstance().deleteProfile(account.profileName);
        } catch (RuntimeException ignored) {
            // Profile may already be gone; removing the account entry is enough.
        }
        accounts.remove(account);
        if (account.id.equals(activeId)) {
            activeId = accounts.isEmpty() ? null : accounts.get(0).id;
        }
        saveAccounts();
        if (activeId != null) {
            switchAccount(activeId);
        }
        renderAccountList();
    }

    // ------------------------------------------------------------- Accounts

    private void switchAccount(String id) {
        Account account = findAccount(id);
        if (account == null && !accounts.isEmpty()) account = accounts.get(0);
        if (account == null) return;

        activeId = account.id;
        account.lastOpenedAt = System.currentTimeMillis();
        saveAccounts();
        updateTopBar();

        WebView webView = getOrCreateWebView(account);
        if (webView.getParent() != webContainer) {
            if (webView.getParent() instanceof ViewGroup) {
                ((ViewGroup) webView.getParent()).removeView(webView);
            }
            webContainer.addView(webView, matchParent());
        }
        for (Map.Entry<String, WebView> entry : webViews.entrySet()) {
            entry.getValue().setVisibility(entry.getKey().equals(activeId) ? View.VISIBLE : View.GONE);
        }
        webView.bringToFront();
        webView.onResume();

        hideOverlays();
        if (!"home".equals(currentTab)) currentTab = "chat";
        updateNavSelection();
        evictOldWebViews();
        pollAccount(account, webView);
    }

    private Account findAccount(String id) {
        if (id == null) return null;
        for (Account account : accounts) {
            if (account.id.equals(id)) return account;
        }
        return null;
    }

    private Account activeAccount() {
        return findAccount(activeId);
    }

    
private void updateTopBar() {
        Account account = activeAccount();
        if (account == null || activeTitle == null) return;
        activeTitle.setText(account.name);
        activeSubtitle.setText("Jolly Roger " + account.jollyRoger + " · " + jrRole(account.jollyRoger));
        if (activeAvatarBox != null) {
            activeAvatarBox.removeAllViews();
            activeAvatarBox.addView(avatarView(account, 38, true), matchParent());
        }
    }

    private void loadAccounts() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String json = prefs.getString("accounts_json", null);
        activeId = prefs.getString("active_id", null);
        if (json != null) {
            try {
                JSONArray array = new JSONArray(json);
                for (int i = 0; i < array.length(); i++) {
                    accounts.add(Account.fromJson(array.getJSONObject(i)));
                }
            } catch (JSONException ignored) {
                accounts.clear();
            }
        }
        if (accounts.isEmpty()) {
            accounts.add(new Account("piko", "muse_piko", "Piko",
                    "Akun utama / SapaCare", COLOR_CHOICES[0], 0L));
            accounts.add(new Account("muse-2", "muse_2", "Muse 2",
                    "", COLOR_CHOICES[1], 0L));
            accounts.add(new Account("muse-3", "muse_3", "Muse 3",
                    "", COLOR_CHOICES[2], 0L));
            activeId = accounts.get(0).id;
        }
        // Migration: give every crew member a Jolly Roger if they have none yet.
        boolean migrated = false;
        for (int i = 0; i < accounts.size(); i++) {
            Account account = accounts.get(i);
            if (account.jollyRoger == null || account.jollyRoger.isEmpty()) {
                account.jollyRoger = JOLLY_ROGERS[i % JOLLY_ROGERS.length][0];
                migrated = true;
            }
        }
        if (migrated) saveAccounts();
        if (findAccount(activeId) == null) activeId = accounts.get(0).id;
    }

    private void saveAccounts() {
        try {
            JSONArray array = new JSONArray();
            for (Account account : accounts) array.put(account.toJson());
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("accounts_json", array.toString())
                    .putString("active_id", activeId)
                    .apply();
        } catch (JSONException ignored) {
            // In-memory state still works for this session.
        }
    }

    // -------------------------------------------------------------- WebView

    private WebView getOrCreateWebView(Account account) {
        WebView existing = webViews.get(account.id); // also marks it recently used
        if (existing != null) return existing;

        WebView webView = createWebView(account, false);
        webViews.put(account.id, webView);
        webContainer.addView(webView, matchParent());
        webView.loadUrl(HOME_URL);
        return webView;
    }

    private WebView createWebView(Account account, boolean isPopup) {
        // Create/get the isolated profile first, then attach it before loading.
        Profile profile = ProfileStore.getInstance().getOrCreateProfile(account.profileName);

        WebView webView = new WebView(this);
        WebViewCompat.setProfile(webView, account.profileName);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, darkTheme);
        }

        CookieManager cookies = profile.getCookieManager();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new DeckWebViewClient(account));
        webView.setWebChromeClient(new DeckWebChromeClient(account, isPopup));
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) ->
                openExternal(Uri.parse(url)));
        return webView;
    }

    private void evictOldWebViews() {
        while (webViews.size() > MAX_LIVE_WEBVIEWS) {
            Iterator<Map.Entry<String, WebView>> iterator = webViews.entrySet().iterator();
            boolean evicted = false;
            while (iterator.hasNext()) {
                Map.Entry<String, WebView> entry = iterator.next();
                if (!entry.getKey().equals(activeId)) {
                    webContainer.removeView(entry.getValue());
                    entry.getValue().destroy();
                    iterator.remove();
                    evicted = true;
                    break;
                }
            }
            if (!evicted) break;
        }
    }

    private void closePopup() {
        if (popupWebView != null) {
            popupContainer.removeView(popupWebView);
            popupWebView.destroy();
            popupWebView = null;
        }
        if (popupOverlay != null) popupOverlay.setVisibility(View.GONE);
    }

    private class DeckWebViewClient extends WebViewClient {
        private final Account account;

        DeckWebViewClient(Account account) {
            this.account = account;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);

            if ("https".equals(scheme)) {
                if (isAllowedInApp(uri.getHost())) return false;
                openExternal(uri);
                return true;
            }
            if ("intent".equals(scheme) || "mailto".equals(scheme) || "tel".equals(scheme)
                    || "sms".equals(scheme) || "market".equals(scheme)) {
                openExternal(uri);
                return true;
            }
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            flushCookies(account);
            pollAccount(account, view);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (request.isForMainFrame()) {
                Toast.makeText(MainActivity.this,
                        "Halaman gagal dimuat. Cek koneksi lalu ketuk ↻.",
                        Toast.LENGTH_SHORT).show();
            }
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            webViews.values().remove(view);
            if (view.getParent() instanceof ViewGroup) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            if (view == popupWebView) {
                popupWebView = null;
                popupOverlay.setVisibility(View.GONE);
            }
            view.destroy();
            Toast.makeText(MainActivity.this,
                    "Halaman " + account.name + " dimuat ulang karena proses WebView berhenti.",
                    Toast.LENGTH_SHORT).show();
            if (account.id.equals(activeId) && popupOverlay.getVisibility() != View.VISIBLE) {
                switchAccount(account.id);
            }
            return true;
        }
    }

    private class DeckWebChromeClient extends WebChromeClient {
        private final Account account;
        private final boolean isPopup;

        DeckWebChromeClient(Account account, boolean isPopup) {
            this.account = account;
            this.isPopup = isPopup;
        }

        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            super.onProgressChanged(view, newProgress);
            if (!isPopup) {
                boolean wasLoading = account.loading;
                account.loading = newProgress < 100;
                if (account.loading) account.lastActiveAt = System.currentTimeMillis();
                if (wasLoading != account.loading) refreshVisibleLists();
            }
            if (!isPopup && account.id.equals(activeId) && loadProgress != null) {
                loadProgress.setProgress(newProgress);
                loadProgress.setVisibility(newProgress >= 100 ? View.INVISIBLE : View.VISIBLE);
            }
        }

        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture,
                                      android.os.Message resultMsg) {
            closePopup();
            popupWebView = createWebView(account, true);
            popupContainer.addView(popupWebView, matchParent());
            popupOverlay.setVisibility(View.VISIBLE);
            popupOverlay.bringToFront();

            WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
            transport.setWebView(popupWebView);
            resultMsg.sendToTarget();
            return true;
        }

        @Override
        public void onCloseWindow(WebView window) {
            if (isPopup || window == popupWebView) closePopup();
        }

        @Override
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (filePathCallback != null) filePathCallback.onReceiveValue(null);
            filePathCallback = callback;
            try {
                Intent intent = params.createIntent();
                startActivityForResult(Intent.createChooser(intent, "Pilih file"), FILE_CHOOSER_REQUEST);
                return true;
            } catch (ActivityNotFoundException e) {
                filePathCallback = null;
                Toast.makeText(MainActivity.this, "Tidak ada aplikasi pemilih file.", Toast.LENGTH_SHORT).show();
                return false;
            }
        }

        @Override
        public void onPermissionRequest(PermissionRequest request) {
            String host = request.getOrigin() == null ? "" : request.getOrigin().getHost();
            if (!"muse.ai".equals(host) && !(host != null && host.endsWith(".muse.ai"))) {
                request.deny();
                return;
            }

            List<String> androidPermissions = new ArrayList<>();
            for (String resource : request.getResources()) {
                if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)
                        && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    androidPermissions.add(Manifest.permission.RECORD_AUDIO);
                }
                if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)
                        && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    androidPermissions.add(Manifest.permission.CAMERA);
                }
            }

            if (androidPermissions.isEmpty()) {
                request.grant(request.getResources());
            } else {
                request.deny();
                requestPermissions(androidPermissions.toArray(new String[0]), 2001);
                Toast.makeText(MainActivity.this,
                        "Izinkan aksesnya, lalu coba tombol suara/kamera di Muse lagi.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean isAllowedInApp(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        String[] domains = {
                "muse.ai", "meta.com", "facebook.com", "instagram.com",
                "messenger.com", "threads.net", "whatsapp.com"
        };
        for (String domain : domains) {
            if (h.equals(domain) || h.endsWith("." + domain)) return true;
        }
        return h.equals("accounts.google.com")
                || h.equals("appleid.apple.com")
                || h.equals("login.microsoftonline.com");
    }

    private void flushCookies(Account account) {
        try {
            Profile profile = ProfileStore.getInstance().getProfile(account.profileName);
            if (profile != null) profile.getCookieManager().flush();
        } catch (RuntimeException ignored) {
            // Flushing is best-effort; cookies are still managed by WebView.
        }
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka tautan itu.", Toast.LENGTH_SHORT).show();
        }
    }

    // -------------------------------------------------------------- Lifecycle

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == AVATAR_REQUEST && resultCode == RESULT_OK && data != null
                && data.getData() != null && pendingAvatarAccountId != null) {
            Account account = findAccount(pendingAvatarAccountId);
            pendingAvatarAccountId = null;
            if (account != null) {
                try {
                    File dir = new File(getFilesDir(), "avatars");
                    if (!dir.exists()) dir.mkdirs();
                    File out = new File(dir, account.id + ".img");
                    try (InputStream in = getContentResolver().openInputStream(data.getData());
                         FileOutputStream fos = new FileOutputStream(out)) {
                        byte[] buffer = new byte[8192];
                        int read;
                        while (in != null && (read = in.read(buffer)) > 0) fos.write(buffer, 0, read);
                    }
                    if (BitmapFactory.decodeFile(out.getAbsolutePath()) != null) {
                        account.avatarPath = out.getAbsolutePath();
                        saveAccounts();
                        updateTopBar();
                        refreshVisibleLists();
                        Toast.makeText(this, "Avatar " + account.name + " diperbarui.",
                                Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(this, "Gagal membaca gambar avatar.", Toast.LENGTH_SHORT).show();
                }
            }
            return;
        }
        if (requestCode == FILE_CHOOSER_REQUEST && filePathCallback != null) {
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (popupOverlay != null && popupOverlay.getVisibility() == View.VISIBLE) {
            if (popupWebView != null && popupWebView.canGoBack()) {
                popupWebView.goBack();
            } else {
                closePopup();
            }
            return;
        }
        if (pickerOverlay != null && pickerOverlay.getVisibility() == View.VISIBLE) {
            pickerOverlay.setVisibility(View.GONE);
            currentTab = "chat";
            updateNavSelection();
            return;
        }
        if (monitorOverlay != null && monitorOverlay.getVisibility() == View.VISIBLE) {
            showHome();
            return;
        }
        if (themeOverlay != null && themeOverlay.getVisibility() == View.VISIBLE) {
            showHome();
            return;
        }
        if (homeOverlay != null && homeOverlay.getVisibility() == View.VISIBLE) {
            homeOverlay.setVisibility(View.GONE);
            currentTab = "chat";
            updateNavSelection();
            return;
        }
        WebView webView = webViews.get(activeId);
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            moveTaskToBack(true);
        }
    }

    @Override
    protected void onPause() {
        for (Account account : accounts) flushCookies(account);
        WebView webView = webViews.get(activeId);
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        WebView webView = webViews.get(activeId);
        if (webView != null) webView.onResume();
        refreshVpnStatus();
        pollWebViews();
        // Re-check for updates when returning from the background (throttled),
        // so a newly published version shows up without force-stopping the app.
        if (!updateDownloading
                && System.currentTimeMillis() - lastUpdateCheckAt > 60_000) {
            checkForUpdate(false);
        }
    }

    @Override
    protected void onDestroy() {
        monitorHandler.removeCallbacks(monitorRunnable);
        closePopup();
        for (WebView webView : webViews.values()) webView.destroy();
        webViews.clear();
        super.onDestroy();
    }

    // ---------------------------------------------------------------- Helpers

    
private Button iconButton(String text, String description) {
        Button button = new Button(this);
        button.setText(text);
        button.setContentDescription(description);
        button.setTextColor(textColor);
        button.setTextSize(17);
        button.setAllCaps(false);
        button.setBackground(rounded(cardColor, borderColor, 999));
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        return button;
    }

    
private TextView label(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(mutedColor);
        label.setTextSize(12);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setLetterSpacing(0.05f);
        label.setPadding(dp(2), dp(16), 0, dp(7));
        return label;
    }

    
private EditText dialogInput(String hint) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setHintTextColor(mutedColor);
        input.setTextColor(textColor);
        input.setTextSize(15);
        input.setSingleLine(true);
        input.setBackground(rounded(cardColor, borderColor, 13));
        input.setPadding(dp(18), dp(13), dp(18), dp(13));
        return input;
    }

    private void styleDialog(AlertDialog dialog) {
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(gradient(panelColor, bgColor, 24));
        }
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (positive != null) {
            positive.setTextColor(accentColor);
            positive.setTypeface(Typeface.DEFAULT_BOLD);
        }
        Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        if (negative != null) negative.setTextColor(mutedColor);
        Button neutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        if (neutral != null) neutral.setTextColor(Color.rgb(248, 113, 113));
    }

    private GradientDrawable gradient(int startColor, int endColor, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{startColor, endColor});
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private GradientDrawable roundedTop(GradientDrawable drawable, int radiusDp) {
        float r = dp(radiusDp);
        drawable.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return drawable;
    }

    private int lighten(int color, float amount) {
        return Color.rgb(
                Math.min(255, (int) (Color.red(color) + (255 - Color.red(color)) * amount)),
                Math.min(255, (int) (Color.green(color) + (255 - Color.green(color)) * amount)),
                Math.min(255, (int) (Color.blue(color) + (255 - Color.blue(color)) * amount)));
    }

    private int darken(int color, float factor) {
        return Color.rgb(
                (int) (Color.red(color) * factor),
                (int) (Color.green(color) * factor),
                (int) (Color.blue(color) * factor));
    }

    private GradientDrawable rounded(int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private String bountyLabel(long tokens) {
        return String.format(Locale.US, "%,d", Math.max(0, tokens)).replace(',', '.') + " Berry";
    }

    private GradientDrawable roundedStroke(int fill, int stroke, int radiusDp, int strokeDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(strokeDp), stroke);
        return drawable;
    }

    private String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "M";
        String[] parts = name.trim().split("\\s+");
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            if (!parts[i].isEmpty()) result.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return result.length() == 0 ? "M" : result.toString();
    }

    private FrameLayout.LayoutParams matchParent() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
