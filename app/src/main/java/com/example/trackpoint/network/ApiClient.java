package com.example.trackpoint.network;

import android.content.Context;
import android.util.Log;
import com.example.trackpoint.S3Config;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private static final String TAG = "ApiClient";
    private static Retrofit retrofit = null;
    private static TrackPointApiService apiService = null;

    public static synchronized TrackPointApiService getApiService(Context context) {
        if (context != null) {
            S3Config.init(context.getApplicationContext());
        }

        if (apiService == null) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor(message -> Log.d("RetrofitNetwork", message));
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                    .addInterceptor(new HostFallbackInterceptor())
                    .addInterceptor(loggingInterceptor)
                    .connectTimeout(60, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(60, TimeUnit.SECONDS);

            if (context != null) {
                clientBuilder.addInterceptor(new AuthInterceptor(context));
            }

            OkHttpClient okHttpClient = clientBuilder.build();

            String baseUrl = S3Config.API_BASE_URL;
            if (baseUrl == null || baseUrl.trim().isEmpty()) {
                baseUrl = "https://trackpointapp.onrender.com/";
            }
            if (!baseUrl.endsWith("/")) {
                baseUrl += "/";
            }

            Log.i("ApiConfigDebug", "Initializing Retrofit ApiClient with Base URL: " + baseUrl);
            Log.i(TAG, "Initializing Retrofit ApiClient with Base URL: " + baseUrl);

            retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            apiService = retrofit.create(TrackPointApiService.class);
        }
        return apiService;
    }

    public static synchronized void resetInstance() {
        retrofit = null;
        apiService = null;
    }
}
