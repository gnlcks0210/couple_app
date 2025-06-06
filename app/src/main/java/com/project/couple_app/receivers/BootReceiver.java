package com.project.couple_app.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.project.couple_app.utils.NotificationHelper;
import com.project.couple_app.utils.SharedPrefManager;

public class BootReceiver extends BroadcastReceiver {
    
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPrefManager prefManager = SharedPrefManager.getInstance(context);
            NotificationHelper notificationHelper = new NotificationHelper(context);
            
            // Reschedule midnight refresh
            notificationHelper.scheduleMidnightRefresh();
            
            // Reschedule someone time notification if enabled
            String someoneTime = prefManager.getSomeoneTime();
            if (someoneTime != null && prefManager.isNotificationEnabled()) {
                notificationHelper.scheduleDailyNotification(someoneTime);
            }
        }
    }
}