package com.example.as_airecalidad;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.as_airecalidad.api.ApiClient;
import com.example.as_airecalidad.api.OpenMeteoAirService;
import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.FavoriteItem;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.AirQualityResponse;
import com.example.as_airecalidad.model.AirQualityLevel;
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

public class FavoritesActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private FavoritesAdapter adapter;
    private DBAireCalidad database;
    private Map<Long, AirQualityResult> airQualityCache = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.favorites));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        database = new DBAireCalidad(this);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tvEmpty);

        adapter = new FavoritesAdapter(new ArrayList<>());
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadFavorites();
    }

    private void loadFavorites() {
        new Thread(() -> {
            ArrayList<FavoriteItem> favoritesList = database.obtenerFavoritos();
            runOnUiThread(() -> {
                if (favoritesList.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    adapter.updateList(favoritesList);
                    // Consultar calidad del aire para cada favorito
                    for (FavoriteItem item : favoritesList) {
                        fetchAirQuality(item);
                    }
                }
            });
        }).start();
    }

    private void fetchAirQuality(FavoriteItem favorite) {
        final String countryCode;
        if (favorite.getCountry() != null) {
            CountryHelper.Country countryObj = CountryHelper.getCountryByName(favorite.getCountry());
            countryCode = countryObj != null ? countryObj.getCode() : "BO";
        } else {
            countryCode = "BO";
        }

        CityCoordinates.getCoordinates(favorite.getCity(), countryCode, new CityCoordinates.CoordinatesCallback() {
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
                                airQualityCache.put(favorite.getId(), result);
                                adapter.notifyItemChanged(adapter.getPositionForId(favorite.getId()));
                            }
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<AirQualityResponse> call, Throwable t) {
                        // Silently fail, will show "Sin datos" in UI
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
            loadFavorites();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.ViewHolder> {
        private List<FavoriteItem> favoritesList;

        public FavoritesAdapter(List<FavoriteItem> favoritesList) {
            this.favoritesList = favoritesList;
        }

        public void updateList(List<FavoriteItem> newList) {
            this.favoritesList = newList;
            notifyDataSetChanged();
        }

        public int getPositionForId(long id) {
            for (int i = 0; i < favoritesList.size(); i++) {
                if (favoritesList.get(i).getId() == id) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_favorite, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            FavoriteItem item = favoritesList.get(position);
            AirQualityResult airQuality = airQualityCache.get(item.getId());
            holder.bind(item, airQuality);
        }

        @Override
        public int getItemCount() {
            return favoritesList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            private View viewIndicator;
            private TextView tvCityDate;
            private TextView tvPM25Level;
            private TextView tvStatus;
            private ImageButton btnMore;

            public ViewHolder(View itemView) {
                super(itemView);
                viewIndicator = itemView.findViewById(R.id.viewIndicator);
                tvCityDate = itemView.findViewById(R.id.tvCityDate);
                tvPM25Level = itemView.findViewById(R.id.tvPM25Level);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                btnMore = itemView.findViewById(R.id.btnMore);
            }

            public void bind(FavoriteItem item, AirQualityResult airQuality) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                String dateStr = sdf.format(new Date(item.getAddedDate()));
                tvCityDate.setText(item.getCity() + " – " + dateStr);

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

                itemView.setOnClickListener(v -> {
                    if (airQuality != null) {
                        Intent intent = new Intent(FavoritesActivity.this, FavoriteDetailActivity.class);
                        intent.putExtra("favorite_id", item.getId());
                        intent.putExtra("air_quality", airQuality);
                        intent.putExtra("edit_mode", false);
                        startActivityForResult(intent, 100);
                    } else {
                        Toast.makeText(FavoritesActivity.this, "Esperando datos de calidad del aire...", Toast.LENGTH_SHORT).show();
                    }
                });

                btnMore.setOnClickListener(v -> {
                    PopupMenu popup = new PopupMenu(FavoritesActivity.this, btnMore);
                    popup.getMenu().add(0, 1, 0, getString(R.string.details));
                    popup.getMenu().add(0, 2, 0, getString(R.string.edit));
                    popup.getMenu().add(0, 3, 0, getString(R.string.delete));
                    
                    popup.setOnMenuItemClickListener(menuItem -> {
                        int id = menuItem.getItemId();
                        if (id == 1) {
                            Intent intent = new Intent(FavoritesActivity.this, FavoriteDetailActivity.class);
                            intent.putExtra("favorite_id", item.getId());
                            if (airQuality != null) {
                                intent.putExtra("air_quality", airQuality);
                            }
                            intent.putExtra("edit_mode", false);
                            startActivityForResult(intent, 100);
                        } else if (id == 2) {
                            Intent intent = new Intent(FavoritesActivity.this, FavoriteDetailActivity.class);
                            intent.putExtra("favorite_id", item.getId());
                            if (airQuality != null) {
                                intent.putExtra("air_quality", airQuality);
                            }
                            intent.putExtra("edit_mode", true);
                            startActivityForResult(intent, 100);
                        } else if (id == 3) {
                            new androidx.appcompat.app.AlertDialog.Builder(FavoritesActivity.this)
                                .setTitle(getString(R.string.delete))
                                .setMessage(getString(R.string.confirm_delete))
                                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                                    new Thread(() -> {
                                        boolean success = database.eliminarFavoritoPorId(item.getId());
                                        runOnUiThread(() -> {
                                            if (success) {
                                                airQualityCache.remove(item.getId());
                                                Toast.makeText(FavoritesActivity.this, getString(R.string.deleted_successfully), Toast.LENGTH_SHORT).show();
                                                loadFavorites();
                                            } else {
                                                Toast.makeText(FavoritesActivity.this, getString(R.string.error_deleting), Toast.LENGTH_SHORT).show();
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
