package com.project.couple_app.models;

public class Question {
    private String id;
    private String text;
    private int dayNumber;
    
    public Question() {
    }
    
    public Question(String id, String text, int dayNumber) {
        this.id = id;
        this.text = text;
        this.dayNumber = dayNumber;
    }
    
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getText() {
        return text;
    }
    
    public void setText(String text) {
        this.text = text;
    }
    
    public int getDayNumber() {
        return dayNumber;
    }
    
    public void setDayNumber(int dayNumber) {
        this.dayNumber = dayNumber;
    }
}