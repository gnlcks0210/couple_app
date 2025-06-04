package com.project.couple_app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.project.couple_app.MainActivity;
import com.project.couple_app.databinding.ActivitySplashBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.utils.SharedPrefManager;

public class SplashActivity extends AppCompatActivity {
    
    private ActivitySplashBinding binding;
    private static final int SPLASH_DELAY = 2000; // 2 seconds
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        // Initialize Firebase and check authentication
        initializeApp();
    }
    
    private void initializeApp() {
        FirebaseHelper firebaseHelper = FirebaseHelper.getInstance();
        
        firebaseHelper.signInAnonymously(new FirebaseHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                checkUserConnection();
            }
            
            @Override
            public void onFailure(String error) {
                // Even if sign in fails, proceed to check connection
                checkUserConnection();
            }
        });
    }
    
    private void checkUserConnection() {
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                SharedPrefManager prefManager = SharedPrefManager.getInstance(SplashActivity.this);
                
                Intent intent;
                if (prefManager.isConnected()) {
                    // User is connected to a couple, go to main screen
                    intent = new Intent(SplashActivity.this, MainActivity.class);
                } else {
                    // User needs to connect first
                    intent = new Intent(SplashActivity.this, CoupleConnectActivity.class);
                }
                
                startActivity(intent);
                finish();
            }
        }, SPLASH_DELAY);
    }
}