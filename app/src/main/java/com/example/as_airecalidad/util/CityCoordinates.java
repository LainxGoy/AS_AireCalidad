package com.example.as_airecalidad.util;

import com.example.as_airecalidad.api.ApiClient;
import com.example.as_airecalidad.api.OpenMeteoGeocodingService;
import com.example.as_airecalidad.model.GeocodingResult;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CityCoordinates {
    private String name;
    private double latitude;
    private double longitude;
    
    public CityCoordinates(String name, double latitude, double longitude) {
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
    }
    
    public String getName() {
        return name;
    }
    
    public double getLatitude() {
        return latitude;
    }
    
    public double getLongitude() {
        return longitude;
    }
    
    public interface CoordinatesCallback {
        void onSuccess(CityCoordinates coordinates);
        void onError(String error);
    }
    
    public static void getCoordinates(String cityName, String countryCode, CoordinatesCallback callback) {
        if (cityName == null || cityName.trim().isEmpty()) {
            callback.onError("Ingresa el nombre de una ciudad");
            return;
        }
        
        OpenMeteoGeocodingService service = ApiClient.getGeocodingService();
        String query = cityName.trim();
        Call<GeocodingResult> call = service.searchCity(query, 50, "es", "json");
        
        call.enqueue(new Callback<GeocodingResult>() {
            @Override
            public void onResponse(Call<GeocodingResult> call, Response<GeocodingResult> response) {
                if (response.isSuccessful() && response.body() != null) {
                    GeocodingResult result = response.body();
                    List<GeocodingResult.CityInfo> cities = result.results;
                    
                    if (cities != null && !cities.isEmpty()) {
                        GeocodingResult.CityInfo mejorCiudad = null;
                        
                        if (countryCode != null && !countryCode.isEmpty()) {
                            for (GeocodingResult.CityInfo ciudad : cities) {
                                if (countryCode.equalsIgnoreCase(ciudad.country_code)) {
                                    mejorCiudad = ciudad;
                                    break;
                                }
                            }
                            
                            if (mejorCiudad == null) {
                                callback.onError("No se encontró " + cityName + " en el país seleccionado");
                                return;
                            }
                        } else {
                            mejorCiudad = cities.get(0);
                        }
                        
                        if (mejorCiudad.latitude != null && mejorCiudad.longitude != null) {
                            CityCoordinates coordenadas = new CityCoordinates(
                                mejorCiudad.name != null ? mejorCiudad.name : cityName,
                                mejorCiudad.latitude,
                                mejorCiudad.longitude
                            );
                            callback.onSuccess(coordenadas);
                        } else {
                            callback.onError("No se encontraron coordenadas para: " + cityName);
                        }
                    } else {
                        callback.onError("No se encontró la ciudad: " + cityName);
                    }
                } else {
                    String errorMsg = "Error al buscar la ciudad";
                    if (response.code() == 400) {
                        errorMsg = "Nombre de ciudad inválido";
                    } else if (response.code() == 404) {
                        errorMsg = "Ciudad no encontrada";
                    }
                    callback.onError(errorMsg);
                }
            }
            
            @Override
            public void onFailure(Call<GeocodingResult> call, Throwable t) {
                callback.onError("Error de conexión. Verifica tu internet.");
                t.printStackTrace();
            }
        });
    }
    
    public static CityCoordinates getCoordinatesSync(String cityName, String countryCode) {
        if (cityName == null || cityName.trim().isEmpty()) {
            return null;
        }
        
        OpenMeteoGeocodingService service = ApiClient.getGeocodingService();
        String query = cityName.trim();
        Call<GeocodingResult> call = service.searchCity(query, 50, "es", "json");
        
        try {
            Response<GeocodingResult> response = call.execute();
            if (response.isSuccessful() && response.body() != null) {
                GeocodingResult result = response.body();
                List<GeocodingResult.CityInfo> cities = result.results;
                
                if (cities != null && !cities.isEmpty()) {
                    GeocodingResult.CityInfo mejorCiudad = null;
                    
                    if (countryCode != null && !countryCode.isEmpty()) {
                        for (GeocodingResult.CityInfo ciudad : cities) {
                            if (countryCode.equalsIgnoreCase(ciudad.country_code)) {
                                mejorCiudad = ciudad;
                                break;
                            }
                        }
                        if (mejorCiudad == null) {
                            return null;
                        }
                    } else {
                        mejorCiudad = cities.get(0);
                    }
                    
                    if (mejorCiudad.latitude != null && mejorCiudad.longitude != null) {
                        return new CityCoordinates(
                            mejorCiudad.name != null ? mejorCiudad.name : cityName,
                            mejorCiudad.latitude,
                            mejorCiudad.longitude
                        );
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        return null;
    }
}
