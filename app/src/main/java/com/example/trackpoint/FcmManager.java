package com.example.trackpoint;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import com.example.trackpoint.network.ApiClient;
import com.example.trackpoint.network.TokenManager;
import com.example.trackpoint.network.TrackPointApiService;
import com.example.trackpoint.network.dto.FcmTokenRequestDto;
import com.example.trackpoint.network.dto.GenericResponseDto;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.firebase.messaging.FirebaseMessaging;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FcmManager {

    private static final String TAG = "FcmManager";
    private static final String PREF_NAME = "FcmPrefs";
    private static final String KEY_FCM_TOKEN = "fcm_token";
    private static final String KEY_TOKEN_TIMESTAMP = "fcm_token_timestamp";

    /**
     * Automatically retrieves and verifies the FCM registration token at application launch.
     * Does not require user authentication.
     */
    public static void initializeFcmToken(Context context) {
        if (context == null) return;

        Context appContext = context.getApplicationContext();

        // 1. Verify Google Play Services availability gracefully
        GoogleApiAvailability apiAvailability = GoogleApiAvailability.getInstance();
        int resultCode = apiAvailability.isGooglePlayServicesAvailable(appContext);
        if (resultCode != ConnectionResult.SUCCESS) {
            Log.w(TAG, "Google Play Services unavailable. Result code: " + resultCode);
            if (apiAvailability.isUserResolvableError(resultCode)) {
                Log.w(TAG, "Google Play Services issue is resolvable by user.");
            }
        }

        // 2. Retrieve FCM registration token
        try {
            FirebaseMessaging.getInstance().getToken()
                    .addOnCompleteListener(task -> {
                        if (!task.isSuccessful()) {
                            Exception e = task.getException();
                            Log.e(TAG, "FCM Token retrieval failed: " + (e != null ? e.getMessage() : "Unknown error"), e);
                            return;
                        }

                        String token = task.getResult();
                        if (token != null && !token.trim().isEmpty()) {
                            saveTokenLocally(appContext, token);
                            Log.i(TAG, "FCM Token generated and verified successfully.");

                            if (BuildConfig.DEBUG) {
                                Log.d(TAG, "--------------------------------------------------");
                                Log.d(TAG, "[DEBUG ONLY] FCM REGISTRATION TOKEN:");
                                Log.d(TAG, token);
                                Log.d(TAG, "--------------------------------------------------");
                            }

                            // If user is already logged in, sync token with Node.js backend
                            if (TokenManager.getInstance(appContext).isLoggedIn()) {
                                registerTokenWithBackend(appContext);
                            }
                        } else {
                            Log.w(TAG, "Retrieved FCM Token was null or empty.");
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Firebase initialization error: " + e.getMessage(), e);
        }
    }

    /**
     * Registers the FCM token with the backend Node.js server using the authenticated user's JWT.
     */
    public static void registerTokenWithBackend(Context context) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();

        TokenManager tokenManager = TokenManager.getInstance(appContext);
        if (!tokenManager.isLoggedIn()) {
            Log.d(TAG, "User not logged in. Skipping FCM token backend registration.");
            return;
        }

        String token = getCachedToken(appContext);
        if (token == null || token.trim().isEmpty()) {
            try {
                FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().trim().isEmpty()) {
                        String fetchedToken = task.getResult();
                        saveTokenLocally(appContext, fetchedToken);
                        sendTokenToApi(appContext, fetchedToken);
                    } else {
                        Log.w(TAG, "FCM token is unavailable for backend registration.");
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error fetching FCM token: " + e.getMessage(), e);
            }
        } else {
            sendTokenToApi(appContext, token);
        }
    }

    private static void sendTokenToApi(Context context, String token) {
        String deviceInfo = Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ")";
        FcmTokenRequestDto request = new FcmTokenRequestDto(token, deviceInfo);

        TrackPointApiService apiService = ApiClient.getApiService(context);
        apiService.registerFcmToken(request).enqueue(new Callback<GenericResponseDto>() {
            @Override
            public void onResponse(Call<GenericResponseDto> call, Response<GenericResponseDto> response) {
                String masked = token.length() > 10 ? token.substring(0, 10) + "..." : token;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Log.i(TAG, "FCM token (" + masked + ") registered with Neon database via Node.js backend.");
                } else {
                    Log.w(TAG, "Backend FCM token registration failed (HTTP " + response.code() + "). Will retry on next launch/login.");
                }
            }

            @Override
            public void onFailure(Call<GenericResponseDto> call, Throwable t) {
                Log.e(TAG, "Network error registering FCM token with backend: " + t.getMessage());
            }
        });
    }

    /**
     * Unregisters the FCM token from the backend when user logs out.
     */
    public static void unregisterTokenFromBackend(Context context, Runnable onComplete) {
        if (context == null) {
            if (onComplete != null) onComplete.run();
            return;
        }
        Context appContext = context.getApplicationContext();
        String token = getCachedToken(appContext);

        if (token == null || token.trim().isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        FcmTokenRequestDto request = new FcmTokenRequestDto(token, "");
        TrackPointApiService apiService = ApiClient.getApiService(appContext);
        apiService.unregisterFcmToken(request).enqueue(new Callback<GenericResponseDto>() {
            @Override
            public void onResponse(Call<GenericResponseDto> call, Response<GenericResponseDto> response) {
                String masked = token.length() > 10 ? token.substring(0, 10) + "..." : token;
                Log.i(TAG, "FCM token (" + masked + ") unregistered from backend on logout.");
                if (onComplete != null) onComplete.run();
            }

            @Override
            public void onFailure(Call<GenericResponseDto> call, Throwable t) {
                Log.w(TAG, "Network failure unregistering FCM token from backend: " + t.getMessage());
                if (onComplete != null) onComplete.run();
            }
        });
    }

    /**
     * Callback when a new FCM token is generated automatically by Firebase Messaging.
     */
    public static void onTokenRefreshed(Context context, String newToken) {
        if (context == null || newToken == null || newToken.trim().isEmpty()) return;
        Context appContext = context.getApplicationContext();
        saveTokenLocally(appContext, newToken);
        Log.i(TAG, "FCM Token refreshed automatically.");

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "[DEBUG ONLY] Updated FCM Token: " + newToken);
        }

        if (TokenManager.getInstance(appContext).isLoggedIn()) {
            registerTokenWithBackend(appContext);
        }
    }

    /**
     * Saves the token into local SharedPreferences cache.
     */
    private static void saveTokenLocally(Context context, String token) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_FCM_TOKEN, token)
                .putLong(KEY_TOKEN_TIMESTAMP, System.currentTimeMillis())
                .apply();
    }

    /**
     * Gets the locally cached FCM token.
     */
    public static String getCachedToken(Context context) {
        if (context == null) return null;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_FCM_TOKEN, null);
    }

    /**
     * Development helper to request a test push notification for the authenticated user's device.
     */
    public static void sendTestNotification(Context context, Runnable onSuccess, Runnable onError) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();

        TrackPointApiService apiService = ApiClient.getApiService(appContext);
        java.util.Map<String, String> body = new java.util.HashMap<>();
        body.put("title", "TrackPoint – Test Notification");
        body.put("message", "Your TrackPoint notification system is working successfully!");

        apiService.sendTestNotification(body).enqueue(new Callback<GenericResponseDto>() {
            @Override
            public void onResponse(Call<GenericResponseDto> call, Response<GenericResponseDto> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Log.i(TAG, "Test push notification requested successfully from backend.");
                    if (onSuccess != null) onSuccess.run();
                } else {
                    Log.w(TAG, "Test notification request failed (HTTP " + response.code() + ").");
                    if (onError != null) onError.run();
                }
            }

            @Override
            public void onFailure(Call<GenericResponseDto> call, Throwable t) {
                Log.e(TAG, "Error requesting test push notification: " + t.getMessage());
                if (onError != null) onError.run();
            }
        });
    }

    /**
     * DEBUG-only method to inspect the full FCM token for testing in Firebase Console.
     * Strictly returns null in release builds to ensure security.
     */
    public static String getDebugFcmToken(Context context) {
        if (!BuildConfig.DEBUG) {
            Log.w(TAG, "getDebugFcmToken() called in RELEASE build. Access denied for security.");
            return null;
        }
        String token = getCachedToken(context);
        Log.d(TAG, "[DEBUG ONLY] Inspected FCM Token: " + (token != null ? token : "Not generated yet"));
        return token;
    }

    /**
     * DEBUG-only helper to copy the FCM Token to Clipboard for Firebase Console testing.
     * No-op in release builds.
     */
    public static boolean copyDebugFcmTokenToClipboard(Context context) {
        if (!BuildConfig.DEBUG) {
            Log.w(TAG, "copyDebugFcmTokenToClipboard() disabled in RELEASE build.");
            return false;
        }
        String token = getDebugFcmToken(context);
        if (token != null && context != null) {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText("FCM Token", token);
                clipboard.setPrimaryClip(clip);
                Log.d(TAG, "[DEBUG ONLY] FCM Token successfully copied to clipboard.");
                return true;
            }
        }
        return false;
    }
}
