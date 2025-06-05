package com.project.couple_app;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.project.couple_app.databinding.ActivityMainBinding;
import com.project.couple_app.fragments.HomeFragment;
import com.project.couple_app.fragments.CalendarFragment;
import com.project.couple_app.fragments.SettingsFragment;

public class MainActivity extends AppCompatActivity {
    
    private ActivityMainBinding binding;
    private Fragment homeFragment;
    private Fragment calendarFragment;
    private Fragment settingsFragment;
    private Fragment activeFragment;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        setSupportActionBar(binding.toolbar);
        
        setupFragments();
        setupBottomNavigation();
    }
    
    private void setupFragments() {
        homeFragment = new HomeFragment();
        calendarFragment = new CalendarFragment();
        settingsFragment = new SettingsFragment();
        
        // Add all fragments initially and hide non-active ones
        getSupportFragmentManager().beginTransaction()
                .add(R.id.fragmentContainer, settingsFragment, "settings").hide(settingsFragment)
                .add(R.id.fragmentContainer, calendarFragment, "calendar").hide(calendarFragment)
                .add(R.id.fragmentContainer, homeFragment, "home")
                .commit();
        
        activeFragment = homeFragment;
    }
    
    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.navigation_home);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            
            if (itemId == R.id.navigation_home) {
                switchFragment(homeFragment);
                getSupportActionBar().setTitle(R.string.couple_app);
                return true;
            } else if (itemId == R.id.navigation_calendar) {
                switchFragment(calendarFragment);
                getSupportActionBar().setTitle(R.string.navigation_calendar);
                return true;
            } else if (itemId == R.id.navigation_settings) {
                switchFragment(settingsFragment);
                getSupportActionBar().setTitle(R.string.settings);
                return true;
            }
            
            return false;
        });
    }
    
    private void switchFragment(Fragment fragment) {
        if (fragment != activeFragment) {
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            transaction.hide(activeFragment).show(fragment).commit();
            activeFragment = fragment;
        }
    }
}