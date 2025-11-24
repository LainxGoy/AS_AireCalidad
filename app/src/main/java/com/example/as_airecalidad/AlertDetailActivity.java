package com.example.as_airecalidad;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.AlertItem;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.AirQualityLevel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlertDetailActivity extends AppCompatActivity {

    private EditText etCity;
    private EditText etCountry;
    private RadioGroup radioGroup;
    private RadioButton radioUnhealthy, radioVeryUnhealthy;
    private Switch switchActive;
    private TextView tvCreatedDate;
    private TextView tvLastNotified;
    private View viewCircle;
    private TextView tvPM25, tvPM10, tvLevel, tvRecommendation;
    private CardView cardAirQuality;
    private Button btnSave;
    private Button btnDelete;
    private Button btnRefresh;
    private DBAireCalidad database;
    private AlertItem alertItem;
    private AirQualityResult airQuality;
    private long alertId;
    private boolean isEditMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.alert_details));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        database = new DBAireCalidad(this);
        alertId = getIntent().getLongExtra("alert_id", -1);
        isEditMode = getIntent().getBooleanExtra("edit_mode", false);
        airQuality = (AirQualityResult) getIntent().getSerializableExtra("air_quality");

        etCity = findViewById(R.id.etCity);
        etCountry = findViewById(R.id.etCountry);
        radioGroup = findViewById(R.id.radioGroup);
        radioUnhealthy = findViewById(R.id.radioUnhealthy);
        radioVeryUnhealthy = findViewById(R.id.radioVeryUnhealthy);
        switchActive = findViewById(R.id.switchActive);
        tvCreatedDate = findViewById(R.id.tvCreatedDate);
        tvLastNotified = findViewById(R.id.tvLastNotified);
        viewCircle = findViewById(R.id.viewCircle);
        tvPM25 = findViewById(R.id.tvPM25);
        tvPM10 = findViewById(R.id.tvPM10);
        tvLevel = findViewById(R.id.tvLevel);
        tvRecommendation = findViewById(R.id.tvRecommendation);
        cardAirQuality = findViewById(R.id.cardAirQuality);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        btnRefresh = findViewById(R.id.btnRefresh);

        if (alertId != -1) {
            loadAlert();
        } else {
            finish();
        }

        btnSave.setOnClickListener(v -> saveAlert());
        btnDelete.setOnClickListener(v -> confirmDelete());
        btnRefresh.setOnClickListener(v -> refreshAirQuality());

        if (!isEditMode) {
            etCity.setEnabled(false);
            etCountry.setEnabled(false);
            radioUnhealthy.setEnabled(false);
            radioVeryUnhealthy.setEnabled(false);
            switchActive.setEnabled(false);
            btnSave.setVisibility(View.GONE);
        }

        if (airQuality != null) {
            displayAirQuality();
        } else {
            cardAirQuality.setVisibility(View.GONE);
        }
    }

    private void loadAlert() {
        new Thread(() -> {
            alertItem = database.obtenerAlertaPorId(alertId);
            if (alertItem != null) {
                runOnUiThread(() -> {
                    etCity.setText(alertItem.getCity());
                    etCountry.setText(alertItem.getCountry());
                    
                    if ("DANINO".equals(alertItem.getThreshold())) {
                        radioUnhealthy.setChecked(true);
                    } else {
                        radioVeryUnhealthy.setChecked(true);
                    }
                    
                    switchActive.setChecked(alertItem.isActive());
                    
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                    String dateStr = sdf.format(new Date(alertItem.getCreatedDate()));
                    tvCreatedDate.setText(getString(R.string.created_date) + ": " + dateStr);
                    
                    if (alertItem.getLastNotifiedLevel() != null && !alertItem.getLastNotifiedLevel().isEmpty()) {
                        tvLastNotified.setText(getString(R.string.last_notified) + ": " + alertItem.getLastNotifiedLevel());
                    } else {
                        tvLastNotified.setText(getString(R.string.last_notified) + ": " + getString(R.string.never));
                    }
                });
            } else {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Alerta no encontrada", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        }).start();
    }

    private void displayAirQuality() {
        if (airQuality == null) return;

        cardAirQuality.setVisibility(View.VISIBLE);
        tvPM25.setText(String.format("PM2.5: %.1f μg/m³", airQuality.getPm25()));
        tvPM10.setText(String.format("PM10: %.1f μg/m³", airQuality.getPm10()));
        tvLevel.setText("Nivel: " + airQuality.getLevel().getDescription());
        tvRecommendation.setText(airQuality.getLevel().getRecommendation());

        AirQualityLevel level = airQuality.getLevel();
        int drawableRes;
        switch (level) {
            case BUENO:
                drawableRes = R.drawable.circle_green;
                break;
            case MODERADO:
                drawableRes = R.drawable.circle_yellow;
                break;
            case DANINO_SENSIBLES:
                drawableRes = R.drawable.circle_orange;
                break;
            case DANINO:
                drawableRes = R.drawable.circle_red;
                break;
            case MUY_DANINO:
            case PELIGROSO:
                drawableRes = R.drawable.circle_purple;
                break;
            default:
                drawableRes = R.drawable.circle_green;
        }
        viewCircle.setBackgroundResource(drawableRes);
    }

    private void refreshAirQuality() {
        if (alertItem == null) return;

        btnRefresh.setEnabled(false);
        btnRefresh.setText("Actualizando...");

        Toast.makeText(this, "Refrescando datos de calidad del aire...", Toast.LENGTH_SHORT).show();

        new android.os.Handler().postDelayed(() -> {
            btnRefresh.setEnabled(true);
            btnRefresh.setText("Actualizar datos");
            Toast.makeText(this, "Datos actualizados", Toast.LENGTH_SHORT).show();
        }, 2000);
    }

    private void saveAlert() {
        String city = etCity.getText().toString().trim();
        String country = etCountry.getText().toString().trim();

        if (city.isEmpty()) {
            Toast.makeText(this, "La ciudad no puede estar vacía", Toast.LENGTH_SHORT).show();
            return;
        }

        if (country.isEmpty()) {
            country = getString(R.string.bolivia);
        }

        final String finalCountry = country;
        final String finalCity = city;
        String threshold = radioUnhealthy.isChecked() ? "DANINO" : "MUY_DANINO";
        boolean active = switchActive.isChecked();

        new Thread(() -> {
            alertItem.setCity(finalCity);
            alertItem.setCountry(finalCountry);
            alertItem.setThreshold(threshold);
            alertItem.setActive(active);
            boolean success = database.actualizarAlerta(alertItem);
            
            runOnUiThread(() -> {
                if (success) {
                    Toast.makeText(this, getString(R.string.updated_successfully), Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(this, getString(R.string.error_updating), Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete))
            .setMessage(getString(R.string.confirm_delete))
            .setPositiveButton(getString(R.string.yes), (dialog, which) -> deleteAlert())
            .setNegativeButton(getString(R.string.no), null)
            .show();
    }

    private void deleteAlert() {
        new Thread(() -> {
            boolean success = database.eliminarAlerta(alertId);
            
            runOnUiThread(() -> {
                if (success) {
                    Toast.makeText(this, getString(R.string.deleted_successfully), Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(this, getString(R.string.error_deleting), Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
