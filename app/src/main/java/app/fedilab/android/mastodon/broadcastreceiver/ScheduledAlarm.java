package app.fedilab.android.mastodon.broadcastreceiver;
/* Copyright 2026 Thomas Schneider
 *
 * This file is a part of Fedilab
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation; either version 3 of the
 * License, or (at your option) any later version.
 *
 * Fedilab is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Fedilab; if not,
 * see <http://www.gnu.org/licenses>. */

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.jobs.ScheduleBoostWorker;
import app.fedilab.android.mastodon.jobs.ScheduleThreadWorker;

public class ScheduledAlarm extends BroadcastReceiver {

    private static final String ARG_WORK_NAME = "ARG_WORK_NAME";
    private static final String ARG_INPUT_DATA = "ARG_INPUT_DATA";

    /**
     * Schedule a worker with WorkManager and an exact alarm when allowed
     *
     * @param context     Context
     * @param workName    String - unique name of the work
     * @param inputData   Data - worker input
     * @param delayToPass long - delay in milliseconds
     * @return UUID of the work
     */
    public static UUID schedule(Context context, String workName, Data inputData, long delayToPass) {
        OneTimeWorkRequest oneTimeWorkRequest = workRequest(workName, inputData)
                .setInitialDelay(delayToPass, TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, oneTimeWorkRequest);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms())) {
            return oneTimeWorkRequest.getId();
        }
        Bundle inputBundle = new Bundle();
        for (Map.Entry<String, Object> entry : inputData.getKeyValueMap().entrySet()) {
            if (entry.getValue() instanceof String) {
                inputBundle.putString(entry.getKey(), (String) entry.getValue());
            }
        }
        Intent intent = new Intent(context, ScheduledAlarm.class);
        intent.putExtra(ARG_WORK_NAME, workName);
        intent.putExtra(ARG_INPUT_DATA, inputBundle);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, workName.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        long time = System.currentTimeMillis() + delayToPass;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, time, pendingIntent);
        }
        return oneTimeWorkRequest.getId();
    }

    private static OneTimeWorkRequest.Builder workRequest(String workName, Data inputData) {
        if (workName.startsWith(Helper.WORKER_SCHEDULED_BOOST)) {
            return new OneTimeWorkRequest.Builder(ScheduleBoostWorker.class).setInputData(inputData).addTag(Helper.WORKER_SCHEDULED_STATUSES);
        }
        return new OneTimeWorkRequest.Builder(ScheduleThreadWorker.class).setInputData(inputData).addTag(Helper.WORKER_SCHEDULED_STATUSES);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String workName = intent.getStringExtra(ARG_WORK_NAME);
        Bundle inputBundle = intent.getBundleExtra(ARG_INPUT_DATA);
        if (workName == null || inputBundle == null) {
            return;
        }
        PendingResult pendingResult = goAsync();
        new Thread(() -> {
            try {
                WorkManager workManager = WorkManager.getInstance(context);
                List<WorkInfo> workInfos = workManager.getWorkInfosForUniqueWork(workName).get();
                boolean waiting = false;
                for (WorkInfo workInfo : workInfos) {
                    if (workInfo.getState() == WorkInfo.State.ENQUEUED) {
                        waiting = true;
                        break;
                    }
                }
                if (!waiting) {
                    return;
                }
                Data.Builder dataBuilder = new Data.Builder();
                for (String key : inputBundle.keySet()) {
                    dataBuilder.putString(key, inputBundle.getString(key));
                }
                OneTimeWorkRequest oneTimeWorkRequest = workRequest(workName, dataBuilder.build())
                        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                        .build();
                workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, oneTimeWorkRequest);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                pendingResult.finish();
            }
        }).start();
    }
}
