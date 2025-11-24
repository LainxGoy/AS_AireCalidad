package com.example.as_airecalidad.util;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.as_airecalidad.worker.AlertWorker;

import java.util.concurrent.TimeUnit;

public class WorkManagerUtil {
    private static final String ALERT_WORK_NAME = "alert_work";

    public static void scheduleAlertWork(Context context) {
        Constraints constraints = new Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build();

        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
            AlertWorker.class,
            30,
            TimeUnit.MINUTES
        )
        .setConstraints(constraints)
        .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            ALERT_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        );
    }

    public static void cancelAlertWork(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(ALERT_WORK_NAME);
    }
}



