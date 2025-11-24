package com.example.as_airecalidad;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.as_airecalidad.api.ApiClient;
import com.example.as_airecalidad.api.OpenMeteoAirService;
import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.AirQualityLevel;
import com.example.as_airecalidad.model.AirQualityResponse;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.AlertItem;
import com.example.as_airecalidad.util.AirQualityParser;
import com.example.as_airecalidad.util.CityCoordinates;
import com.example.as_airecalidad.util.CountryHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AlertsActivity extends AppCompatActivity {

    private EditText etCity;
    private TextView tvCountry;
    private RadioGroup radioGroup;
    private RadioButton radioUnhealthy, radioVeryUnhealthy;
    private Switch switchActive;
    private Button btnSaveAlert;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private AlertsAdapter adapter;
    private DBAireCalidad database;
    private String city, country;
    private Map<Long, AirQualityResult> airQualityCache = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alerts);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.alerts));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        city = getIntent().getStringExtra("city");
        country = getIntent().getStringExtra("country");

        database = new DBAireCalidad(this);

        etCity = findViewById(R.id.etCity);
        tvCountry = findViewById(R.id.tvCountry);
        radioGroup = findViewById(R.id.radioGroup);
        radioUnhealthy = findViewById(R.id.radioUnhealthy);
        radioVeryUnhealthy = findViewById(R.id.radioVeryUnhealthy);
        switchActive = findViewById(R.id.switchActive);
        btnSaveAlert = findViewById(R.id.btnSaveAlert);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tvEmpty);

        if (city != null && country != null) {
            etCity.setText(city);
            etCity.setEnabled(false);
            tvCountry.setText(country);
        } else {
            tvCountry.setText(getString(R.string.bolivia));
        }

        adapter = new AlertsAdapter(new ArrayList<>());
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        btnSaveAlert.setOnClickListener(v -> saveAlert());
        loadAlerts();
        requestNotificationPermission();
    }
    
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, 
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 
                    100);
            }
        }
    }

    private void saveAlert() {
        String cityName = etCity.getText().toString().trim();
        if (cityName.isEmpty()) {
            Toast.makeText(this, "Por favor ingresa el nombre de una ciudad", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (city == null) {
            city = cityName;
        }
        
        if (country == null) {
            country = getString(R.string.bolivia);
        }

        String threshold = radioUnhealthy.isChecked() ? "DANINO" : "MUY_DANINO";
        boolean active = switchActive.isChecked();

        new Thread(() -> {
            AlertItem existing = database.obtenerAlertaPorCiudad(city, country);

            if (existing != null) {
                existing.setThreshold(threshold);
                existing.setActive(active);
                database.actualizarAlerta(existing);
            } else {
                AlertItem item = new AlertItem();
                item.setCity(city);
                item.setCountry(country);
                item.setThreshold(threshold);
                item.setActive(active);
                item.setCreatedDate(System.currentTimeMillis());
                database.insertarAlerta(item);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Alerta guardada", Toast.LENGTH_SHORT).show();
                com.example.as_airecalidad.util.WorkManagerUtil.scheduleAlertWork(this);
                if (active) {
                    checkAlertImmediately(city, country, threshold);
                }
                loadAlerts();
            });
        }).start();
    }

    private void checkAlertImmediately(String city, String country, String threshold) {
        final String countryCode;
        if (country != null) {
            CountryHelper.Country countryObj = CountryHelper.getCountryByName(country);
            countryCode = countryObj != null ? countryObj.getCode() : "BO";
        } else {
            countryCode = "BO";
        }
        
        runOnUiThread(() -> {
            Toast.makeText(this, "Verificando calidad del aire...", Toast.LENGTH_SHORT).show();
        });
        
        CityCoordinates.getCoordinates(city, countryCode, new CityCoordinates.CoordinatesCallback() {
            @Override
            public void onSuccess(CityCoordinates coordinates) {
                new Thread(() -> {
                    CountryHelper.Country countryObj = CountryHelper.getCountryByCode(countryCode);
                    OpenMeteoAirService service = ApiClient.getService();
                    retrofit2.Call<AirQualityResponse> call = service.getAirQuality(
                        coordinates.getLatitude(),
                        coordinates.getLongitude(),
                        "pm2_5,pm10,us_aqi",
                        countryObj.getTimezone()
                    );
                    
                    try {
                        retrofit2.Response<AirQualityResponse> response = call.execute();
                        if (response.isSuccessful() && response.body() != null) {
                            com.example.as_airecalidad.model.AirQualityResult result = AirQualityParser.parseResponse(
                                response.body(),
                                coordinates.getName(),
                                countryObj.getName()
                            );
                            
                            if (result != null) {
                                AirQualityLevel currentLevel = result.getLevel();
                                final boolean meetsThreshold;
                                
                                if ("DANINO".equals(threshold)) {
                                    meetsThreshold = currentLevel.getSeverity() >= AirQualityLevel.DANINO.getSeverity();
                                } else if ("MUY_DANINO".equals(threshold)) {
                                    meetsThreshold = currentLevel.getSeverity() >= AirQualityLevel.MUY_DANINO.getSeverity();
                                } else {
                                    meetsThreshold = false;
                                }
                                
                                AlertItem alert = database.obtenerAlertaPorCiudad(city, country);
                                if (alert != null) {
                                    android.app.NotificationManager notificationManager = getSystemService(android.app.NotificationManager.class);
                                    
                                    String titulo;
                                    String message;
                                    
                                    if (meetsThreshold) {
                                        titulo = "⚠️ Alerta: Calidad del aire " + currentLevel.getDescription();
                                        message = String.format(
                                            "La calidad del aire en %s es %s (alcanza tu umbral). %s",
                                            city,
                                            currentLevel.getDescription(),
                                            currentLevel.getRecommendation()
                                        );
                                    } else {
                                        titulo = "✅ Calidad del aire: " + currentLevel.getDescription();
                                        message = String.format(
                                            "La calidad del aire en %s es %s. No alcanza tu umbral de alerta (%s). %s",
                                            city,
                                            currentLevel.getDescription(),
                                            threshold.equals("DANINO") ? "Dañino" : "Muy dañino",
                                            currentLevel.getRecommendation()
                                        );
                                    }
                                    
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                        android.app.NotificationChannel channel = notificationManager.getNotificationChannel(
                                            getString(R.string.notification_channel)
                                        );
                                        if (channel == null) {
                                            channel = new android.app.NotificationChannel(
                                                getString(R.string.notification_channel),
                                                getString(R.string.notification_channel_name),
                                                android.app.NotificationManager.IMPORTANCE_HIGH
                                            );
                                            channel.setDescription("Notificaciones sobre alertas de calidad del aire");
                                            channel.enableVibration(true);
                                            channel.enableLights(true);
                                            notificationManager.createNotificationChannel(channel);
                                        }
                                    }
                                    
                                    boolean canNotify = true;
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        canNotify = ContextCompat.checkSelfPermission(AlertsActivity.this, 
                                            Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
                                    }
                                    
                                    if (canNotify) {
                                        androidx.core.app.NotificationCompat.Builder builder = new androidx.core.app.NotificationCompat.Builder(
                                            AlertsActivity.this,
                                            getString(R.string.notification_channel)
                                        )
                                        .setSmallIcon(R.drawable.ic_alert)
                                        .setContentTitle(titulo)
                                        .setContentText(message)
                                        .setStyle(new androidx.core.app.NotificationCompat.BigTextStyle().bigText(message))
                                        .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                                        .setAutoCancel(true)
                                        .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC);
                                        
                                        notificationManager.notify((int) (alert.getId() % Integer.MAX_VALUE), builder.build());
                                    } else {
                                        runOnUiThread(() -> {
                                            Toast.makeText(AlertsActivity.this, 
                                                "⚠️ Permiso de notificaciones necesario. Ve a Configuración > Apps > AireCalidad > Notificaciones", 
                                                Toast.LENGTH_LONG).show();
                                        });
                                    }
                                    
                                    if (meetsThreshold) {
                                        alert.setLastNotifiedLevel(currentLevel.getDescription());
                                        database.actualizarAlerta(alert);
                                    }
                                    
                                    final String nivelDesc = currentLevel.getDescription();
                                    final String ciudadNombre = city;
                                    
                                    runOnUiThread(() -> {
                                        if (meetsThreshold) {
                                            Toast.makeText(AlertsActivity.this, 
                                                "⚠️ Alerta: " + nivelDesc + " en " + ciudadNombre, 
                                                Toast.LENGTH_LONG).show();
                                        } else {
                                            Toast.makeText(AlertsActivity.this, 
                                                "Calidad del aire: " + nivelDesc + " en " + ciudadNombre, 
                                                Toast.LENGTH_LONG).show();
                                        }
                                    });
                                }
                            } else {
                                runOnUiThread(() -> {
                                    Toast.makeText(AlertsActivity.this, "No se pudo obtener datos de calidad del aire", Toast.LENGTH_SHORT).show();
                                });
                            }
                        } else {
                            runOnUiThread(() -> {
                                Toast.makeText(AlertsActivity.this, "Error al consultar la calidad del aire", Toast.LENGTH_SHORT).show();
                            });
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        runOnUiThread(() -> {
                            Toast.makeText(AlertsActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
                    }
                }).start();
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(AlertsActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    private void loadAlerts() {
        new Thread(() -> {
            ArrayList<AlertItem> alertsList = database.obtenerAlertas();
            runOnUiThread(() -> {
                if (alertsList.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    adapter.updateList(alertsList);
                    // Consultar calidad del aire para cada alerta
                    for (AlertItem item : alertsList) {
                        fetchAirQuality(item);
                    }
                }
            });
        }).start();
    }

    private void fetchAirQuality(AlertItem alert) {
        final String countryCode;
        if (alert.getCountry() != null) {
            CountryHelper.Country countryObj = CountryHelper.getCountryByName(alert.getCountry());
            countryCode = countryObj != null ? countryObj.getCode() : "BO";
        } else {
            countryCode = "BO";
        }

        CityCoordinates.getCoordinates(alert.getCity(), countryCode, new CityCoordinates.CoordinatesCallback() {
            @Override
            public void onSuccess(CityCoordinates coordinates) {
                CountryHelper.Country countryObj = CountryHelper.getCountryByCode(countryCode);
                OpenMeteoAirService service = ApiClient.getService();
                retrofit2.Call<AirQualityResponse> call = service.getAirQuality(
                    coordinates.getLatitude(),
                    coordinates.getLongitude(),
                    "pm2_5,pm10,us_aqi",
                    countryObj.getTimezone()
                );

                call.enqueue(new retrofit2.Callback<AirQualityResponse>() {
                    @Override
                    public void onResponse(retrofit2.Call<AirQualityResponse> call, retrofit2.Response<AirQualityResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            AirQualityResult result = AirQualityParser.parseResponse(
                                response.body(),
                                coordinates.getName(),
                                countryObj.getName()
                            );

                            if (result != null) {
                                airQualityCache.put(alert.getId(), result);
                                adapter.notifyItemChanged(adapter.getPositionForId(alert.getId()));
                            }
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<AirQualityResponse> call, Throwable t) {
                        // Silently fail
                    }
                });
            }

            @Override
            public void onError(String error) {
                // Silently fail
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            airQualityCache.clear();
            loadAlerts();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private class AlertsAdapter extends RecyclerView.Adapter<AlertsAdapter.ViewHolder> {
        private List<AlertItem> alertsList;

        public AlertsAdapter(List<AlertItem> alertsList) {
            this.alertsList = alertsList;
        }

        public void updateList(List<AlertItem> newList) {
            this.alertsList = newList;
            notifyDataSetChanged();
        }

        public int getPositionForId(long id) {
            for (int i = 0; i < alertsList.size(); i++) {
                if (alertsList.get(i).getId() == id) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alert, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            AlertItem item = alertsList.get(position);
            AirQualityResult airQuality = airQualityCache.get(item.getId());
            holder.bind(item, airQuality);
        }

        @Override
        public int getItemCount() {
            return alertsList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            private View viewIndicator;
            private TextView tvCityDate;
            private TextView tvPM25Level;
            private TextView tvThreshold;
            private TextView tvStatus;
            private Switch switchActive;
            private ImageButton btnMore;

            public ViewHolder(View itemView) {
                super(itemView);
                viewIndicator = itemView.findViewById(R.id.viewIndicator);
                tvCityDate = itemView.findViewById(R.id.tvCityDate);
                tvPM25Level = itemView.findViewById(R.id.tvPM25Level);
                tvThreshold = itemView.findViewById(R.id.tvThreshold);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                switchActive = itemView.findViewById(R.id.switchActive);
                btnMore = itemView.findViewById(R.id.btnMore);
            }

            public void bind(AlertItem item, AirQualityResult airQuality) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                String dateStr = sdf.format(new Date(item.getCreatedDate()));
                tvCityDate.setText(item.getCity() + " – " + dateStr);

                String thresholdText = item.getThreshold().equals("DANINO") 
                    ? "Umbral: Dañino o peor" 
                    : "Umbral: Muy dañino o peor";
                tvThreshold.setText(thresholdText);
                switchActive.setChecked(item.isActive());

                if (airQuality != null) {
                    tvPM25Level.setText(String.format("PM2.5: %.1f – Nivel: %s", airQuality.getPm25(), airQuality.getLevel().getDescription()));
                    tvStatus.setVisibility(View.GONE);
                    
                    AirQualityLevel level = airQuality.getLevel();
                    int drawableRes;
                    switch (level) {
                        case BUENO:
                            drawableRes = R.drawable.indicator_green;
                            break;
                        case MODERADO:
                            drawableRes = R.drawable.indicator_yellow;
                            break;
                        case DANINO_SENSIBLES:
                            drawableRes = R.drawable.indicator_orange;
                            break;
                        case DANINO:
                            drawableRes = R.drawable.indicator_red;
                            break;
                        case MUY_DANINO:
                        case PELIGROSO:
                            drawableRes = R.drawable.indicator_purple;
                            break;
                        default:
                            drawableRes = R.drawable.indicator_green;
                    }
                    viewIndicator.setBackgroundResource(drawableRes);
                } else {
                    tvPM25Level.setText("Sin datos disponibles");
                    tvStatus.setVisibility(View.VISIBLE);
                    tvStatus.setText("Actualizando...");
                    viewIndicator.setBackgroundResource(R.drawable.indicator_green);
                }

                switchActive.setOnCheckedChangeListener(null); // Remove previous listeners
                switchActive.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    new Thread(() -> {
                        item.setActive(isChecked);
                        database.actualizarAlerta(item);
                    }).start();
                });

                itemView.setOnClickListener(v -> {
                    if (airQuality != null) {
                        Intent intent = new Intent(AlertsActivity.this, AlertDetailActivity.class);
                        intent.putExtra("alert_id", item.getId());
                        intent.putExtra("air_quality", airQuality);
                        intent.putExtra("edit_mode", false);
                        startActivityForResult(intent, 100);
                    } else {
                        Toast.makeText(AlertsActivity.this, "Esperando datos de calidad del aire...", Toast.LENGTH_SHORT).show();
                    }
                });

                btnMore.setOnClickListener(v -> {
                    PopupMenu popup = new PopupMenu(AlertsActivity.this, btnMore);
                    popup.getMenu().add(0, 1, 0, getString(R.string.details));
                    popup.getMenu().add(0, 2, 0, getString(R.string.edit));
                    popup.getMenu().add(0, 3, 0, getString(R.string.delete));
                    
                    popup.setOnMenuItemClickListener(menuItem -> {
                        int id = menuItem.getItemId();
                        if (id == 1) {
                            Intent intent = new Intent(AlertsActivity.this, AlertDetailActivity.class);
                            intent.putExtra("alert_id", item.getId());
                            if (airQuality != null) {
                                intent.putExtra("air_quality", airQuality);
                            }
                            intent.putExtra("edit_mode", false);
                            startActivityForResult(intent, 100);
                        } else if (id == 2) {
                            Intent intent = new Intent(AlertsActivity.this, AlertDetailActivity.class);
                            intent.putExtra("alert_id", item.getId());
                            if (airQuality != null) {
                                intent.putExtra("air_quality", airQuality);
                            }
                            intent.putExtra("edit_mode", true);
                            startActivityForResult(intent, 100);
                        } else if (id == 3) {
                            new androidx.appcompat.app.AlertDialog.Builder(AlertsActivity.this)
                                .setTitle(getString(R.string.delete))
                                .setMessage(getString(R.string.confirm_delete))
                                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                                    new Thread(() -> {
                                        boolean success = database.eliminarAlerta(item.getId());
                                        runOnUiThread(() -> {
                                            if (success) {
                                                airQualityCache.remove(item.getId());
                                                Toast.makeText(AlertsActivity.this, getString(R.string.deleted_successfully), Toast.LENGTH_SHORT).show();
                                                loadAlerts();
                                            } else {
                                                Toast.makeText(AlertsActivity.this, getString(R.string.error_deleting), Toast.LENGTH_SHORT).show();
                                            }
                                        });
                                    }).start();
                                })
                                .setNegativeButton(getString(R.string.no), null)
                                .show();
                        }
                        return true;
                    });
                    popup.show();
                });
            }
        }
    }
}
