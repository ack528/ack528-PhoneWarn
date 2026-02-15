package com.phonewarn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DetectionService extends Service implements SensorEventListener {

    private static final String TAG = "DetectionService";
    private static final int NOTIFICATION_ID = 1;
    private static final String CHANNEL_ID = "WalkingWarnServiceChannel";
    private static final String PREFS_NAME = "PhoneWarnPrefs";
    private static final String KEY_SENSITIVITY = "sensitivity";
    private static final String KEY_WARNING_DURATION = "warning_duration";
    private static final String KEY_DEBOUNCE_TIME = "debounce_time";
    private static final String KEY_DISMISS_REMAINING = "dismiss_remaining";
    private static final String KEY_LAST_DISMISS_DATE = "last_dismiss_date";
    
    private static boolean isRunning = false;
    
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor stepDetector;
    private PowerManager.WakeLock wakeLock;
    
    private static final int WINDOW_SIZE = 15;
    private float movementThreshold = 1.5f;
    private float[] accelerationBuffer = new float[WINDOW_SIZE];
    private int bufferIndex = 0;
    
    private boolean isShaking = false;
    private long lastStepTime = 0;
    private static final long STEP_TIMEOUT = 2500;
    
    private long debounceTimeMs = 1000;
    private long lastDetectionStartTime = 0;
    private long warningDurationMs = 500; 
    private long lastWarningShownTime = 0;
    private boolean isWarningVisible = false;
    private long suppressWarningUntil = 0;
    
    private View warningOverlay;
    private WindowManager windowManager;
    private Handler checkHandler;
    private static final long CHECK_INTERVAL = 200;

    @Override
    public void onCreate() {
        super.onCreate();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        updateThreshold(prefs.getFloat(KEY_SENSITIVITY, 50.0f));
        warningDurationMs = (long) (prefs.getFloat(KEY_WARNING_DURATION, 0.5f) * 1000);
        debounceTimeMs = (long) (prefs.getFloat(KEY_DEBOUNCE_TIME, 1.0f) * 1000);
        
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
            }
            stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            if (stepDetector != null) {
                sensorManager.registerListener(this, stepDetector, SensorManager.SENSOR_DELAY_NORMAL);
            }
        }

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PhoneWarn:SensorWakeLock");
            if (!wakeLock.isHeld()) wakeLock.acquire();
        }
        
        createNotificationChannel();
        startServiceForeground();
        
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        checkHandler = new Handler(Looper.getMainLooper());
        checkHandler.postDelayed(checkRunnable, CHECK_INTERVAL);
        
        isRunning = true;
    }

    private void startServiceForeground() {
        Notification notification = createNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } catch (Exception e) {
                startForeground(NOTIFICATION_ID, notification);
            }
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (intent.hasExtra("sensitivity")) updateThreshold(intent.getFloatExtra("sensitivity", 50.0f));
            if (intent.hasExtra("duration")) warningDurationMs = (long) (intent.getFloatExtra("duration", 0.5f) * 1000);
            if (intent.hasExtra("debounce")) debounceTimeMs = (long) (intent.getFloatExtra("debounce", 1.0f) * 1000);
        }
        return START_STICKY;
    }

    private void updateThreshold(float sensitivity) {
        movementThreshold = 0.2f + (100.0f - sensitivity) / 100.0f * 1.8f;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        if (checkHandler != null) checkHandler.removeCallbacks(checkRunnable);
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        removeWarningOverlay();
        isRunning = false;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "走路提醒服务", NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null, null);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);
        
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("走路提醒")
                .setContentText("正在实时监测您的走路行为")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pendingIntent)
                .build();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            float acceleration = (float) Math.sqrt(x * x + y * y + z * z);
            accelerationBuffer[bufferIndex] = acceleration;
            bufferIndex = (bufferIndex + 1) % WINDOW_SIZE;
            float avg = 0;
            for (float v : accelerationBuffer) avg += v;
            avg /= WINDOW_SIZE;
            float var = 0;
            for (float v : accelerationBuffer) var += Math.pow(v - avg, 2);
            var /= WINDOW_SIZE;
            isShaking = Math.sqrt(var) > movementThreshold;
        } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            lastStepTime = System.currentTimeMillis();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private final Runnable checkRunnable = new Runnable() {
        @Override
        public void run() {
            try {
                checkUserBehavior();
            } catch (Exception e) {
                Log.e(TAG, "Error: " + e.getMessage());
            }
            checkHandler.postDelayed(this, CHECK_INTERVAL);
        }
    };

    private void checkUserBehavior() {
        long currentTime = System.currentTimeMillis();
        boolean isWalking = (currentTime - lastStepTime) < STEP_TIMEOUT;
        
        if (isWalking && isShaking) {
            if (lastDetectionStartTime == 0) lastDetectionStartTime = currentTime;
            if (currentTime - lastDetectionStartTime >= debounceTimeMs) {
                if (currentTime > suppressWarningUntil) {
                    showWarningOverlay();
                    lastWarningShownTime = currentTime;
                } else {
                    removeWarningOverlay();
                }
            }
        } else {
            lastDetectionStartTime = 0;
            if (!isWarningVisible || (currentTime - lastWarningShownTime >= warningDurationMs)) {
                removeWarningOverlay();
            }
        }
    }

    private void showWarningOverlay() {
        if (warningOverlay == null && windowManager != null) {
            try {
                Context themedContext = new ContextThemeWrapper(this, R.style.Theme_PhoneWarn);
                LayoutInflater inflater = LayoutInflater.from(themedContext);
                warningOverlay = inflater.inflate(R.layout.warning_overlay, null);
                
                // 设置全屏沉浸式标志
                int uiOptions = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
                warningOverlay.setSystemUiVisibility(uiOptions);

                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                String lastDate = prefs.getString(KEY_LAST_DISMISS_DATE, "");
                int remaining = prefs.getInt(KEY_DISMISS_REMAINING, 10);
                
                if (!today.equals(lastDate)) {
                    remaining = 10;
                    prefs.edit().putString(KEY_LAST_DISMISS_DATE, today).putInt(KEY_DISMISS_REMAINING, 10).apply();
                }
                
                Button btnDismiss = warningOverlay.findViewById(R.id.btn_dismiss_30s);
                if (btnDismiss != null) {
                    if (remaining > 0) {
                        btnDismiss.setVisibility(View.VISIBLE);
                        btnDismiss.setText(String.format(Locale.getDefault(), "30秒内不再提示 (余%d次)", remaining));
                        btnDismiss.setOnClickListener(v -> {
                            SharedPreferences p = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                            int currentRemaining = p.getInt(KEY_DISMISS_REMAINING, 10);
                            if (currentRemaining > 0) {
                                p.edit().putInt(KEY_DISMISS_REMAINING, currentRemaining - 1).apply();
                                suppressWarningUntil = System.currentTimeMillis() + 30000;
                                removeWarningOverlay();
                            }
                        });
                    } else {
                        btnDismiss.setVisibility(View.GONE);
                    }
                }

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                                WindowManager.LayoutParams.TYPE_PHONE,
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                                | WindowManager.LayoutParams.FLAG_FULLSCREEN
                                | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                        android.graphics.PixelFormat.TRANSLUCENT
                );

                // 允许内容扩展到刘海区域
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                }

                windowManager.addView(warningOverlay, params);
                isWarningVisible = true;
            } catch (Exception e) {
                Log.e(TAG, "Error: " + e.getMessage());
                warningOverlay = null;
            }
        }
    }

    private void removeWarningOverlay() {
        if (warningOverlay != null && windowManager != null) {
            try {
                windowManager.removeView(warningOverlay);
            } catch (Exception e) {
                Log.e(TAG, "Error removing overlay: " + e.getMessage());
            } finally {
                warningOverlay = null;
                isWarningVisible = false;
            }
        }
    }

    public static boolean isRunning() { return isRunning; }
}
