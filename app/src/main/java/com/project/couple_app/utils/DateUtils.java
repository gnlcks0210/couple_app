package com.project.couple_app.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class DateUtils {
    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final String TIME_FORMAT = "HH:mm";
    private static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    
    public static String getCurrentDate() {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
        return sdf.format(new Date());
    }
    
    public static String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
    
    public static String formatTime(int hour, int minute) {
        return String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
    }
    
    public static String formatDateTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat(DATETIME_FORMAT, Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
    
    public static int getDaysBetween(long startTimestamp, long endTimestamp) {
        long diffInMillis = endTimestamp - startTimestamp;
        return (int) (diffInMillis / (1000 * 60 * 60 * 24));
    }
    
    public static int getDaysSince(long startTimestamp) {
        return getDaysBetween(startTimestamp, System.currentTimeMillis()) + 1;
    }
    
    public static boolean isSameDay(long timestamp1, long timestamp2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTimeInMillis(timestamp1);
        
        Calendar cal2 = Calendar.getInstance();
        cal2.setTimeInMillis(timestamp2);
        
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
    
    public static boolean isToday(long timestamp) {
        return isSameDay(timestamp, System.currentTimeMillis());
    }
    
    public static boolean isPastMidnight() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);
        return hour == 0 && minute < 5; // Within 5 minutes of midnight
    }
    
    public static long getMidnightTimestamp() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.add(Calendar.DAY_OF_MONTH, 1); // Next midnight
        return calendar.getTimeInMillis();
    }
    
    public static long getTimeMillisFromString(String time) {
        // time format: "HH:mm"
        String[] parts = time.split(":");
        if (parts.length != 2) return -1;
        
        try {
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            
            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            
            // If the time has already passed today, schedule for tomorrow
            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }
            
            return calendar.getTimeInMillis();
        } catch (NumberFormatException e) {
            return -1;
        }
    }
    
    public static String getMonthYear(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
    
    public static int getCurrentDayNumber(long connectionDate) {
        return getDaysSince(connectionDate);
    }
    
    public static boolean hasDateChanged(String lastCheckedDate) {
        String currentDate = getCurrentDate();
        return !currentDate.equals(lastCheckedDate);
    }
    
    public static long getNextMidnightTimestamp() {
        return getMidnightTimestamp();
    }
}