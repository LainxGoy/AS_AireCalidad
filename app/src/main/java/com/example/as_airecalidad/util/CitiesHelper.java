package com.example.as_airecalidad.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CitiesHelper {
    private static final List<String> BOLIVIA_CITIES = Arrays.asList(
        "Santa Cruz",
        "La Paz",
        "Cochabamba",
        "El Alto",
        "Oruro",
        "Sucre",
        "Tarija",
        "Potosí",
        "Sacaba",
        "Montero",
        "Quillacollo",
        "Trinidad",
        "Riberalta",
        "Yacuiba",
        "Villazón",
        "Cobija",
        "Tupiza",
        "Llallagua",
        "Viacha",
        "Yapacaní"
    );
    
    private static final List<String> CHINA_CITIES = Arrays.asList(
        "Beijing",
        "Shanghai",
        "Guangzhou",
        "Shenzhen",
        "Chengdu",
        "Wuhan",
        "Xi'an",
        "Hangzhou",
        "Nanjing",
        "Tianjin",
        "Chongqing",
        "Shenyang",
        "Dalian",
        "Qingdao",
        "Xiamen",
        "Kunming",
        "Changsha",
        "Zhengzhou",
        "Jinan",
        "Foshan"
    );
    
    public static List<String> getCities(String countryCode) {
        if ("BO".equalsIgnoreCase(countryCode)) {
            return new ArrayList<>(BOLIVIA_CITIES);
        } else if ("CN".equalsIgnoreCase(countryCode)) {
            return new ArrayList<>(CHINA_CITIES);
        }
        return new ArrayList<>();
    }
    
    public static List<String> getBolivianCities() {
        return new ArrayList<>(BOLIVIA_CITIES);
    }
    
    public static List<String> getChineseCities() {
        return new ArrayList<>(CHINA_CITIES);
    }
    
    public static List<String> filterCities(String query, String countryCode) {
        List<String> cities = getCities(countryCode);
        List<String> filtered = new ArrayList<>();
        String lowerQuery = query.toLowerCase().trim();
        
        for (String city : cities) {
            if (city.toLowerCase().startsWith(lowerQuery) || 
                city.toLowerCase().contains(lowerQuery)) {
                filtered.add(city);
            }
        }
        
        return filtered;
    }
}
