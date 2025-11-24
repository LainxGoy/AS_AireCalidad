package com.example.as_airecalidad;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.HistoryItem;
import com.example.as_airecalidad.model.AirQualityLevel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private HistoryAdapter adapter;
    private DBAireCalidad database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(getString(R.string.history));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        database = new DBAireCalidad(this);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty = findViewById(R.id.tvEmpty);

        adapter = new HistoryAdapter(new ArrayList<>());
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadHistory();
    }

    private void loadHistory() {
        new Thread(() -> {
            ArrayList<HistoryItem> historyList = database.obtenerHistorial();
            runOnUiThread(() -> {
                if (historyList.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                    adapter.updateList(historyList);
                }
            });
        }).start();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private List<HistoryItem> historyList;

        public HistoryAdapter(List<HistoryItem> historyList) {
            this.historyList = historyList;
        }

        public void updateList(List<HistoryItem> newList) {
            this.historyList = newList;
            notifyDataSetChanged();
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            HistoryItem item = historyList.get(position);
            holder.bind(item);
        }

        @Override
        public int getItemCount() {
            return historyList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            private View viewIndicator;
            private TextView tvCityDate, tvPM25Level;

            public ViewHolder(View itemView) {
                super(itemView);
                viewIndicator = itemView.findViewById(R.id.viewIndicator);
                tvCityDate = itemView.findViewById(R.id.tvCityDate);
                tvPM25Level = itemView.findViewById(R.id.tvPM25Level);
            }

            public void bind(HistoryItem item) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                String dateStr = sdf.format(new Date(item.getTimestamp()));
                tvCityDate.setText(item.getCity() + " – " + dateStr);
                tvPM25Level.setText(String.format("PM2.5: %.1f – Nivel: %s", item.getPm25(), item.getLevel()));

                AirQualityLevel level = AirQualityLevel.fromPM25(item.getPm25());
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
            }
        }
    }
}


