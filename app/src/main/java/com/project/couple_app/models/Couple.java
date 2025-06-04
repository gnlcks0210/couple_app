package com.project.couple_app.models;

import java.util.HashMap;
import java.util.Map;

public class Couple {
    private String coupleId;
    private String connectionCode;
    private Map<String, User> users;
    private long connectedDate;
    private String someoneTime; // Notification time in HH:mm format
    
    public Couple() {
        users = new HashMap<>();
    }
    
    public Couple(String coupleId, String connectionCode, long connectedDate) {
        this.coupleId = coupleId;
        this.connectionCode = connectionCode;
        this.connectedDate = connectedDate;
        this.users = new HashMap<>();
    }
    
    public static class User {
        private String userId;
        private String name;
        private String email;
        private boolean hasAnsweredToday;
        
        public User() {
        }
        
        public User(String userId, String name, String email) {
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.hasAnsweredToday = false;
        }
        
        public String getUserId() {
            return userId;
        }
        
        public void setUserId(String userId) {
            this.userId = userId;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
        
        public String getEmail() {
            return email;
        }
        
        public void setEmail(String email) {
            this.email = email;
        }
        
        public boolean isHasAnsweredToday() {
            return hasAnsweredToday;
        }
        
        public void setHasAnsweredToday(boolean hasAnsweredToday) {
            this.hasAnsweredToday = hasAnsweredToday;
        }
    }
    
    public String getCoupleId() {
        return coupleId;
    }
    
    public void setCoupleId(String coupleId) {
        this.coupleId = coupleId;
    }
    
    public String getConnectionCode() {
        return connectionCode;
    }
    
    public void setConnectionCode(String connectionCode) {
        this.connectionCode = connectionCode;
    }
    
    public Map<String, User> getUsers() {
        return users;
    }
    
    public void setUsers(Map<String, User> users) {
        this.users = users;
    }
    
    public long getConnectedDate() {
        return connectedDate;
    }
    
    public void setConnectedDate(long connectedDate) {
        this.connectedDate = connectedDate;
    }
    
    public String getSomeoneTime() {
        return someoneTime;
    }
    
    public void setSomeoneTime(String someoneTime) {
        this.someoneTime = someoneTime;
    }
    
    public int getDaysSinceConnection() {
        long currentTime = System.currentTimeMillis();
        long diffInMillis = currentTime - connectedDate;
        return (int) (diffInMillis / (1000 * 60 * 60 * 24)) + 1;
    }
}