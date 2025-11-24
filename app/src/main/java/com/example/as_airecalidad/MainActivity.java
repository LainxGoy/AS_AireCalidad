package com.example.as_airecalidad;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.as_airecalidad.api.ApiClient;
import com.example.as_airecalidad.api.OpenMeteoAirService;
import com.example.as_airecalidad.util.CityCoordinates;
import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.HistoryItem;
import com.example.as_airecalidad.model.AirQualityLevel;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.AirQualityResponse;
import com.example.as_airecalidad.util.AirQualityParser;
import com.example.as_airecalidad.util.CountryHelper;

import java.util.ArrayList;
import java.util.List;


public class MainActivity extends AppCompatActivity {

    private AutoCompleteTextView etCity;
    private Spinner spinnerCountry;
    private Button btnConsult;
    private ProgressBar progressBar;
    private CardView cardHistory, cardFavorites, cardAlerts;
    private DBAireCalidad database;
    private CountryHelper.Country selectedCountry;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = new DBAireCalidad(this);

        etCity = findViewById(R.id.etCity);
        spinnerCountry = findViewById(R.id.spinnerCountry);
        btnConsult = findViewById(R.id.btnConsult);
        progressBar = findViewById(R.id.progressBar);
        cardHistory = findViewById(R.id.cardHistory);
        cardFavorites = findViewById(R.id.cardFavorites);
        cardAlerts = findViewById(R.id.cardAlerts);

        setupAutoComplete();
        setupCountrySpinner();

        btnConsult.setOnClickListener(v -> consultAirQuality());

        cardHistory.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });

        cardFavorites.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FavoritesActivity.class);
            startActivity(intent);
        });

        cardAlerts.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AlertsActivity.class);
            startActivity(intent);
        });
    }

    private void consultAirQuality() {
        String city = etCity.getText().toString().trim();
        
        if (city.isEmpty()) {
            Toast.makeText(this, "Por favor ingresa el nombre de una ciudad", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnConsult.setEnabled(false);

        final CountryHelper.Country country = (CountryHelper.Country) spinnerCountry.getSelectedItem();
        if (country == null) {
            progressBar.setVisibility(View.GONE);
            btnConsult.setEnabled(true);
            Toast.makeText(this, "Por favor selecciona un país", Toast.LENGTH_SHORT).show();
            return;
        }
        
        CityCoordinates.getCoordinates(city, country.getCode(), new CityCoordinates.CoordinatesCallback() {
            @Override
            public void onSuccess(CityCoordinates coordinates) {
                OpenMeteoAirService service = ApiClient.getService();
                retrofit2.Call<AirQualityResponse> call = service.getAirQuality(
                    coordinates.getLatitude(),
                    coordinates.getLongitude(),
                    "pm2_5,pm10,us_aqi",
                    country.getTimezone()
                );
                
                call.enqueue(new retrofit2.Callback<AirQualityResponse>() {
                    @Override
                    public void onResponse(retrofit2.Call<AirQualityResponse> call, retrofit2.Response<AirQualityResponse> response) {
                        progressBar.setVisibility(View.GONE);
                        btnConsult.setEnabled(true);
                        
                        if (response.isSuccessful() && response.body() != null) {
                            AirQualityResult result = AirQualityParser.parseResponse(
                                response.body(),
                                coordinates.getName(),
                                country.getName()
                            );
                            
                            if (result != null) {
                                saveToHistory(result);
                                Intent intent = new Intent(MainActivity.this, ResultActivity.class);
                                intent.putExtra("result", result);
                                startActivity(intent);
                            } else {
                                Toast.makeText(MainActivity.this, getString(R.string.no_data), Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(MainActivity.this, getString(R.string.error_loading), Toast.LENGTH_SHORT).show();
                        }
                    }
                    
                    @Override
                    public void onFailure(retrofit2.Call<AirQualityResponse> call, Throwable t) {
                        progressBar.setVisibility(View.GONE);
                        btnConsult.setEnabled(true);
                        Toast.makeText(MainActivity.this, getString(R.string.error_loading), Toast.LENGTH_SHORT).show();
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                progressBar.setVisibility(View.GONE);
                btnConsult.setEnabled(true);
                Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }
    


    private void saveToHistory(AirQualityResult result) {
        new Thread(() -> {
            HistoryItem item = new HistoryItem();
            item.setCity(result.getCity());
            item.setCountry(result.getCountry());
            item.setPm25(result.getPm25());
            item.setPm10(result.getPm10());
            item.setLevel(result.getLevel().getDescription());
            item.setTimestamp(System.currentTimeMillis());
            item.setLocation(result.getLocation());
            database.insertarHistorial(item);
        }).start();
    }

    private android.os.Handler searchHandler = new android.os.Handler();
    private Runnable searchRunnable;
    
    private void setupAutoComplete() {
        etCity.setThreshold(1);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_dropdown_item_1line,
            new ArrayList<>()
        );
        etCity.setAdapter(adapter);
        etCity.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                
                String query = s.toString().trim();
                if (query.length() >= 1) {
                    searchRunnable = () -> buscarCiudadesEnAPI(query);
                    searchHandler.postDelayed(searchRunnable, 300);
                } else {
                    adapter.clear();
                    adapter.notifyDataSetChanged();
                }
            }
            
            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });
        
        etCity.setOnItemClickListener((parent, view, position, id) -> {
            String selectedCity = (String) parent.getItemAtPosition(position);
            etCity.setText(selectedCity);
            etCity.dismissDropDown();
        });
    }
    
    private void buscarCiudadesEnAPI(String query) {
        String countryCode = selectedCountry != null ? selectedCountry.getCode() : "BO";
        
        com.example.as_airecalidad.api.OpenMeteoGeocodingService service = ApiClient.getGeocodingService();
        int count = query.length() <= 2 ? 100 : 50;
        
        retrofit2.Call<com.example.as_airecalidad.model.GeocodingResult> call = service.searchCity(
            query, count, "es", "json"
        );
        
        call.enqueue(new retrofit2.Callback<com.example.as_airecalidad.model.GeocodingResult>() {
            @Override
            public void onResponse(retrofit2.Call<com.example.as_airecalidad.model.GeocodingResult> call, 
                                 retrofit2.Response<com.example.as_airecalidad.model.GeocodingResult> response) {
                if (response.isSuccessful() && response.body() != null) {
                    com.example.as_airecalidad.model.GeocodingResult result = response.body();
                    if (result.results != null) {
                        List<String> ciudades = new ArrayList<>();
                        String queryLower = query.toLowerCase().trim();
                        
                        for (com.example.as_airecalidad.model.GeocodingResult.CityInfo ciudad : result.results) {
                            if (countryCode.equalsIgnoreCase(ciudad.country_code)) {
                                if (ciudad.name != null) {
                                    String nombreCiudad = ciudad.name.toLowerCase();
                                    boolean coincide = false;
                                    
                                    if (nombreCiudad.startsWith(queryLower)) {
                                        coincide = true;
                                    } else if (nombreCiudad.contains(queryLower)) {
                                        coincide = true;
                                    } else {
                                        String[] palabras = nombreCiudad.split("\\s+");
                                        for (String palabra : palabras) {
                                            if (palabra.startsWith(queryLower)) {
                                                coincide = true;
                                                break;
                                            }
                                        }
                                    }
                                    
                                    if (coincide && !ciudades.contains(ciudad.name)) {
                                        if (nombreCiudad.startsWith(queryLower)) {
                                            ciudades.add(0, ciudad.name);
                                        } else {
                                            ciudades.add(ciudad.name);
                                        }
                                    }
                                }
                            }
                        }
                        
                        ArrayAdapter<String> adapter = (ArrayAdapter<String>) etCity.getAdapter();
                        adapter.clear();
                        adapter.addAll(ciudades);
                        adapter.notifyDataSetChanged();
                        
                        if (!ciudades.isEmpty()) {
                            etCity.showDropDown();
                        }
                    }
                }
            }
            
            @Override
            public void onFailure(retrofit2.Call<com.example.as_airecalidad.model.GeocodingResult> call, Throwable t) {
            }
        });
    }
    
    private void setupCountrySpinner() {
        List<CountryHelper.Country> countries = CountryHelper.getCountries();
        ArrayAdapter<CountryHelper.Country> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_item,
            countries
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCountry.setAdapter(adapter);
        
        for (int i = 0; i < countries.size(); i++) {
            if ("BO".equals(countries.get(i).getCode())) {
                spinnerCountry.setSelection(i);
                selectedCountry = countries.get(i);
                break;
            }
        }
        
        spinnerCountry.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                selectedCountry = (CountryHelper.Country) parent.getItemAtPosition(position);
                String textoActual = etCity.getText().toString().trim();
                if (textoActual.length() >= 1) {
                    buscarCiudadesEnAPI(textoActual);
                } else {
                    ArrayAdapter<String> adapter = (ArrayAdapter<String>) etCity.getAdapter();
                    adapter.clear();
                    adapter.notifyDataSetChanged();
                }
            }
            
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
    }
}
