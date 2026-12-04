package com.example.trackpoint;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.util.Log;

public class TrackPointApplication extends Application {

    private static final String TAG = "TrackPointApp";
    public static final String CHANNEL_ID = "trackpoint_default_channel";
    public static final String CHANNEL_NAME = "TrackPoint Notifications";
    public static final String CHANNEL_DESC = "General alerts, updates, and system notifications for TrackPoint";

    @Override
    public void onCreate() {
        super.onCreate();
        S3Config.init(this);
        Log.i("ApiConfigDebug", "TrackPoint Application started. Active API_BASE_URL: " + S3Config.API_BASE_URL + " | RENDER_API_BASE_URL: " + S3Config.RENDER_API_BASE_URL);
        Log.i(TAG, "TrackPoint Application started. Initializing Firebase Cloud Messaging...");
        createNotificationChannel();
        FcmManager.initializeFcmToken(this);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{0, 250, 250, 250});
            channel.enableLights(true);

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
                Log.i(TAG, "Notification Channel '" + CHANNEL_ID + "' created successfully.");
            }
        }
    }
}
