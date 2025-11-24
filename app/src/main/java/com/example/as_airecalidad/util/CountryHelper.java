package com.example.as_airecalidad.util;

import java.util.Arrays;
import java.util.List;

public class CountryHelper {
    public static class Country {
        private String name;
        private String code;
        private String timezone;
        
        public Country(String name, String code, String timezone) {
            this.name = name;
            this.code = code;
            this.timezone = timezone;
        }
        
        public String getName() {
            return name;
        }
        
        public String getCode() {
            return code;
        }
        
        public String getTimezone() {
            return timezone;
        }
        
        @Override
        public String toString() {
            return name;
        }
    }
    
    private static final List<Country> COUNTRIES = Arrays.asList(
        new Country("Bolivia", "BO", "America/La_Paz"),
        new Country("Brasil", "BR", "America/Sao_Paulo"),
        new Country("Argentina", "AR", "America/Argentina/Buenos_Aires"),
        new Country("México", "MX", "America/Mexico_City"),
        new Country("Estados Unidos", "US", "America/New_York"),
        new Country("España", "ES", "Europe/Madrid")
    );
    
    public static List<Country> getCountries() {
        return COUNTRIES;
    }
    
    public static Country getCountryByCode(String code) {
        for (Country country : COUNTRIES) {
            if (country.getCode().equalsIgnoreCase(code)) {
                return country;
            }
        }
        return COUNTRIES.get(0);
    }
    
    public static Country getCountryByName(String name) {
        for (Country country : COUNTRIES) {
            if (country.getName().equalsIgnoreCase(name)) {
                return country;
            }
        }
        return COUNTRIES.get(0);
    }
}

