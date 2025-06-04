package com.project.couple_app.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.project.couple_app.R;
import com.project.couple_app.databinding.ActivitySettingsBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.models.Couple;
import com.project.couple_app.utils.NotificationHelper;
import com.project.couple_app.utils.SharedPrefManager;

public class SettingsActivity extends AppCompatActivity {
    
    private ActivitySettingsBinding binding;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.settings);
        
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new SettingsFragment())
                    .commit();
        }
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    public static class SettingsFragment extends PreferenceFragmentCompat {
        
        private SharedPrefManager prefManager;
        private NotificationHelper notificationHelper;
        private FirebaseHelper firebaseHelper;
        
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.preferences, rootKey);
            
            prefManager = SharedPrefManager.getInstance(requireContext());
            notificationHelper = new NotificationHelper(requireContext());
            firebaseHelper = FirebaseHelper.getInstance(requireContext());
            
            setupPreferences();
        }
        
        private void setupPreferences() {
            // Someone Time preference (display only)
            Preference someoneTimePref = findPreference("someone_time");
            if (someoneTimePref != null) {
                String someoneTime = prefManager.getSomeoneTime();
                if (someoneTime != null) {
                    someoneTimePref.setSummary(someoneTime);
                } else {
                    someoneTimePref.setSummary(getString(R.string.not_set_yet));
                }
                someoneTimePref.setEnabled(false); // Cannot be changed
            }
            
            // Notification switch
            SwitchPreferenceCompat notificationSwitch = findPreference("notifications_enabled");
            if (notificationSwitch != null) {
                notificationSwitch.setChecked(prefManager.isNotificationEnabled());
                notificationSwitch.setOnPreferenceChangeListener((preference, newValue) -> {
                    boolean enabled = (boolean) newValue;
                    prefManager.setNotificationEnabled(enabled);
                    
                    if (enabled) {
                        String someoneTime = prefManager.getSomeoneTime();
                        if (someoneTime != null) {
                            notificationHelper.scheduleDailyNotification(someoneTime);
                        }
                    } else {
                        notificationHelper.cancelDailyNotification();
                    }
                    
                    return true;
                });
            }
            
            // Account info
            Preference accountPref = findPreference("account_info");
            if (accountPref != null) {
                String userName = prefManager.getUserName();
                accountPref.setSummary(userName);
            }
            
            // Connection info
            Preference connectionPref = findPreference("connection_info");
            if (connectionPref != null) {
                long connectionDate = prefManager.getConnectionDate();
                if (connectionDate > 0) {
                    String dateStr = com.project.couple_app.utils.DateUtils.formatDate(connectionDate);
                    connectionPref.setSummary(getString(R.string.connected_since_format, dateStr));
                }
            }
            
            // Disconnect preference
            Preference disconnectPref = findPreference("disconnect");
            if (disconnectPref != null) {
                disconnectPref.setOnPreferenceClickListener(preference -> {
                    showDisconnectDialog();
                    return true;
                });
            }
            
            // About preference
            Preference aboutPref = findPreference("about");
            if (aboutPref != null) {
                aboutPref.setSummary(getString(R.string.version));
            }
        }
        
        private void showDisconnectDialog() {
            new AlertDialog.Builder(requireContext())
                    .setTitle(getString(R.string.disconnect_title))
                    .setMessage(getString(R.string.disconnect_message))
                    .setPositiveButton(getString(R.string.disconnect_confirm), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            disconnect();
                        }
                    })
                    .setNegativeButton(getString(R.string.cancel), null)
                    .show();
        }
        
        private void disconnect() {
            // Clear local data
            prefManager.disconnect();
            notificationHelper.cancelDailyNotification();
            
            // Navigate to couple connect screen
            Intent intent = new Intent(requireContext(), CoupleConnectActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            
            Toast.makeText(requireContext(), getString(R.string.disconnected_successfully), Toast.LENGTH_SHORT).show();
        }
    }
}