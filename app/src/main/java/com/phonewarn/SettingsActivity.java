package com.phonewarn;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.slider.Slider;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "PhoneWarnPrefs";
    private static final String KEY_HIDE_FROM_RECENTS = "hide_from_recents";
    private static final String KEY_SENSITIVITY = "sensitivity";
    private static final String KEY_WARNING_DURATION = "warning_duration";
    private static final String KEY_DEBOUNCE_TIME = "debounce_time";
    private static final String KEY_THEME_COLOR = "theme_color";

    private SwitchMaterial hideRecentsSwitch;
    private Slider sensitivitySlider;
    private Slider durationSlider;
    private Slider debounceSlider;
    private TextView durationLabel;
    private TextView debounceLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applyTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        initViews();
        loadSettings();
    }

    private void applyTheme() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String color = prefs.getString(KEY_THEME_COLOR, "blue");
        int themeId;
        switch (color) {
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
        hideRecentsSwitch = findViewById(R.id.switch_hide_background);
        sensitivitySlider = findViewById(R.id.slider_sensitivity);
        durationSlider = findViewById(R.id.slider_duration);
        debounceSlider = findViewById(R.id.slider_debounce);
        durationLabel = findViewById(R.id.text_duration_label);
        debounceLabel = findViewById(R.id.text_debounce_label);

        setupThemeButton(R.id.theme_blue, "blue");
        setupThemeButton(R.id.theme_yellow, "yellow");
        setupThemeButton(R.id.theme_pink, "pink");
        setupThemeButton(R.id.theme_green, "green");
        setupThemeButton(R.id.theme_orange, "orange");
        setupThemeButton(R.id.theme_red, "red");
        setupThemeButton(R.id.theme_teal, "teal");
        setupThemeButton(R.id.theme_purple, "purple");
        setupThemeButton(R.id.theme_ochre, "ochre");
        setupThemeButton(R.id.theme_gold, "gold");
        setupThemeButton(R.id.theme_gray, "gray");
        setupThemeButton(R.id.theme_indigo, "indigo");
        setupThemeButton(R.id.theme_crimson, "crimson");
        setupThemeButton(R.id.theme_rose, "rose");
        setupThemeButton(R.id.theme_lavender, "lavender");
        setupThemeButton(R.id.theme_cyan, "cyan");
        setupThemeButton(R.id.theme_brown, "brown");
        setupThemeButton(R.id.theme_moss, "moss");
        setupThemeButton(R.id.theme_azure, "azure");
        setupThemeButton(R.id.theme_mist, "mist");
        setupThemeButton(R.id.theme_ink, "ink");
        setupThemeButton(R.id.theme_umber, "umber");
        setupThemeButton(R.id.theme_night, "night");
    }

    private void setupThemeButton(int id, String colorName) {
        View view = findViewById(id);
        if (view != null) {
            view.setOnClickListener(v -> {
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putString(KEY_THEME_COLOR, colorName).apply();
                recreate();
            });
        }
    }

    private void loadSettings() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        
        hideRecentsSwitch.setChecked(prefs.getBoolean(KEY_HIDE_FROM_RECENTS, false));
        sensitivitySlider.setValue(prefs.getFloat(KEY_SENSITIVITY, 50.0f));
        
        float duration = prefs.getFloat(KEY_WARNING_DURATION, 0.5f);
        durationSlider.setValue(duration);
        updateDurationLabel(duration);

        float debounceTime = prefs.getFloat(KEY_DEBOUNCE_TIME, 1.0f);
        debounceSlider.setValue(debounceTime);
        updateDebounceLabel(debounceTime);

        hideRecentsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(KEY_HIDE_FROM_RECENTS, isChecked).apply();
            notifyService();
        });

        sensitivitySlider.addOnChangeListener((slider, value, fromUser) -> {
            prefs.edit().putFloat(KEY_SENSITIVITY, value).apply();
            notifyService();
        });

        durationSlider.addOnChangeListener((slider, value, fromUser) -> {
            updateDurationLabel(value);
            prefs.edit().putFloat(KEY_WARNING_DURATION, value).apply();
            notifyService();
        });

        debounceSlider.addOnChangeListener((slider, value, fromUser) -> {
            updateDebounceLabel(value);
            prefs.edit().putFloat(KEY_DEBOUNCE_TIME, value).apply();
            notifyService();
        });
    }

    private void updateDurationLabel(float seconds) {
        durationLabel.setText(String.format(Locale.getDefault(), "弹窗显示时间: %.1f秒", seconds));
    }

    private void updateDebounceLabel(float seconds) {
        debounceLabel.setText(String.format(Locale.getDefault(), "传感器消抖时间: %.1f秒", seconds));
    }

    private void notifyService() {
        if (DetectionService.isRunning()) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            Intent intent = new Intent(this, DetectionService.class);
            intent.putExtra("sensitivity", prefs.getFloat(KEY_SENSITIVITY, 50.0f));
            intent.putExtra("duration", prefs.getFloat(KEY_WARNING_DURATION, 0.5f));
            intent.putExtra("debounce", prefs.getFloat(KEY_DEBOUNCE_TIME, 1.0f));
            startService(intent);
        }
    }
}
