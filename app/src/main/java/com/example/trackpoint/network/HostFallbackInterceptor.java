package com.example.trackpoint.network;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.trackpoint.S3Config;

import java.io.IOException;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class HostFallbackInterceptor implements Interceptor {

    private static final String TAG = "HostFallbackInterceptor";

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();

        try {
            // Attempt 1: Execute primary request targeting local backend
            return chain.proceed(originalRequest);
        } catch (IOException primaryException) {
            // Catch network connection failure (ConnectException, SocketTimeoutException, UnknownHostException)
            String fallbackBaseUrl = S3Config.RENDER_API_BASE_URL;
            if (fallbackBaseUrl == null || fallbackBaseUrl.trim().isEmpty()) {
                fallbackBaseUrl = "https://trackpointapp.onrender.com/";
            }
            if (!fallbackBaseUrl.endsWith("/")) {
                fallbackBaseUrl += "/";
            }

            HttpUrl primaryUrl = originalRequest.url();
            HttpUrl fallbackParsed = HttpUrl.parse(fallbackBaseUrl);

            // Avoid failover loop if request was already targeting the fallback host
            if (fallbackParsed == null || primaryUrl.host().equalsIgnoreCase(fallbackParsed.host())) {
                throw primaryException;
            }

            Log.w(TAG, "Primary host unreachable (" + primaryException.getMessage() + "). Falling back to Render Cloud: " + fallbackBaseUrl);

            HttpUrl newUrl = primaryUrl.newBuilder()
                    .scheme(fallbackParsed.scheme())
                    .host(fallbackParsed.host())
                    .port(fallbackParsed.port())
                    .build();

            Request fallbackRequest = originalRequest.newBuilder()
                    .url(newUrl)
                    .build();

            // Attempt 2: Execute single failover attempt against Render Cloud
            return chain.proceed(fallbackRequest);
        }
    }
}
