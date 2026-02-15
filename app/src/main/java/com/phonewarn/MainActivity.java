package com.phonewarn;

import android.Manifest;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "PhoneWarnPrefs";
    private static final String KEY_SENSITIVITY = "sensitivity";
    private static final String KEY_WARNING_DURATION = "warning_duration";
    private static final String KEY_DEBOUNCE_TIME = "debounce_time";
    private static final String KEY_CONFIRMED_BACKGROUND = "confirmed_background_popup";
    private static final String KEY_HIDE_FROM_RECENTS = "hide_from_recents";
    private static final String KEY_THEME_COLOR = "theme_color";
    private static final String KEY_DISMISS_REMAINING = "dismiss_remaining";
    private static final String KEY_LAST_DISMISS_DATE = "last_dismiss_date";
    
    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final int OVERLAY_PERMISSION_REQUEST_CODE = 101;
    
    private Button controlButton;
    private TextView statusMessage;
    private View statusIndicator;
    private TextView dismissCountMessage;
    private Button settingsButton;
    private CardView cardPermissions;
    private String currentTheme;

    // Permission guide views
    private LinearLayout guideOverlay, guideSensor, guideBattery, guideBackgroundPopup;
    private ImageView iconOverlay, iconSensor, iconBattery, iconBackgroundPopup;
    private TextView btnFixOverlay, btnFixSensor, btnFixBattery, btnFixBackgroundPopup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applyTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initViews();
        setupListeners();
        updateUI();
    }

    private void applyTheme() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        currentTheme = prefs.getString(KEY_THEME_COLOR, "blue");
        int themeId;
        switch (currentTheme) {
            case "blue": themeId = R.style.Theme_PhoneWarn_Blue; break;
            case "yellow": themeId = R.style.Theme_PhoneWarn_Yellow; break;
            case "pink": themeId = R.style.Theme_PhoneWarn_Pink; break;
            case "green": themeId = R.style.Theme_PhoneWarn_Green; break;
            case "orange": themeId = R.style.Theme_PhoneWarn_Orange; break;
            case "red": themeId = R.style.Theme_PhoneWarn_Red; break;
            case "teal": themeId = R.style.Theme_PhoneWarn_Teal; break;
            case "purple": themeId = R.style.Theme_PhoneWarn_Purple; break;
            case "ochre": themeId = R.style.Theme_PhoneWarn_Ochre; break;
            case "gold": themeId = R.style.Theme_PhoneWarn_Gold; break;
            case "gray": themeId = R.style.Theme_PhoneWarn_Gray; break;
            case "indigo": themeId = R.style.Theme_PhoneWarn_Indigo; break;
            case "crimson": themeId = R.style.Theme_PhoneWarn_Crimson; break;
            case "rose": themeId = R.style.Theme_PhoneWarn_Rose; break;
            case "lavender": themeId = R.style.Theme_PhoneWarn_Lavender; break;
            case "cyan": themeId = R.style.Theme_PhoneWarn_Cyan; break;
            case "brown": themeId = R.style.Theme_PhoneWarn_Brown; break;
            case "moss": themeId = R.style.Theme_PhoneWarn_Moss; break;
            case "azure": themeId = R.style.Theme_PhoneWarn_Azure; break;
            case "mist": themeId = R.style.Theme_PhoneWarn_Mist; break;
            case "ink": themeId = R.style.Theme_PhoneWarn_Ink; break;
            case "umber": themeId = R.style.Theme_PhoneWarn_Umber; break;
            case "night": themeId = R.style.Theme_PhoneWarn_Night; break;
            default: themeId = R.style.Theme_PhoneWarn; break;
        }
        setTheme(themeId);
    }

    private void initViews() {
        controlButton = findViewById(R.id.control_button);
        statusMessage = findViewById(R.id.status_message);
        statusIndicator = findViewById(R.id.status_indicator);
        dismissCountMessage = findViewById(R.id.dismiss_count_message);
        settingsButton = findViewById(R.id.btn_settings);
        cardPermissions = findViewById(R.id.card_permissions);

        guideOverlay = findViewById(R.id.guide_overlay);
        guideSensor = findViewById(R.id.guide_sensor);
        guideBattery = findViewById(R.id.guide_battery);
        guideBackgroundPopup = findViewById(R.id.guide_background_popup);

        iconOverlay = findViewById(R.id.icon_overlay);
        iconSensor = findViewById(R.id.icon_sensor);
        iconBattery = findViewById(R.id.icon_battery);
        iconBackgroundPopup = findViewById(R.id.icon_background_popup);

        btnFixOverlay = findViewById(R.id.btn_fix_overlay);
        btnFixSensor = findViewById(R.id.btn_fix_sensor);
        btnFixBattery = findViewById(R.id.btn_fix_battery);
        btnFixBackgroundPopup = findViewById(R.id.btn_fix_background_popup);
    }

    private void setupListeners() {
        controlButton.setOnClickListener(v -> toggleService());
        settingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, SettingsActivity.class);
            startActivity(intent);
        });

        guideOverlay.setOnClickListener(v -> requestOverlayPermission());
        guideSensor.setOnClickListener(v -> requestSensorPermission());
        guideBattery.setOnClickListener(v -> requestIgnoreBatteryOptimizations());
        guideBackgroundPopup.setOnClickListener(v -> requestBackgroundPopupPermission());
    }

    @Override
    protected void onResume() {
        super.onResume();
        
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String newTheme = prefs.getString(KEY_THEME_COLOR, "blue");
        if (currentTheme != null && !currentTheme.equals(newTheme)) {
            recreate();
            return;
        }
        
        applyHideFromRecents();
        updateUI();
    }

    private void applyHideFromRecents() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean hide = prefs.getBoolean(KEY_HIDE_FROM_RECENTS, false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                List<ActivityManager.AppTask> tasks = am.getAppTasks();
                if (tasks != null && !tasks.isEmpty()) {
                    tasks.get(0).setExcludeFromRecents(hide);
                }
            }
        }
    }

    private void updateUI() {
        updatePermissionGuides();
        updateServiceStatusUI();
        updateDismissCountUI();
    }

    private void updateDismissCountUI() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastDate = prefs.getString(KEY_LAST_DISMISS_DATE, "");
        int remaining = prefs.getInt(KEY_DISMISS_REMAINING, 10);

        if (!today.equals(lastDate)) {
            remaining = 10;
            prefs.edit().putString(KEY_LAST_DISMISS_DATE, today).putInt(KEY_DISMISS_REMAINING, 10).apply();
        }

        dismissCountMessage.setText("今日剩余暂停次数：" + remaining);
        if (remaining == 0) {
            dismissCountMessage.setTextColor(ContextCompat.getColor(this, R.color.error));
        } else {
            dismissCountMessage.setTextColor(ContextCompat.getColor(this, R.color.art_blue));
        }
    }

    private void updatePermissionGuides() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        
        // 1. Overlay
        boolean hasOverlay = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            hasOverlay = Settings.canDrawOverlays(this);
        }
        updateGuideItem(hasOverlay, iconOverlay, btnFixOverlay);

        // 2. Sensor
        boolean hasSensor = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            hasSensor = ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) 
                    == PackageManager.PERMISSION_GRANTED;
        }
        updateGuideItem(hasSensor, iconSensor, btnFixSensor);

        // 3. Battery Optimization
        boolean isIgnoringBattery = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            isIgnoringBattery = pm.isIgnoringBatteryOptimizations(getPackageName());
        }
        updateGuideItem(isIgnoringBattery, iconBattery, btnFixBattery);

        // 4. Background Popup / Autostart (Manual Confirmation)
        boolean isConfirmed = prefs.getBoolean(KEY_CONFIRMED_BACKGROUND, false);
        updateGuideItem(isConfirmed, iconBackgroundPopup, btnFixBackgroundPopup);
        if (isConfirmed) {
            btnFixBackgroundPopup.setText("已确认");
        }

        // Hide card if all permissions are granted
        if (hasOverlay && hasSensor && isIgnoringBattery && isConfirmed) {
            cardPermissions.setVisibility(View.GONE);
        } else {
            cardPermissions.setVisibility(View.VISIBLE);
        }
    }

    private void updateGuideItem(boolean granted, ImageView icon, TextView btn) {
        if (granted) {
            icon.setImageResource(R.drawable.status_indicator_on);
            btn.setText("已开启");
            btn.setTextColor(ContextCompat.getColor(this, R.color.onSurfaceVariant));
            btn.setAlpha(0.5f);
        } else {
            icon.setImageResource(R.drawable.status_indicator_off);
            btn.setText("去开启 >");
            btn.setTextColor(ContextCompat.getColor(this, R.color.purple_500));
            btn.setAlpha(1.0f);
        }
    }

    private void updateServiceStatusUI() {
        boolean isRunning = DetectionService.isRunning();
        if (isRunning) {
            controlButton.setText("停止监测");
            statusMessage.setText("正在保护中...");
            statusIndicator.setBackgroundResource(R.drawable.status_indicator_on);
        } else {
            controlButton.setText("启动监测");
            statusMessage.setText("未启动监测");
            statusIndicator.setBackgroundResource(R.drawable.status_indicator_off);
        }
    }

    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST_CODE);
            }
        }
    }

    private void requestSensorPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, 
                        new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, PERMISSION_REQUEST_CODE);
            }
        }
    }

    private void requestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                startActivity(intent);
            }
        }
    }

    private void requestBackgroundPopupPermission() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isConfirmed = prefs.getBoolean(KEY_CONFIRMED_BACKGROUND, false);

        if (!isConfirmed) {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            Toast.makeText(this, "请在「权限管理」中开启「自启动」和「后台弹出界面」\n开启后再次点击此项确认", Toast.LENGTH_LONG).show();
            prefs.edit().putBoolean(KEY_CONFIRMED_BACKGROUND, true).apply();
        } else {
            prefs.edit().putBoolean(KEY_CONFIRMED_BACKGROUND, false).apply();
            updateUI();
        }
    }

    private void toggleService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "请先开启悬浮窗权限", Toast.LENGTH_LONG).show();
            requestOverlayPermission();
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Intent serviceIntent = new Intent(this, DetectionService.class);
        serviceIntent.putExtra("sensitivity", prefs.getFloat(KEY_SENSITIVITY, 50.0f));
        serviceIntent.putExtra("duration", prefs.getFloat(KEY_WARNING_DURATION, 0.5f));
        serviceIntent.putExtra("debounce", prefs.getFloat(KEY_DEBOUNCE_TIME, 1.0f));
        
        if (DetectionService.isRunning()) {
            stopService(serviceIntent);
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
        }
        controlButton.postDelayed(this::updateServiceStatusUI, 200);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        updateUI();
    }
}
