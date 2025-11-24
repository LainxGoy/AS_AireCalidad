package com.example.as_airecalidad;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.FavoriteItem;
import com.example.as_airecalidad.model.AirQualityLevel;
import com.example.as_airecalidad.model.AirQualityResult;

public class ResultActivity extends AppCompatActivity {

    private AirQualityResult result;
    private View viewCircle;
    private TextView tvCityCountry, tvPM25, tvPM10, tvLevel, tvRecommendation;
    private Button btnFavorite, btnAlert;
    private DBAireCalidad database;
    private boolean isFavorite = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        result = (AirQualityResult) getIntent().getSerializableExtra("result");
        if (result == null) {
            finish();
            return;
        }

        database = new DBAireCalidad(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        viewCircle = findViewById(R.id.viewCircle);
        tvCityCountry = findViewById(R.id.tvCityCountry);
        tvPM25 = findViewById(R.id.tvPM25);
        tvPM10 = findViewById(R.id.tvPM10);
        tvLevel = findViewById(R.id.tvLevel);
        tvRecommendation = findViewById(R.id.tvRecommendation);
        btnFavorite = findViewById(R.id.btnFavorite);
        btnAlert = findViewById(R.id.btnAlert);

        displayResult();
        checkFavoriteStatus();

        btnFavorite.setOnClickListener(v -> toggleFavorite());

        btnAlert.setOnClickListener(v -> {
            Intent intent = new Intent(ResultActivity.this, AlertsActivity.class);
            intent.putExtra("city", result.getCity());
            intent.putExtra("country", result.getCountry());
            startActivity(intent);
        });
    }

    private void displayResult() {
        tvCityCountry.setText(result.getCity() + ", " + result.getCountry());
        tvPM25.setText(String.format("PM2.5: %.1f μg/m³", result.getPm25()));
        tvPM10.setText(String.format("PM10: %.1f μg/m³", result.getPm10()));
        tvLevel.setText("Nivel: " + result.getLevel().getDescription());
        tvRecommendation.setText(result.getLevel().getRecommendation());

        AirQualityLevel level = result.getLevel();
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

    private void checkFavoriteStatus() {
        new Thread(() -> {
            FavoriteItem favorite = database.obtenerFavoritoPorCiudad(result.getCity(), result.getCountry());
            runOnUiThread(() -> {
                isFavorite = favorite != null;
                updateFavoriteButton();
            });
        }).start();
    }

    private void toggleFavorite() {
        new Thread(() -> {
            if (isFavorite) {
                database.eliminarFavorito(result.getCity(), result.getCountry());
                runOnUiThread(() -> {
                    isFavorite = false;
                    updateFavoriteButton();
                    Toast.makeText(this, getString(R.string.remove_from_favorites), Toast.LENGTH_SHORT).show();
                });
            } else {
                FavoriteItem item = new FavoriteItem();
                item.setCity(result.getCity());
                item.setCountry(result.getCountry());
                item.setAddedDate(System.currentTimeMillis());
                database.insertarFavorito(item);
                runOnUiThread(() -> {
                    isFavorite = true;
                    updateFavoriteButton();
                    Toast.makeText(this, getString(R.string.add_to_favorites), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private void updateFavoriteButton() {
        if (isFavorite) {
            btnFavorite.setText(getString(R.string.remove_from_favorites));
        } else {
            btnFavorite.setText(getString(R.string.add_to_favorites));
        }
    }

}


