package com.example.as_airecalidad.util;

import com.example.as_airecalidad.model.AirQualityLevel;
import com.example.as_airecalidad.model.AirQualityResponse;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.Hourly;

import java.util.List;

public class AirQualityParser {
    public static AirQualityResult parseResponse(AirQualityResponse response, String city, String country) {
        if (response == null || response.hourly == null) {
            return null;
        }
        
        Hourly hourly = response.hourly;
        List<Double> pm25List = hourly.pm2_5;
        List<Double> pm10List = hourly.pm10;
        List<Integer> usAqiList = hourly.us_aqi;
        
        if (pm25List == null || pm25List.isEmpty()) {
            return null;
        }
        
        double pm25 = pm25List.get(0);
        double pm10 = pm10List != null && !pm10List.isEmpty() ? pm10List.get(0) : 0;
        
        if (pm25 == 0 && pm10 == 0) {
            return null;
        }
        
        AirQualityLevel level = AirQualityLevel.fromPM25(pm25);
        
        return new AirQualityResult(
            city,
            country,
            pm25,
            pm10,
            level,
            city
        );
    }
}

