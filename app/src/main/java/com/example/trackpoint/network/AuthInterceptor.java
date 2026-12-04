package com.example.trackpoint.network;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.trackpoint.S3Config;
import com.example.trackpoint.network.dto.LoginResponseDto;
import com.google.gson.Gson;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

    private static final String TAG = "AuthInterceptor";
    private final Context context;
    private static boolean isRefreshing = false;

    public AuthInterceptor(Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();
        TokenManager tokenManager = TokenManager.getInstance(context);
        String accessToken = tokenManager.getAccessToken();

        Request.Builder requestBuilder = originalRequest.newBuilder();

        // Attach Bearer Token if available and request doesn't already have authorization
        if (accessToken != null && !accessToken.isEmpty() && originalRequest.header("Authorization") == null) {
            requestBuilder.header("Authorization", "Bearer " + accessToken);
        }

        Response response = chain.proceed(requestBuilder.build());

        // Handle 401 Unauthorized & Token Renewal
        if (response.code() == 401 && !originalRequest.url().encodedPath().contains("/api/auth/login")) {
            synchronized (AuthInterceptor.class) {
                String currentToken = tokenManager.getAccessToken();
                String refreshToken = tokenManager.getRefreshToken();

                // Check if token was refreshed by another concurrent thread
                if (currentToken != null && !currentToken.equals(accessToken)) {
                    response.close();
                    Request newReq = originalRequest.newBuilder()
                            .header("Authorization", "Bearer " + currentToken)
                            .build();
                    return chain.proceed(newReq);
                }

                if (refreshToken != null && !refreshToken.isEmpty() && !isRefreshing) {
                    isRefreshing = true;
                    Log.i(TAG, "Access token expired (401). Attempting token refresh...");

                    String newAccessToken = performTokenRefreshSync(refreshToken);
                    isRefreshing = false;

                    if (newAccessToken != null) {
                        response.close();
                        Request newReq = originalRequest.newBuilder()
                                .header("Authorization", "Bearer " + newAccessToken)
                                .build();
                        return chain.proceed(newReq);
                    } else {
                        Log.w(TAG, "Token refresh failed. Clearing session...");
                        tokenManager.clearSession();
                    }
                }
            }
        }

        return response;
    }

    private String performTokenRefreshSync(String refreshToken) {
        try {
            String baseUrl = S3Config.API_BASE_URL;
            if (baseUrl == null || baseUrl.trim().isEmpty()) {
                baseUrl = "http://10.11.4.105:5000/";
            }
            if (!baseUrl.endsWith("/")) {
                baseUrl += "/";
            }

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new HostFallbackInterceptor())
                    .build();
            Map<String, String> bodyMap = new HashMap<>();
            bodyMap.put("refreshToken", refreshToken);

            Gson gson = new Gson();
            RequestBody body = RequestBody.create(gson.toJson(bodyMap), MediaType.parse("application/json"));

            Request refreshRequest = new Request.Builder()
                    .url(baseUrl + "api/auth/refresh")
                    .post(body)
                    .build();

            try (Response refreshResponse = client.newCall(refreshRequest).execute()) {
                if (refreshResponse.isSuccessful() && refreshResponse.body() != null) {
                    String jsonStr = refreshResponse.body().string();
                    LoginResponseDto dto = gson.fromJson(jsonStr, LoginResponseDto.class);
                    if (dto != null && dto.isSuccess() && dto.getToken() != null) {
                        TokenManager tokenManager = TokenManager.getInstance(context);
                        tokenManager.saveTokens(dto.getToken(), dto.getRefreshToken());
                        Log.i(TAG, "JWT Token successfully refreshed synchronously.");
                        return dto.getToken();
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Sync token refresh error: " + e.getMessage(), e);
        }
        return null;
    }
}
