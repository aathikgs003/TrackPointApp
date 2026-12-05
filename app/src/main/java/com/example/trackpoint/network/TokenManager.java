package com.example.trackpoint.network;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.example.trackpoint.network.dto.LoginResponseDto;

public class TokenManager {

    private static final String TAG = "TokenManager";
    private static final String SECURE_PREF_NAME = "SecureTrackPointJwtPrefs";
    private static final String LEGACY_PREF_NAME = "SessionPrefs";

    private static final String KEY_ACCESS_TOKEN = "jwt_access_token";
    private static final String KEY_REFRESH_TOKEN = "jwt_refresh_token";
    private static final String KEY_ROLE = "logged_in_role";
    private static final String KEY_USER_ID = "logged_in_user_id";
    private static final String KEY_USER_NAME = "logged_in_user_name";
    private static final String KEY_DEPARTMENT = "logged_in_dept";
    private static final String KEY_YEAR = "logged_in_year";

    // Legacy keys compatibility
    private static final String KEY_STAFF_ID = "logged_in_staff_id";
    private static final String KEY_STAFF_NAME = "logged_in_staff_name";
    private static final String KEY_STAFF_DEPT = "logged_in_staff_dept";
    private static final String KEY_ADMIN_ID = "logged_in_admin_id";
    private static final String KEY_ADMIN_NAME = "logged_in_admin_name";
    private static final String KEY_REG_NO = "logged_in_reg_no";

    private static TokenManager instance;
    private SharedPreferences prefs;
    private final SharedPreferences legacyPrefs;

    private TokenManager(Context context) {
        Context appContext = context.getApplicationContext();
        legacyPrefs = appContext.getSharedPreferences(LEGACY_PREF_NAME, Context.MODE_PRIVATE);

        try {
            MasterKey masterKey = new MasterKey.Builder(appContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            prefs = EncryptedSharedPreferences.create(
                    appContext,
                    SECURE_PREF_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            Log.i(TAG, "EncryptedSharedPreferences initialized successfully using Android KeyStore MasterKey");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize EncryptedSharedPreferences, falling back to standard SharedPreferences: " + e.getMessage(), e);
            prefs = legacyPrefs;
        }
    }

    public static synchronized TokenManager getInstance(Context context) {
        if (instance == null) {
            instance = new TokenManager(context.getApplicationContext());
        }
        return instance;
    }

    public synchronized void saveSession(LoginResponseDto response) {
        if (response == null) return;

        SharedPreferences.Editor editor = prefs.edit();
        SharedPreferences.Editor legacyEditor = legacyPrefs.edit();

        if (response.getToken() != null && !response.getToken().isEmpty()) {
            editor.putString(KEY_ACCESS_TOKEN, response.getToken());
        }
        if (response.getRefreshToken() != null && !response.getRefreshToken().isEmpty()) {
            editor.putString(KEY_REFRESH_TOKEN, response.getRefreshToken());
        }

        String role = response.getRole();
        String userId = response.getUserId();
        String name = response.getUserName();
        String dept = response.getDepartment();
        String year = response.getYear();

        editor.putString(KEY_ROLE, role);
        editor.putString(KEY_USER_ID, userId);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_DEPARTMENT, dept);
        editor.putString(KEY_YEAR, year);
        editor.apply();

        // Sync legacy preferences for UI layout compatibility
        legacyEditor.putString(KEY_ROLE, role);
        if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
            legacyEditor.putString(KEY_ADMIN_ID, userId != null ? userId : "");
            legacyEditor.putString(KEY_ADMIN_NAME, name != null ? name : "Super Admin");
        } else if ("STAFF_ADMIN".equalsIgnoreCase(role)) {
            legacyEditor.putString(KEY_STAFF_ID, userId != null ? userId : "");
            legacyEditor.putString(KEY_STAFF_NAME, name != null ? name : "");
            legacyEditor.putString(KEY_STAFF_DEPT, dept != null ? dept : "");
        } else if ("STUDENT_ADMIN".equalsIgnoreCase(role)) {
            legacyEditor.putString(KEY_ADMIN_ID, userId != null ? userId : "");
            legacyEditor.putString(KEY_ADMIN_NAME, name != null ? name : "");
        } else if ("STUDENT".equalsIgnoreCase(role)) {
            legacyEditor.putString(KEY_REG_NO, userId != null ? userId : "");
        }
        legacyEditor.apply();

        Log.i(TAG, "Encrypted JWT Session saved for user: " + userId + ", role: " + role);
    }

    public synchronized void saveTokens(String accessToken, String refreshToken) {
        SharedPreferences.Editor editor = prefs.edit();
        if (accessToken != null && !accessToken.isEmpty()) {
            editor.putString(KEY_ACCESS_TOKEN, accessToken);
        }
        if (refreshToken != null && !refreshToken.isEmpty()) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken);
        }
        editor.apply();
    }

    public String getAccessToken() {
        return prefs.getString(KEY_ACCESS_TOKEN, null);
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, legacyPrefs.getString(KEY_ROLE, null));
    }

    public String getUserId() {
        return prefs.getString(KEY_USER_ID, null);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, null);
    }

    public String getDepartment() {
        return prefs.getString(KEY_DEPARTMENT, null);
    }

    public String getYear() {
        return prefs.getString(KEY_YEAR, null);
    }

    public boolean isLoggedIn() {
        String token = getAccessToken();
        String role = getRole();
        return token != null && !token.isEmpty() && role != null && !role.isEmpty();
    }

    public synchronized void clearSession(Context context) {
        if (context != null) {
            com.example.trackpoint.FcmManager.unregisterTokenFromBackend(context, null);
        }
        prefs.edit().clear().apply();
        legacyPrefs.edit().clear().apply();
        Log.i(TAG, "Encrypted JWT Session and local tokens cleared");
    }

    public synchronized void clearSession() {
        clearSession(null);
    }
}
