package com.example.as_airecalidad.api;

import com.example.as_airecalidad.model.GeocodingResult;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface OpenMeteoGeocodingService {
    @GET("v1/search")
    Call<GeocodingResult> searchCity(
        @Query("name") String cityName,
        @Query("count") int count,
        @Query("language") String language,
        @Query("format") String format
    );
}

