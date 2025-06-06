package com.project.couple_app.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.project.couple_app.utils.NotificationHelper;
import com.project.couple_app.utils.SharedPrefManager;

public class MidnightRefreshReceiver extends BroadcastReceiver {
    public static final String ACTION_MIDNIGHT_REFRESH = "com.project.couple_app.MIDNIGHT_REFRESH";
    
    @Override
    public void onReceive(Context context, Intent intent) {
        // Save the last refresh date
        SharedPrefManager prefManager = SharedPrefManager.getInstance(context);
        prefManager.saveLastRefreshDate(System.currentTimeMillis());
        
        // Send local broadcast to notify active fragments
        Intent localIntent = new Intent(ACTION_MIDNIGHT_REFRESH);
        LocalBroadcastManager.getInstance(context).sendBroadcast(localIntent);
        
        // Schedule next midnight refresh
        NotificationHelper notificationHelper = new NotificationHelper(context);
        notificationHelper.scheduleMidnightRefresh();
    }
}