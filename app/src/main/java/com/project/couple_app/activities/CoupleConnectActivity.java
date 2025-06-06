package com.project.couple_app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.project.couple_app.MainActivity;
import com.project.couple_app.R;
import com.project.couple_app.databinding.ActivityCoupleConnectBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.models.Couple;
import com.project.couple_app.utils.SharedPrefManager;

public class CoupleConnectActivity extends AppCompatActivity {
    
    private ActivityCoupleConnectBinding binding;
    private FirebaseHelper firebaseHelper;
    private SharedPrefManager prefManager;
    private String generatedCode = "";
    
    // Real-time partner connection detection
    private DatabaseReference coupleRef;
    private ValueEventListener partnerListener;
    private View waitingView;
    private String currentCoupleId;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCoupleConnectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        firebaseHelper = FirebaseHelper.getInstance(this);
        prefManager = SharedPrefManager.getInstance(this);
        
        setupTabs();
        setupGenerateCodeView();
        setupEnterCodeView();
    }
    
    private void setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    binding.generateCodeLayout.setVisibility(View.VISIBLE);
                    binding.enterCodeLayout.setVisibility(View.GONE);
                } else {
                    binding.generateCodeLayout.setVisibility(View.GONE);
                    binding.enterCodeLayout.setVisibility(View.VISIBLE);
                }
            }
            
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}
            
            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }
    
    private void setupGenerateCodeView() {
        binding.generateButton.setOnClickListener(v -> {
            String userName = binding.userNameInput.getText().toString().trim();
            if (userName.isEmpty()) {
                binding.userNameInputLayout.setError(getString(R.string.please_enter_your_name));
                return;
            }
            
            binding.generateButton.setEnabled(false);
            binding.progressBar.setVisibility(View.VISIBLE);
            
            firebaseHelper.createCouple(userName, new FirebaseHelper.DataCallback<Couple>() {
                @Override
                public void onSuccess(Couple couple) {
                    generatedCode = couple.getConnectionCode();
                    binding.generatedCodeText.setText(generatedCode);
                    binding.generatedCodeLayout.setVisibility(View.VISIBLE);
                    binding.progressBar.setVisibility(View.GONE);
                    
                    // Save couple info
                    prefManager.saveCoupleInfo(
                            couple.getCoupleId(),
                            firebaseHelper.getCurrentUserId(),
                            userName,
                            couple.getConnectedDate()
                    );
                    
                    // Start listening for partner to join
                    currentCoupleId = couple.getCoupleId();
                    startListeningForPartner();
                }
                
                @Override
                public void onFailure(String error) {
                    binding.generateButton.setEnabled(true);
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(CoupleConnectActivity.this, 
                            getString(R.string.error_loading_data, error), Toast.LENGTH_LONG).show();
                }
            });
        });
        
        binding.shareCodeButton.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, 
                    getString(R.string.share_code_message, generatedCode));
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_code)));
        });
    }
    
    private void setupEnterCodeView() {
        // Set up the 6 digit code input
        TextWatcher codeWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() == 1 && count == 1) {
                    // Move to next input
                    View currentView = getCurrentFocus();
                    if (currentView == binding.code1) binding.code2.requestFocus();
                    else if (currentView == binding.code2) binding.code3.requestFocus();
                    else if (currentView == binding.code3) binding.code4.requestFocus();
                    else if (currentView == binding.code4) binding.code5.requestFocus();
                    else if (currentView == binding.code5) binding.code6.requestFocus();
                }
            }
            
            @Override
            public void afterTextChanged(Editable s) {
                checkCodeComplete();
            }
        };
        
        binding.code1.addTextChangedListener(codeWatcher);
        binding.code2.addTextChangedListener(codeWatcher);
        binding.code3.addTextChangedListener(codeWatcher);
        binding.code4.addTextChangedListener(codeWatcher);
        binding.code5.addTextChangedListener(codeWatcher);
        binding.code6.addTextChangedListener(codeWatcher);
        
        binding.joinButton.setOnClickListener(v -> joinWithCode());
    }
    
    private void checkCodeComplete() {
        String code = binding.code1.getText().toString() +
                     binding.code2.getText().toString() +
                     binding.code3.getText().toString() +
                     binding.code4.getText().toString() +
                     binding.code5.getText().toString() +
                     binding.code6.getText().toString();
        
        binding.joinButton.setEnabled(code.length() == 6 && 
                !binding.partnerNameInput.getText().toString().trim().isEmpty());
    }
    
    private void joinWithCode() {
        String partnerName = binding.partnerNameInput.getText().toString().trim();
        if (partnerName.isEmpty()) {
            binding.partnerNameInputLayout.setError(getString(R.string.please_enter_your_name));
            return;
        }
        
        String code = binding.code1.getText().toString() +
                     binding.code2.getText().toString() +
                     binding.code3.getText().toString() +
                     binding.code4.getText().toString() +
                     binding.code5.getText().toString() +
                     binding.code6.getText().toString();
        
        binding.joinButton.setEnabled(false);
        binding.progressBar2.setVisibility(View.VISIBLE);
        
        firebaseHelper.joinCouple(code, partnerName, new FirebaseHelper.DataCallback<Couple>() {
            @Override
            public void onSuccess(Couple couple) {
                // Save couple info
                prefManager.saveCoupleInfo(
                        couple.getCoupleId(),
                        firebaseHelper.getCurrentUserId(),
                        partnerName,
                        couple.getConnectedDate()
                );
                
                // Navigate to main activity
                Intent intent = new Intent(CoupleConnectActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
            
            @Override
            public void onFailure(String error) {
                binding.joinButton.setEnabled(true);
                binding.progressBar2.setVisibility(View.GONE);
                Toast.makeText(CoupleConnectActivity.this, 
                        getString(R.string.error_loading_data, error), Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void startListeningForPartner() {
        // Show waiting view
        binding.waitingView.setVisibility(View.VISIBLE);
        
        // Create reference to couple's users node
        coupleRef = FirebaseDatabase.getInstance()
                .getReference("couples")
                .child(currentCoupleId)
                .child("users");
        
        // Create listener for partner joining
        partnerListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists() && snapshot.getChildrenCount() == 2) {
                    // Partner has joined!
                    String partnerId = null;
                    String partnerName = null;
                    
                    // Find partner's info
                    for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                        String userId = userSnapshot.getKey();
                        if (!userId.equals(firebaseHelper.getCurrentUserId())) {
                            partnerId = userId;
                            partnerName = userSnapshot.child("name").getValue(String.class);
                            break;
                        }
                    }
                    
                    if (partnerId != null && partnerName != null) {
                        // Hide waiting view
                        binding.waitingView.setVisibility(View.GONE);
                        
                        // Remove listener before transitioning
                        if (coupleRef != null && partnerListener != null) {
                            coupleRef.removeEventListener(partnerListener);
                        }
                        
                        // Navigate to main activity
                        Intent intent = new Intent(CoupleConnectActivity.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                }
            }
            
            @Override
            public void onCancelled(DatabaseError error) {
                // Hide waiting view
                binding.waitingView.setVisibility(View.GONE);
                Toast.makeText(CoupleConnectActivity.this, 
                        getString(R.string.error_loading_data, error.getMessage()), 
                        Toast.LENGTH_LONG).show();
            }
        };
        
        // Start listening
        coupleRef.addValueEventListener(partnerListener);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Clean up listener to prevent memory leaks
        if (coupleRef != null && partnerListener != null) {
            coupleRef.removeEventListener(partnerListener);
        }
    }
}