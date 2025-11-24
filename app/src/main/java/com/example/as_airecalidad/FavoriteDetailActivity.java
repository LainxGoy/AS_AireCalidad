package com.example.as_airecalidad;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.FavoriteItem;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.AirQualityLevel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FavoriteDetailActivity extends AppCompatActivity {

    private EditText etCity;
    private EditText etCountry;
    private TextView tvAddedDate;
    private View viewCircle;
    private TextView tvPM25, tvPM10, tvLevel, tvRecommendation;
    private CardView cardAirQuality;
    private Button btnSave;
    private Button btnDelete;
    private Button btnRefresh;
    private DBAireCalidad database;
    private FavoriteItem favoriteItem;
    private AirQualityResult airQuality;
    private long favoriteId;
    private boolean isEditMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorite_detail);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.favorite_details));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        database = new DBAireCalidad(this);
        favoriteId = getIntent().getLongExtra("favorite_id", -1);
        isEditMode = getIntent().getBooleanExtra("edit_mode", false);
        airQuality = (AirQualityResult) getIntent().getSerializableExtra("air_quality");

        etCity = findViewById(R.id.etCity);
        etCountry = findViewById(R.id.etCountry);
        tvAddedDate = findViewById(R.id.tvAddedDate);
        viewCircle = findViewById(R.id.viewCircle);
        tvPM25 = findViewById(R.id.tvPM25);
        tvPM10 = findViewById(R.id.tvPM10);
        tvLevel = findViewById(R.id.tvLevel);
        tvRecommendation = findViewById(R.id.tvRecommendation);
        cardAirQuality = findViewById(R.id.cardAirQuality);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        btnRefresh = findViewById(R.id.btnRefresh);

        if (favoriteId != -1) {
            loadFavorite();
        } else {
            finish();
        }

        btnSave.setOnClickListener(v -> saveFavorite());
        btnDelete.setOnClickListener(v -> confirmDelete());
        btnRefresh.setOnClickListener(v -> refreshAirQuality());

        if (!isEditMode) {
            etCity.setEnabled(false);
            etCountry.setEnabled(false);
            btnSave.setVisibility(View.GONE);
        }

        if (airQuality != null) {
            displayAirQuality();
        } else {
            cardAirQuality.setVisibility(View.GONE);
        }
    }

    private void loadFavorite() {
        new Thread(() -> {
            favoriteItem = database.obtenerFavoritoPorId(favoriteId);
            if (favoriteItem != null) {
                runOnUiThread(() -> {
                    etCity.setText(favoriteItem.getCity());
                    etCountry.setText(favoriteItem.getCountry());
                    
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                    String dateStr = sdf.format(new Date(favoriteItem.getAddedDate()));
                    tvAddedDate.setText(getString(R.string.added_date) + ": " + dateStr);
                });
            } else {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Favorito no encontrado", Toast.LENGTH_SHORT).show();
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
        if (favoriteItem == null) return;

        btnRefresh.setEnabled(false);
        btnRefresh.setText("Actualizando...");

        // Aquí podrías implementar la lógica para refrescar los datos
        // Por ahora solo mostramos un mensaje
        Toast.makeText(this, "Refrescando datos de calidad del aire...", Toast.LENGTH_SHORT).show();

        // Simular actualización
        new android.os.Handler().postDelayed(() -> {
            btnRefresh.setEnabled(true);
            btnRefresh.setText("Actualizar datos");
            Toast.makeText(this, "Datos actualizados", Toast.LENGTH_SHORT).show();
        }, 2000);
    }

    private void saveFavorite() {
        String city = etCity.getText().toString().trim();
        String country = etCountry.getText().toString().trim();

        if (city.isEmpty()) {
            Toast.makeText(this, "La ciudad no puede estar vacía", Toast.LENGTH_SHORT).show();
            return;
        }

        if (country.isEmpty()) {
            country = getString(R.string.bolivia);
        }

        final String finalCity = city;
        final String finalCountry = country;

        new Thread(() -> {
            favoriteItem.setCity(finalCity);
            favoriteItem.setCountry(finalCountry);
            boolean success = database.actualizarFavorito(favoriteItem);
            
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
            .setPositiveButton(getString(R.string.yes), (dialog, which) -> deleteFavorite())
            .setNegativeButton(getString(R.string.no), null)
            .show();
    }

    private void deleteFavorite() {
        new Thread(() -> {
            boolean success = database.eliminarFavoritoPorId(favoriteId);
            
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
