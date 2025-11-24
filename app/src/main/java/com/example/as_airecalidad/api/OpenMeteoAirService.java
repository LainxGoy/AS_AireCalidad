package com.example.as_airecalidad.api;

import com.example.as_airecalidad.model.AirQualityResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface OpenMeteoAirService {
    @GET("v1/air-quality")
    Call<AirQualityResponse> getAirQuality(
        @Query("latitude") double latitude,
        @Query("longitude") double longitude,
        @Query("hourly") String hourly,
        @Query("timezone") String timezone
    );
}






