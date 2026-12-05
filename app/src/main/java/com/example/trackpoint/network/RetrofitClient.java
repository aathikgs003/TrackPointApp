package com.example.trackpoint.network;

import android.content.Context;
import com.example.trackpoint.S3Config;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    public static synchronized TrackPointApiService getApiService(Context context) {
        return ApiClient.getApiService(context);
    }

    public static synchronized void resetInstance() {
        ApiClient.resetInstance();
    }
}
