package com.example.as_airecalidad.model;

import java.util.List;

public class GeocodingResult {
    public List<CityInfo> results;
    public static class CityInfo {
        public Integer id;
        public String name;
        public Double latitude;
        public Double longitude;
        public String country_code;
        public String country;
    }
}
