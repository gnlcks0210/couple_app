package com.project.couple_app.utils;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;

public class SharedPrefManager {
    private static final String PREF_NAME = "CoupleAppPrefs";
    private static final String KEY_COUPLE_ID = "couple_id";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_SOMEONE_TIME = "someone_time";
    private static final String KEY_NOTIFICATION_ENABLED = "notification_enabled";
    private static final String KEY_IS_CONNECTED = "is_connected";
    private static final String KEY_CONNECTION_DATE = "connection_date";
    private static final String KEY_LAST_REFRESH_DATE = "last_refresh_date";
    private static final String KEY_LAST_CHECKED_DATE = "last_checked_date";
    
    private static SharedPrefManager instance;
    private SharedPreferences sharedPreferences;
    private SharedPreferences.Editor editor;
    
    private SharedPrefManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();
    }
    
    public static synchronized SharedPrefManager getInstance(Context context) {
        if (instance == null) {
            instance = new SharedPrefManager(context);
        }
        return instance;
    }
    
    public void saveCoupleInfo(String coupleId, String userId, String userName, long connectionDate) {
        editor.putString(KEY_COUPLE_ID, coupleId);
        editor.putString(KEY_USER_ID, userId);
        editor.putString(KEY_USER_NAME, userName);
        editor.putLong(KEY_CONNECTION_DATE, connectionDate);
        editor.putBoolean(KEY_IS_CONNECTED, true);
        editor.apply();
    }
    
    public void saveSomeoneTime(String time) {
        editor.putString(KEY_SOMEONE_TIME, time);
        editor.apply();
    }
    
    public void setNotificationEnabled(boolean enabled) {
        editor.putBoolean(KEY_NOTIFICATION_ENABLED, enabled);
        editor.apply();
    }
    
    public String getCoupleId() {
        return sharedPreferences.getString(KEY_COUPLE_ID, null);
    }
    
    public String getUserId() {
        return sharedPreferences.getString(KEY_USER_ID, null);
    }
    
    public String getOrCreateLocalUserId() {
        String userId = sharedPreferences.getString(KEY_USER_ID, null);
        if (userId == null) {
            userId = UUID.randomUUID().toString();
            editor.putString(KEY_USER_ID, userId);
            editor.apply();
        }
        return userId;
    }
    
    public String getUserName() {
        return sharedPreferences.getString(KEY_USER_NAME, "");
    }
    
    public String getSomeoneTime() {
        return sharedPreferences.getString(KEY_SOMEONE_TIME, null);
    }
    
    public boolean isNotificationEnabled() {
        return sharedPreferences.getBoolean(KEY_NOTIFICATION_ENABLED, true);
    }
    
    public boolean isConnected() {
        return sharedPreferences.getBoolean(KEY_IS_CONNECTED, false);
    }
    
    public long getConnectionDate() {
        return sharedPreferences.getLong(KEY_CONNECTION_DATE, 0);
    }
    
    public void saveLastRefreshDate(long timestamp) {
        editor.putLong(KEY_LAST_REFRESH_DATE, timestamp);
        editor.apply();
    }
    
    public long getLastRefreshDate() {
        return sharedPreferences.getLong(KEY_LAST_REFRESH_DATE, 0);
    }
    
    public void saveLastCheckedDate(String date) {
        editor.putString(KEY_LAST_CHECKED_DATE, date);
        editor.apply();
    }
    
    public String getLastCheckedDate() {
        return sharedPreferences.getString(KEY_LAST_CHECKED_DATE, "");
    }
    
    public void clearAll() {
        editor.clear();
        editor.apply();
    }
    
    public void disconnect() {
        editor.remove(KEY_COUPLE_ID);
        editor.remove(KEY_USER_ID);
        editor.remove(KEY_USER_NAME);
        editor.remove(KEY_IS_CONNECTED);
        editor.remove(KEY_CONNECTION_DATE);
        editor.remove(KEY_SOMEONE_TIME);
        editor.apply();
    }
}