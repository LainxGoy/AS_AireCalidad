package com.example.as_airecalidad.api;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static final String BASE_URL = "https://air-quality-api.open-meteo.com/";
    private static final String GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/";
    private static Retrofit retrofit;
    private static Retrofit geocodingRetrofit;
    
    public static Retrofit getRetrofitInstance() {
        if (retrofit == null) {
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
            
            retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        }
        return retrofit;
    }
    
    public static Retrofit getGeocodingRetrofitInstance() {
        if (geocodingRetrofit == null) {
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
            
            geocodingRetrofit = new Retrofit.Builder()
                .baseUrl(GEOCODING_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        }
        return geocodingRetrofit;
    }
    
    public static OpenMeteoAirService getService() {
        return getRetrofitInstance().create(OpenMeteoAirService.class);
    }
    
    public static OpenMeteoGeocodingService getGeocodingService() {
        return getGeocodingRetrofitInstance().create(OpenMeteoGeocodingService.class);
    }
}
