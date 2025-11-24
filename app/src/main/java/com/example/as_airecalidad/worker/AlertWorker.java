package com.example.as_airecalidad.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.as_airecalidad.R;
import com.example.as_airecalidad.api.ApiClient;
import com.example.as_airecalidad.api.OpenMeteoAirService;
import com.example.as_airecalidad.database.DBAireCalidad;
import com.example.as_airecalidad.model.AlertItem;
import com.example.as_airecalidad.model.AirQualityLevel;
import com.example.as_airecalidad.model.AirQualityResult;
import com.example.as_airecalidad.model.AirQualityResponse;
import com.example.as_airecalidad.util.AirQualityParser;
import com.example.as_airecalidad.util.CityCoordinates;
import com.example.as_airecalidad.util.CountryHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Response;

public class AlertWorker extends Worker {

    public AlertWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        DBAireCalidad database = new DBAireCalidad(getApplicationContext());
        ArrayList<AlertItem> activeAlerts = database.obtenerAlertasActivas();

        if (activeAlerts.isEmpty()) {
            return Result.success();
        }

        createNotificationChannel();

        OpenMeteoAirService service = ApiClient.getService();
        CountDownLatch latch = new CountDownLatch(activeAlerts.size());

        for (AlertItem alert : activeAlerts) {
            String countryCode = "BO";
            if (alert.getCountry() != null) {
                CountryHelper.Country countryObj = CountryHelper.getCountryByName(alert.getCountry());
                countryCode = countryObj.getCode();
            }
            
            CityCoordinates coordinates = CityCoordinates.getCoordinatesSync(alert.getCity(), countryCode);
            if (coordinates == null) {
                latch.countDown();
                continue;
            }
            
            CountryHelper.Country countryObj = CountryHelper.getCountryByCode(countryCode);
            retrofit2.Call<AirQualityResponse> call = service.getAirQuality(
                coordinates.getLatitude(),
                coordinates.getLongitude(),
                "pm2_5,pm10,us_aqi",
                countryObj.getTimezone()
            );
            
            try {
                retrofit2.Response<AirQualityResponse> response = call.execute();
                if (response.isSuccessful() && response.body() != null) {
                    AirQualityResult result = AirQualityParser.parseResponse(
                        response.body(),
                        coordinates.getName(),
                        countryObj.getName()
                    );

                    if (result != null) {
                        checkAndNotify(alert, result);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                latch.countDown();
            }
        }

        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            return Result.retry();
        }

        return Result.success();
    }

    private void checkAndNotify(AlertItem alert, AirQualityResult result) {
        AirQualityLevel currentLevel = result.getLevel();
        boolean meetsThreshold = false;

        if ("DANINO".equals(alert.getThreshold())) {
            meetsThreshold = currentLevel.getSeverity() >= AirQualityLevel.DANINO.getSeverity();
        } else if ("MUY_DANINO".equals(alert.getThreshold())) {
            meetsThreshold = currentLevel.getSeverity() >= AirQualityLevel.MUY_DANINO.getSeverity();
        }

        if (meetsThreshold) {
            String currentLevelDesc = currentLevel.getDescription();
            String lastNotified = alert.getLastNotifiedLevel();
            boolean shouldNotify = false;
            
            if (lastNotified == null || lastNotified.isEmpty()) {
                shouldNotify = true;
            } else if (!currentLevelDesc.equals(lastNotified)) {
                shouldNotify = true;
            }
            
            if (shouldNotify) {
                showNotification(alert, result);
                DBAireCalidad database = new DBAireCalidad(getApplicationContext());
                alert.setLastNotifiedLevel(currentLevelDesc);
                database.actualizarAlerta(alert);
            }
        } else {
            DBAireCalidad database = new DBAireCalidad(getApplicationContext());
            if (alert.getLastNotifiedLevel() != null) {
                alert.setLastNotifiedLevel(null);
                database.actualizarAlerta(alert);
            }
        }
    }

    private void showNotification(AlertItem alert, AirQualityResult result) {
        NotificationManager notificationManager = getApplicationContext()
            .getSystemService(NotificationManager.class);

        String message = String.format(
            "La calidad del aire en %s ahora es %s. %s",
            alert.getCity(),
            result.getLevel().getDescription(),
            result.getLevel().getRecommendation()
        );

        int iconId = R.drawable.ic_alert;
        try {
            getApplicationContext().getResources().getDrawable(iconId);
        } catch (Exception e) {
            iconId = android.R.drawable.ic_dialog_alert;
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
            getApplicationContext(),
            getApplicationContext().getString(R.string.notification_channel)
        )
        .setSmallIcon(iconId)
        .setContentTitle(getApplicationContext().getString(R.string.notification_title))
        .setContentText(message)
        .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        notificationManager.notify((int) (alert.getId() % Integer.MAX_VALUE), builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                getApplicationContext().getString(R.string.notification_channel),
                getApplicationContext().getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notificaciones sobre alertas de calidad del aire");

            NotificationManager notificationManager = getApplicationContext()
                .getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }
}

