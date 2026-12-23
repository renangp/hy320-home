package br.renan.hy320home;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** Home estilo dock glass: papel de parede em gradiente, relogio,
 * pilulas de controle, dock flutuante e grade de apps abaixo. */
public class MainActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView greetingView;
    private TextView clockView;
    private TextView dateView;
    private TextView weatherView;
    private TextView musicView;
    private TextView backgroundView;
    private long lastWeatherFetch;
    private TextView focusLabel;
    private GridView gridView;
    private AppAdapter adapter;
    private View dockFirst;
    private TextView allLabel;
    private View headerView;
    private View spacerView;
    private View dockView;
    private TextView appsTitle;
    private boolean appsOpen;
    private boolean recentsOpen;
    private long lastHomeAt;
    private View recentsView;
    private LinearLayout recentsList;
    private String lastSignature = "";
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            updateClock(); updateMusic(); maybeFetchWeather();
            handler.postDelayed(this, 20000L);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(buildUi());
        refreshApps(true);
        focusDock();
        maybeAutoOpenHdmi();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        long now = System.currentTimeMillis();
        if (now - lastHomeAt < 700L) {
            lastHomeAt = 0;
            setRecentsOpen(!recentsOpen);
        } else {
            lastHomeAt = now;
            if (recentsOpen) setRecentsOpen(false);
            if (appsOpen) setAppsOpen(false);
            focusDock();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(clockTick);
        handler.post(clockTick);
        refreshApps(false);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(clockTick);
        super.onPause();
    }

    private void focusDock() {
        if (dockFirst == null) return;
        dockFirst.post(new Runnable() {
            @Override public void run() { dockFirst.requestFocus(); }
        });
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN && !appsOpen) {
            View focused = getCurrentFocus();
            if (focused == allLabel
                    || (dockView instanceof ViewGroup
                        && ((ViewGroup) dockView).indexOfChild(focused) >= 0)) {
                setAppsOpen(true);
                return true;
            }
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP && appsOpen
                && gridView != null && gridView.getSelectedItemPosition() < 5) {
            setAppsOpen(false);
            focusDock();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && recentsOpen) {
            setRecentsOpen(false); focusDock(); return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && appsOpen) {
            setAppsOpen(false);
            focusDock();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void setAppsOpen(boolean open) {
        appsOpen = open;
        int mainVis = open ? View.GONE : View.VISIBLE;
        if (headerView != null) headerView.setVisibility(mainVis);
        if (spacerView != null) spacerView.setVisibility(mainVis);
        if (focusLabel != null) focusLabel.setVisibility(mainVis);
        if (dockView != null) dockView.setVisibility(mainVis);
        if (allLabel != null) allLabel.setVisibility(mainVis);
        if (appsTitle != null) appsTitle.setVisibility(open ? View.VISIBLE : View.GONE);
        if (gridView != null) gridView.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open && gridView != null) {
            gridView.post(new Runnable() {
                @Override public void run() {
                    gridView.requestFocus();
                    gridView.setSelection(0);
                }
            });
        }
    }

    private void recordLaunched(String pkg, String label) {
        if (pkg == null || "br.renan.hy320home".equals(pkg)) return;
        SharedPreferences prefs = getSharedPreferences("hy320home", MODE_PRIVATE);
        String old = prefs.getString("recent_apps", "");
        StringBuilder sb = new StringBuilder(pkg + "\t" + label);
        for (String item : old.split("\n")) {
            if (item.length() > 0 && !item.startsWith(pkg + "\t"))
                sb.append("\n").append(item);
        }
        String[] lines = sb.toString().split("\n");
        StringBuilder trimmed = new StringBuilder();
        for (int i = 0; i < lines.length && i < 8; i++) {
            if (i > 0) trimmed.append("\n");
            trimmed.append(lines[i]);
        }
        prefs.edit().putString("recent_apps", trimmed.toString()).apply();
    }

    private void setRecentsOpen(boolean open) {
        recentsOpen = open;
        int mainVis = open ? View.GONE : View.VISIBLE;
        if (headerView != null) headerView.setVisibility(mainVis);
        if (spacerView != null) spacerView.setVisibility(mainVis);
        if (focusLabel != null) focusLabel.setVisibility(mainVis);
        if (dockView != null) dockView.setVisibility(mainVis);
        if (allLabel != null) allLabel.setVisibility(mainVis);
        if (appsTitle != null) appsTitle.setVisibility(View.GONE);
        if (gridView != null) gridView.setVisibility(View.GONE);
        if (open) appsOpen = false;
        if (recentsView != null)
            recentsView.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) rebuildRecents();
    }

    private void rebuildRecents() {
        recentsList.removeAllViews();
        String saved = getSharedPreferences("hy320home", MODE_PRIVATE)
                .getString("recent_apps", "");
        List<String[]> items = new ArrayList<String[]>();
        for (String line : saved.split("\n")) {
            String[] parts = line.split("\t", 2);
            if (parts.length == 2) items.add(parts);
        }
        // Apps usados recentemente (UsageStats, liberado via ADB).
        try {
            UsageStatsManager usm = (UsageStatsManager)
                    getSystemService(USAGE_STATS_SERVICE);
            long end = System.currentTimeMillis();
            UsageEvents events = usm.queryEvents(end - 86400000L, end);
            UsageEvents.Event event = new UsageEvents.Event();
            List<String> seen = new ArrayList<String>();
            while (events.hasNextEvent()) {
                events.getNextEvent(event);
                if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                    String pkg = event.getPackageName();
                    if (pkg != null) { seen.remove(pkg); seen.add(0, pkg); }
                }
            }
            for (String pkg : seen) {
                if ("br.renan.hy320home".equals(pkg)
                        || pkg.startsWith("com.android.systemui")
                        || pkg.startsWith("com.htc.htclauncher")) continue;
                boolean known = false;
                for (String[] it : items) if (it[0].equals(pkg)) known = true;
                if (known) continue;
                try {
                    String label = getPackageManager().getApplicationLabel(
                            getPackageManager().getApplicationInfo(pkg, 0)).toString();
                    items.add(new String[]{pkg, label});
                } catch (Exception ignored) { }
                if (items.size() >= 8) break;
            }
        } catch (Exception ignored) { }
        // Apps de midia ativos entram mesmo se nao foram abertos daqui.
        try {
            MediaSessionManager manager = (MediaSessionManager)
                    getSystemService(MEDIA_SESSION_SERVICE);
            for (MediaController c : manager.getActiveSessions(
                    new ComponentName(this, MediaListenerService.class))) {
                String pkg = c.getPackageName();
                boolean known = false;
                for (String[] it : items) if (it[0].equals(pkg)) known = true;
                if (!known && pkg != null
                        && !"br.renan.hy320home".equals(pkg)) {
                    String label = pkg;
                    try {
                        label = getPackageManager().getApplicationLabel(
                                getPackageManager().getApplicationInfo(pkg, 0)).toString();
                    } catch (Exception ignored) { }
                    items.add(new String[]{pkg, label});
                }
            }
        } catch (Exception ignored) { }
        if (items.isEmpty()) {
            recentsList.addView(UiFactory.text(this,
                    "Nenhum app em segundo plano.", 18,
                    Color.rgb(220, 210, 210), false));
            return;
        }
        View first = null;
        for (final String[] item : items) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setFocusable(true); row.setClickable(true);
            row.setBackground(UiFactory.focusBackground(this, 18));
            row.setPadding(UiFactory.dp(this, 18), UiFactory.dp(this, 14),
                    UiFactory.dp(this, 18), UiFactory.dp(this, 14));
            ImageView icon = new ImageView(this);
            Drawable d = ShortcutActions.iconFor(this, item[0]);
            if (d != null) icon.setImageDrawable(d);
            icon.setBackground(rounded(Color.argb(230, 255, 255, 255), 12, 0));
            icon.setClipToOutline(true);
            icon.setPadding(UiFactory.dp(this, 5), UiFactory.dp(this, 5),
                    UiFactory.dp(this, 5), UiFactory.dp(this, 5));
            int sz = UiFactory.dp(this, 46);
            row.addView(icon, new LinearLayout.LayoutParams(sz, sz));
            TextView name = UiFactory.text(this, item[1], 19, Color.WHITE, true);
            name.setPadding(UiFactory.dp(this, 16), 0, 0, 0);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = UiFactory.text(this, "segurar OK fecha", 14,
                    Color.rgb(220, 210, 210), false);
            row.addView(close);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = UiFactory.dp(this, 10);
            row.setLayoutParams(rp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (!ShortcutActions.openPackage(MainActivity.this, item[0]))
                        toast("Nao consegui abrir " + item[1]);
                } });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    closeApp(item[0], item[1]);
                    return true;
                } });
            recentsList.addView(row);
            if (first == null) first = row;
        }
        final View focus = first;
        if (focus != null) focus.post(new Runnable() {
            @Override public void run() { focus.requestFocus(); } });
    }

    private void closeApp(String pkg, String label) {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            am.killBackgroundProcesses(pkg);
        } catch (Exception ignored) { }
        SharedPreferences prefs = getSharedPreferences("hy320home", MODE_PRIVATE);
        StringBuilder sb = new StringBuilder();
        for (String line : prefs.getString("recent_apps", "").split("\n")) {
            if (line.length() > 0 && !line.startsWith(pkg + "\t")) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(line);
            }
        }
        prefs.edit().putString("recent_apps", sb.toString()).apply();
        toast(label + " fechado");
        rebuildRecents();
    }

    private void maybeAutoOpenHdmi() {
        try {
            int bootCount = Settings.Global.getInt(getContentResolver(),
                    Settings.Global.BOOT_COUNT, -1);
            if (bootCount < 0) return;
            SharedPreferences prefs = getSharedPreferences("hy320home", MODE_PRIVATE);
            int last = prefs.getInt("last_boot_count", -1);
            prefs.edit().putInt("last_boot_count", bootCount).apply();
            if (last != -1 && last != bootCount) {
                handler.postDelayed(new Runnable() {
                    @Override public void run() {
                        ShortcutActions.openInputs(MainActivity.this);
                    }
                }, 900L);
            }
        } catch (Exception ignored) { }
    }

    private GradientDrawable rounded(int color, int cornerDp, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(UiFactory.dp(this, cornerDp));
        if (strokeColor != 0) d.setStroke(UiFactory.dp(this, 1), strokeColor);
        return d;
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(16, 55, 130), Color.rgb(10, 30, 85), Color.rgb(4, 12, 38)});
        GradientDrawable glow = new GradientDrawable();
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glow.setGradientRadius(UiFactory.dp(this, 520));
        glow.setGradientCenter(0.19f, 0.21f);
        glow.setColors(new int[]{Color.argb(70, 60, 140, 255),
                Color.argb(0, 60, 140, 255)});
        root.setBackground(new LayerDrawable(new Drawable[]{bg, glow}));
        root.setPadding(UiFactory.dp(this, 36), UiFactory.dp(this, 36),
                UiFactory.dp(this, 36), UiFactory.dp(this, 18));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.TOP);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        greetingView = UiFactory.text(this, "", 13, Color.rgb(235, 220, 220), true);
        clockView = UiFactory.text(this, "--:--", 84, Color.WHITE, false);
        try { clockView.setTypeface(Typeface.createFromAsset(getAssets(), "fonts/Montserrat-Light.ttf")); } catch (Exception ignored) { }
        clockView.setLetterSpacing(0.02f);
        dateView = UiFactory.text(this, "", 18, Color.rgb(225, 215, 215), false);
        dateView.setPadding(UiFactory.dp(this, 4), UiFactory.dp(this, 2), 0, 0);
        LinearLayout clockRow = new LinearLayout(this);
        clockRow.setOrientation(LinearLayout.VERTICAL);
        clockRow.setGravity(Gravity.LEFT);
        clockRow.addView(clockView); clockRow.addView(dateView);
        greetingView.setLetterSpacing(0.18f);
        dateView.setLetterSpacing(0.04f);
        weatherView = UiFactory.text(this, "", 16, Color.WHITE, true);
        weatherView.setPadding(UiFactory.dp(this, 4), UiFactory.dp(this, 14), 0, 0);
        musicView = UiFactory.text(this, "", 15, Color.rgb(235, 225, 225), false);
        musicView.setPadding(UiFactory.dp(this, 4), UiFactory.dp(this, 10), 0, 0);
        musicView.setVisibility(View.GONE);
        left.addView(greetingView); left.addView(clockRow);
        backgroundView = UiFactory.text(this, "", 14,
                Color.rgb(220, 210, 210), false);
        backgroundView.setPadding(UiFactory.dp(this, 4), UiFactory.dp(this, 8), 0, 0);
        backgroundView.setVisibility(View.GONE);
        left.addView(weatherView); left.addView(musicView);
        left.addView(backgroundView);
        header.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.addView(pill("Entradas", new Runnable() { @Override public void run() {
            if (!ShortcutActions.openInputs(MainActivity.this)) toast("Entradas indisponível"); } }));
        pills.addView(pill("Wi-Fi", new Runnable() { @Override public void run() {
            if (!ShortcutActions.openWifi(MainActivity.this)) toast("Wi-Fi indisponível"); } }));
        pills.addView(pill("Configurações", new Runnable() { @Override public void run() {
            if (!ShortcutActions.openSettings(MainActivity.this)) toast("Configurações indisponível"); } }));
        header.addView(pills);
        headerView = header;
        root.addView(header);

        View spacer = new View(this);
        spacerView = spacer;
        root.addView(spacer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        focusLabel = UiFactory.text(this, "Seu stick", 20, Color.WHITE, true);
        focusLabel.setGravity(Gravity.LEFT);
        root.addView(focusLabel);

        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setBackground(rounded(Color.argb(245, 8, 20, 55), 26, Color.argb(70, 255, 255, 255)));
        dock.setPadding(UiFactory.dp(this, 12), UiFactory.dp(this, 12),
                UiFactory.dp(this, 12), UiFactory.dp(this, 12));
        LinearLayout.LayoutParams dockParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dockParams.topMargin = UiFactory.dp(this, 10);

        dockFirst = dockTile("Seu stick", "HDMI", Color.rgb(20, 95, 210),
                ownIcon("ic_hdmi"),
                new Runnable() { @Override public void run() {
                    if (!ShortcutActions.openInputs(MainActivity.this)) toast("HDMI indisponível"); } });
        dock.addView(dockFirst);
        dock.addView(dockTile("YouTube", "YouTube", Color.rgb(220, 20, 35),
                ShortcutActions.iconFor(this, "com.google.android.youtube.tv"),
                new Runnable() { @Override public void run() {
                    recordLaunched("com.google.android.youtube.tv", "YouTube");
                    if (!ShortcutActions.openPackage(MainActivity.this,
                            "com.google.android.youtube.tv")) toast("YouTube indisponível"); } }));
        dock.addView(dockTile("Play Store", "Play", Color.rgb(0, 145, 105),
                ShortcutActions.iconFor(this, "com.android.vending"),
                new Runnable() { @Override public void run() {
                    recordLaunched("com.android.vending", "Play Store");
                    if (!ShortcutActions.openPlayStore(MainActivity.this)) toast("Play Store indisponível"); } }));
        dock.addView(dockTile("Projeção", "Projeção", Color.rgb(225, 105, 25),
                ownIcon("ic_projection"),
                new Runnable() { @Override public void run() {
                    if (!ShortcutActions.openProjection(MainActivity.this)) toast("Projeção indisponível"); } }));
        dock.addView(dockTile("Configurações", "Config", Color.rgb(55, 75, 110),
                ShortcutActions.iconFor(this, "com.android.tv.settings"),
                new Runnable() { @Override public void run() {
                    if (!ShortcutActions.openSettings(MainActivity.this)) toast("Configurações indisponível"); } }));
        dockView = dock;
        root.addView(dock, dockParams);

        allLabel = UiFactory.text(this, "TODOS OS APPS  ↓", 13,
                Color.rgb(230, 220, 220), true);
        allLabel.setId(View.generateViewId());
        allLabel.setFocusable(true); allLabel.setClickable(true);
        allLabel.setPadding(UiFactory.dp(this, 12), UiFactory.dp(this, 14),
                UiFactory.dp(this, 12), UiFactory.dp(this, 10));
        allLabel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                setAppsOpen(true);
            } });
        root.addView(allLabel);
        for (int i = 0; i < dock.getChildCount(); i++)
            dock.getChildAt(i).setNextFocusDownId(allLabel.getId());

        appsTitle = UiFactory.text(this, "Todos os apps", 32, Color.WHITE, true);
        appsTitle.setVisibility(View.GONE);
        appsTitle.setPadding(0, 0, 0, UiFactory.dp(this, 16));
        root.addView(appsTitle);
        gridView = new GridView(this);
        gridView.setVisibility(View.GONE);
        int widthDp = getResources().getDisplayMetrics().widthPixels
                / Math.max(1, Math.round(getResources().getDisplayMetrics().density));
        gridView.setNumColumns(5);
        gridView.setHorizontalSpacing(UiFactory.dp(this, 12));
        gridView.setVerticalSpacing(UiFactory.dp(this, 12));
        gridView.setSelector(android.R.color.transparent);
        adapter = new AppAdapter();
        gridView.setAdapter(adapter);
        gridView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                AppEntry app = adapter.apps.get(pos);
                recordLaunched(app.packageName, app.label);
                try {
                    Intent launch = new Intent();
                    launch.setComponent(app.component);
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                } catch (Exception e) { toast("Não consegui abrir " + app.label); }
            }
        });
        gridView.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos >= 0 && pos < adapter.apps.size())
                    focusLabel.setText(adapter.apps.get(pos).label);
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        root.addView(gridView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout recents = new LinearLayout(this);
        recents.setOrientation(LinearLayout.VERTICAL);
        recents.setVisibility(View.GONE);
        TextView recentsTitle = UiFactory.text(this,
                "Apps em segundo plano", 28, Color.WHITE, true);
        recents.addView(recentsTitle);
        TextView recentsHint = UiFactory.text(this,
                "OK abre  \u00b7  segurar OK fecha o app  \u00b7  Voltar sai",
                15, Color.rgb(220, 210, 210), false);
        recentsHint.setPadding(0, UiFactory.dp(this, 6), 0, UiFactory.dp(this, 18));
        recents.addView(recentsHint);
        recentsList = new LinearLayout(this);
        recentsList.setOrientation(LinearLayout.VERTICAL);
        recents.addView(recentsList);
        recentsView = recents;
        root.addView(recents, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private TextView pill(String label, final Runnable action) {
        TextView b = UiFactory.text(this, label, 14, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setFocusable(true); b.setClickable(true);
        b.setBackground(UiFactory.focusBackground(this, 24));
        b.setPadding(UiFactory.dp(this, 18), UiFactory.dp(this, 10),
                UiFactory.dp(this, 18), UiFactory.dp(this, 10));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = UiFactory.dp(this, 10);
        b.setLayoutParams(p);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); } });
        b.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean has) {
                if (has) focusLabel.setText(((TextView) v).getText()); } });
        return b;
    }

    private Drawable ownIcon(String name) {
        int id = getResources().getIdentifier(name, "drawable", getPackageName());
        return id == 0 ? null : getDrawable(id);
    }

    private View dockTile(final String label, String glyph, int color,
                          Drawable icon, final Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true); tile.setClickable(true);
        GradientDrawable banner = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{alpha(color, 120), alpha(darken(color), 120)});
        banner.setStroke(UiFactory.dp(this, 1), Color.argb(90, 255, 255, 255));
        banner.setCornerRadius(UiFactory.dp(this, 15));
        GradientDrawable bannerFocused = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{alpha(color, 185), alpha(darken(color), 185)});
        bannerFocused.setCornerRadius(UiFactory.dp(this, 15));
        bannerFocused.setStroke(UiFactory.dp(this, 3), Color.WHITE);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, bannerFocused);
        states.addState(new int[]{}, banner);
        tile.setBackground(states);
        tile.setPadding(UiFactory.dp(this, 10), UiFactory.dp(this, 8),
                UiFactory.dp(this, 10), UiFactory.dp(this, 8));
        if (icon != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(icon);
            iv.setBackground(rounded(Color.argb(230, 255, 255, 255), 12, 0));
            iv.setClipToOutline(true);
            iv.setPadding(UiFactory.dp(this, 5), UiFactory.dp(this, 5),
                    UiFactory.dp(this, 5), UiFactory.dp(this, 5));
            int sz = UiFactory.dp(this, 42);
            tile.addView(iv, new LinearLayout.LayoutParams(sz, sz));
        }
        TextView name = UiFactory.text(this, glyph, 16, Color.WHITE, true);
        name.setSingleLine(true);
        name.setPadding(UiFactory.dp(this, 8), 0, 0, 0);
        tile.addView(name);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                UiFactory.dp(this, 78), 1f);
        p.leftMargin = UiFactory.dp(this, 6); p.rightMargin = UiFactory.dp(this, 6);
        tile.setLayoutParams(p);
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); } });
        tile.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean has) {
                if (has) focusLabel.setText(label);
            } });
        return tile;
    }

    private int darken(int color) {
        return Color.rgb((int) (Color.red(color) * 0.55f),
                (int) (Color.green(color) * 0.55f),
                (int) (Color.blue(color) * 0.55f));
    }

    private void refreshApps(boolean force) {
        List<AppEntry> loaded = AppRepository.load(this, true);
        List<AppEntry> apps = new ArrayList<AppEntry>();
        for (AppEntry app : loaded) {
            if (!"com.google.android.youtube.tv".equals(app.packageName)
                    && !"com.android.vending".equals(app.packageName)
                    && !"br.renan.hy320home".equals(app.packageName)) apps.add(app);
        }
        String sig = AppRepository.signature(apps);
        if (force || !sig.equals(lastSignature)) {
            lastSignature = sig;
            adapter.apps = apps;
            adapter.notifyDataSetChanged();
        }
    }

    private int alpha(int color, int a) {
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    private void maybeFetchWeather() {
        long now = System.currentTimeMillis();
        SharedPreferences prefs = getSharedPreferences("hy320home", MODE_PRIVATE);
        String cached = prefs.getString("weather_text_v2", "");
        if (cached.length() > 0 && weatherView.getText().length() == 0)
            weatherView.setText(cached);
        if (now - lastWeatherFetch < 3600000L && cached.length() > 0) return;
        lastWeatherFetch = now;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    URL url = new URL("https://api.open-meteo.com/v1/forecast"
                            + "?latitude=0&longitude=0"
                            + "&current=temperature_2m,weather_code,is_day"
                            + "&timezone=America%2FSao_Paulo");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(8000); conn.setReadTimeout(8000);
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder(); String line;
                    while ((line = reader.readLine()) != null) sb.append(line);
                    reader.close();
                    String json = sb.toString();
                    int currentAt = json.indexOf("\"current\":{");
                    if (currentAt >= 0) json = json.substring(currentAt);
                    double temp = parseDouble(json, "\"temperature_2m\":");
                    int code = (int) parseDouble(json, "\"weather_code\":");
                    int isDay = (int) parseDouble(json, "\"is_day\":");
                    final String text = weatherIcon(code, isDay) + "  "
                            + Math.round(temp) + "\u00b0  \u00b7  "
                            + weatherLabel(code) + " \u00b7 Sua cidade";
                    getSharedPreferences("hy320home", MODE_PRIVATE).edit()
                            .putString("weather_text_v2", text).apply();
                    handler.post(new Runnable() {
                        @Override public void run() { weatherView.setText(text); }
                    });
                } catch (Exception ignored) { }
            }
        }).start();
    }

    private double parseDouble(String json, String key) {
        int i = json.indexOf(key);
        if (i < 0) return 0;
        int start = i + key.length(); int end = start;
        while (end < json.length()
                && "-0123456789.".indexOf(json.charAt(end)) >= 0) end++;
        try { return Double.parseDouble(json.substring(start, end)); }
        catch (Exception e) { return 0; }
    }

    private String weatherIcon(int code, int isDay) {
        if (code >= 95) return "\u26a1";
        if (code >= 71 && code <= 77) return "\u2744";
        if (code >= 51) return "\u2602";
        if (code >= 45) return "\u2630";
        if (code >= 1) return "\u2601";
        return isDay == 1 ? "\u2600" : "\u263e";
    }

    private String weatherLabel(int code) {
        if (code >= 95) return "tempestade";
        if (code >= 80) return "pancadas de chuva";
        if (code >= 71) return "neve";
        if (code >= 61) return "chuva";
        if (code >= 51) return "garoa";
        if (code >= 45) return "neblina";
        if (code == 3) return "nublado";
        if (code >= 1) return "parcialmente nublado";
        return "ceu limpo".replace("ceu", "c\u00e9u");
    }

    private void updateMusic() {
        String playing = null;
        List<String> background = new ArrayList<String>();
        try {
            MediaSessionManager manager = (MediaSessionManager)
                    getSystemService(MEDIA_SESSION_SERVICE);
            List<MediaController> sessions = manager.getActiveSessions(
                    new ComponentName(this, MediaListenerService.class));
            for (MediaController controller : sessions) {
                PlaybackState state = controller.getPlaybackState();
                MediaMetadata meta = controller.getMetadata();
                String pkg = controller.getPackageName();
                boolean isPlaying = state != null
                        && state.getState() == PlaybackState.STATE_PLAYING;
                if (isPlaying && meta != null && playing == null) {
                    String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
                    String artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
                    if (title != null && title.length() > 0) {
                        playing = "\u266a  " + title
                                + (artist != null && artist.length() > 0
                                        ? " \u2014 " + artist : "");
                        continue;
                    }
                }
                if (pkg != null && !"br.renan.hy320home".equals(pkg)) {
                    String label = pkg;
                    try {
                        label = getPackageManager().getApplicationLabel(
                                getPackageManager().getApplicationInfo(pkg, 0)).toString();
                    } catch (Exception ignored) { }
                    if (!background.contains(label)) background.add(label);
                }
            }
        } catch (Exception ignored) { }
        if (playing != null) {
            musicView.setText(playing);
            musicView.setVisibility(View.VISIBLE);
        } else {
            musicView.setVisibility(View.GONE);
        }
        if (!background.isEmpty()) {
            StringBuilder sb = new StringBuilder("Em segundo plano: ");
            for (int i = 0; i < background.size() && i < 3; i++) {
                if (i > 0) sb.append(" \u00b7 ");
                sb.append(background.get(i));
            }
            backgroundView.setText(sb.toString());
            backgroundView.setVisibility(View.VISIBLE);
        } else {
            backgroundView.setVisibility(View.GONE);
        }
    }

    private void updateClock() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        greetingView.setText(hour < 6 ? "BOA MADRUGADA, RENAN"
                : hour < 12 ? "BOM DIA, RENAN"
                : hour < 18 ? "BOA TARDE, RENAN" : "BOA NOITE, RENAN");
        clockView.setText(new SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR"))
                .format(now.getTime()));
        String date = new SimpleDateFormat("EEEE, d 'de' MMMM",
                Locale.forLanguageTag("pt-BR")).format(now.getTime());
        dateView.setText(date);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private class AppAdapter extends BaseAdapter {
        List<AppEntry> apps = new ArrayList<AppEntry>();
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int pos) { return apps.get(pos); }
        @Override public long getItemId(int pos) { return pos; }
        @Override public View getView(int pos, View convert, ViewGroup parent) {
            LinearLayout tile;
            ImageView icon; TextView label;
            if (convert instanceof LinearLayout) {
                tile = (LinearLayout) convert;
                icon = (ImageView) tile.getChildAt(0);
                label = (TextView) tile.getChildAt(1);
            } else {
                tile = new LinearLayout(MainActivity.this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setFocusable(false); tile.setClickable(false);
                tile.setBackground(UiFactory.focusBackground(MainActivity.this, 16));
                tile.setPadding(UiFactory.dp(MainActivity.this, 10),
                        UiFactory.dp(MainActivity.this, 14),
                        UiFactory.dp(MainActivity.this, 10),
                        UiFactory.dp(MainActivity.this, 12));
                tile.setMinimumHeight(UiFactory.dp(MainActivity.this, 108));
                icon = new ImageView(MainActivity.this);
                icon.setBackground(rounded(Color.argb(230, 255, 255, 255), 14, 0));
                icon.setClipToOutline(true);
                icon.setPadding(UiFactory.dp(MainActivity.this, 7),
                        UiFactory.dp(MainActivity.this, 7),
                        UiFactory.dp(MainActivity.this, 7),
                        UiFactory.dp(MainActivity.this, 7));
                int s = UiFactory.dp(MainActivity.this, 54);
                tile.addView(icon, new LinearLayout.LayoutParams(s, s));
                label = UiFactory.text(MainActivity.this, "", 14, Color.WHITE, true);
                label.setGravity(Gravity.CENTER);
                label.setMaxLines(1);
                label.setPadding(0, UiFactory.dp(MainActivity.this, 8), 0, 0);
                tile.addView(label);
            }
            AppEntry app = apps.get(pos);
            icon.setImageDrawable(app.icon);
            label.setText(app.label);
            return tile;
        }
    }
}
