package com.example.as_airecalidad.model;

import java.io.Serializable;

public class AirQualityResult implements Serializable {
    private String city;
    private String country;
    private double pm25;
    private double pm10;
    private AirQualityLevel level;
    private String location;
    
    public AirQualityResult(String city, String country, double pm25, double pm10, AirQualityLevel level, String location) {
        this.city = city;
        this.country = country;
        this.pm25 = pm25;
        this.pm10 = pm10;
        this.level = level;
        this.location = location;
    }
    
    public String getCity() {
        return city;
    }
    
    public String getCountry() {
        return country;
    }
    
    public double getPm25() {
        return pm25;
    }
    
    public double getPm10() {
        return pm10;
    }
    
    public AirQualityLevel getLevel() {
        return level;
    }
    
    public String getLocation() {
        return location;
    }
}

