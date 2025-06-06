package com.project.couple_app.fragments;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.project.couple_app.R;
import com.project.couple_app.databinding.FragmentHomeBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.models.Answer;
import com.project.couple_app.models.Couple;
import com.project.couple_app.models.Question;
import com.project.couple_app.receivers.MidnightRefreshReceiver;
import com.project.couple_app.utils.DateUtils;
import com.project.couple_app.utils.NotificationHelper;
import com.project.couple_app.utils.SharedPrefManager;

import java.util.List;

public class HomeFragment extends Fragment {
    
    private FragmentHomeBinding binding;
    private FirebaseHelper firebaseHelper;
    private SharedPrefManager prefManager;
    private NotificationHelper notificationHelper;
    
    private Couple currentCouple;
    private Question todayQuestion;
    private boolean hasAnsweredToday = false;
    private boolean partnerHasAnswered = false;
    private Answer myAnswer;
    private Answer partnerAnswer;
    private ValueEventListener partnerAnswerListener;
    private String lastCheckedDate;
    
    private final BroadcastReceiver midnightRefreshReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshDailyQuestion();
        }
    };
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firebaseHelper = FirebaseHelper.getInstance(requireContext());
        prefManager = SharedPrefManager.getInstance(requireContext());
        notificationHelper = new NotificationHelper(requireContext());
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container, 
                           @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupViews();
        loadCoupleData();
    }
    
    @Override
    public void onResume() {
        super.onResume();
        checkDateChange();
        
        // Register midnight refresh receiver
        LocalBroadcastManager.getInstance(requireContext()).registerReceiver(
                midnightRefreshReceiver,
                new IntentFilter(MidnightRefreshReceiver.ACTION_MIDNIGHT_REFRESH)
        );
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // Unregister midnight refresh receiver
        LocalBroadcastManager.getInstance(requireContext()).unregisterReceiver(midnightRefreshReceiver);
    }
    
    private void setupViews() {
        binding.submitButton.setOnClickListener(v -> submitAnswer());
    }
    
    private void loadCoupleData() {
        String coupleId = prefManager.getCoupleId();
        if (coupleId == null) {
            // Should not happen, but handle it
            requireActivity().finish();
            return;
        }
        
        firebaseHelper.getCouple(coupleId, new FirebaseHelper.DataCallback<Couple>() {
            @Override
            public void onSuccess(Couple couple) {
                currentCouple = couple;
                checkAndSetupSomeoneTime();
                loadTodayQuestion();
            }
            
            @Override
            public void onFailure(String error) {
                Toast.makeText(getContext(), "Error loading data: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void loadTodayQuestion() {
        int dayNumber = currentCouple.getDaysSinceConnection();
        if (dayNumber > 100) {
            dayNumber = ((dayNumber - 1) % 100) + 1; // Loop questions after 100 days
        }
        
        binding.dayNumberText.setText("Day " + dayNumber);
        
        firebaseHelper.getQuestion(dayNumber, new FirebaseHelper.DataCallback<Question>() {
            @Override
            public void onSuccess(Question question) {
                todayQuestion = question;
                binding.questionText.setText(question.getText());
                checkTodayAnswers();
            }
            
            @Override
            public void onFailure(String error) {
                Toast.makeText(getContext(), "Error loading question: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void checkTodayAnswers() {
        String today = DateUtils.getCurrentDate();
        String coupleId = currentCouple.getCoupleId();
        
        firebaseHelper.getAnswersForDate(coupleId, today, new FirebaseHelper.DataCallback<List<Answer>>() {
            @Override
            public void onSuccess(List<Answer> answers) {
                for (Answer answer : answers) {
                    if (answer.getUserId().equals(firebaseHelper.getCurrentUserId())) {
                        myAnswer = answer;
                        hasAnsweredToday = true;
                    } else {
                        partnerAnswer = answer;
                        partnerHasAnswered = true;
                    }
                }
                
                updateUI();
                
                if (hasAnsweredToday && !partnerHasAnswered) {
                    listenForPartnerAnswer();
                }
            }
            
            @Override
            public void onFailure(String error) {
                Toast.makeText(getContext(), "Error checking answers: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void updateUI() {
        if (!hasAnsweredToday) {
            // Show answer input
            binding.answerInputCard.setVisibility(View.VISIBLE);
            binding.answersCard.setVisibility(View.GONE);
            binding.waitingCard.setVisibility(View.GONE);
        } else if (hasAnsweredToday && !partnerHasAnswered) {
            // Show waiting for partner
            binding.answerInputCard.setVisibility(View.GONE);
            binding.answersCard.setVisibility(View.GONE);
            binding.waitingCard.setVisibility(View.VISIBLE);
        } else if (hasAnsweredToday && partnerHasAnswered) {
            // Show both answers
            binding.answerInputCard.setVisibility(View.GONE);
            binding.answersCard.setVisibility(View.VISIBLE);
            binding.waitingCard.setVisibility(View.GONE);
            
            binding.myAnswerText.setText(myAnswer.getAnswerText());
            binding.myNameText.setText(myAnswer.getUserName());
            
            binding.partnerAnswerText.setText(partnerAnswer.getAnswerText());
            binding.partnerNameText.setText(partnerAnswer.getUserName());
        }
    }
    
    private void submitAnswer() {
        String answerText = binding.answerInput.getText().toString().trim();
        if (answerText.isEmpty()) {
            binding.answerInputLayout.setError(getString(R.string.please_enter_answer));
            return;
        }
        
        binding.submitButton.setEnabled(false);
        binding.progressBar.setVisibility(View.VISIBLE);
        
        Answer answer = new Answer();
        answer.setId(firebaseHelper.getCurrentUserId());
        answer.setQuestionId(todayQuestion.getId());
        answer.setUserId(firebaseHelper.getCurrentUserId());
        answer.setUserName(prefManager.getUserName());
        answer.setAnswerText(answerText);
        answer.setTimestamp(System.currentTimeMillis());
        answer.setDate(DateUtils.getCurrentDate());
        
        firebaseHelper.saveAnswer(currentCouple.getCoupleId(), answer, new FirebaseHelper.DataCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean success) {
                myAnswer = answer;
                hasAnsweredToday = true;
                binding.progressBar.setVisibility(View.GONE);
                updateUI();
                
                if (!partnerHasAnswered) {
                    listenForPartnerAnswer();
                }
            }
            
            @Override
            public void onFailure(String error) {
                binding.submitButton.setEnabled(true);
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error saving answer: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void listenForPartnerAnswer() {
        String partnerId = getPartnerId();
        if (partnerId == null) return;
        
        partnerAnswerListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    partnerAnswer = snapshot.getValue(Answer.class);
                    partnerHasAnswered = true;
                    updateUI();
                    showAnswerNotification();
                }
            }
            
            @Override
            public void onCancelled(DatabaseError error) {
                // Handle error
            }
        };
        
        firebaseHelper.listenForPartnerAnswer(
                currentCouple.getCoupleId(), 
                DateUtils.getCurrentDate(), 
                partnerId, 
                partnerAnswerListener
        );
    }
    
    private String getPartnerId() {
        for (String userId : currentCouple.getUsers().keySet()) {
            if (!userId.equals(firebaseHelper.getCurrentUserId())) {
                return userId;
            }
        }
        return null;
    }
    
    private void showAnswerNotification() {
        notificationHelper.showDailyNotification(
                "Partner answered!",
                "Your partner has answered today's question. Check it out!"
        );
    }
    
    private void checkAndSetupSomeoneTime() {
        String someoneTime = prefManager.getSomeoneTime();
        if (someoneTime == null && currentCouple.getSomeoneTime() == null) {
            // First time setup
            showSomeoneTimeDialog();
        } else if (someoneTime == null && currentCouple.getSomeoneTime() != null) {
            // Sync from Firebase
            prefManager.saveSomeoneTime(currentCouple.getSomeoneTime());
            notificationHelper.scheduleDailyNotification(currentCouple.getSomeoneTime());
        }
    }
    
    private void checkDateChange() {
        String currentDate = DateUtils.getCurrentDate();
        String savedLastCheckedDate = prefManager.getLastCheckedDate();
        
        if (!currentDate.equals(savedLastCheckedDate)) {
            // Date has changed, refresh the question
            prefManager.saveLastCheckedDate(currentDate);
            refreshDailyQuestion();
        }
    }
    
    private void refreshDailyQuestion() {
        // Reset answer states
        hasAnsweredToday = false;
        partnerHasAnswered = false;
        myAnswer = null;
        partnerAnswer = null;
        
        // Clear UI
        binding.answerInput.setText("");
        binding.answerInputLayout.setError(null);
        binding.submitButton.setEnabled(true);
        
        // Reload question and check answers
        if (currentCouple != null) {
            loadTodayQuestion();
        }
    }
    
    private void showSomeoneTimeDialog() {
        TimePickerDialog dialog = new TimePickerDialog(requireContext(), new TimePickerDialog.OnTimeSetListener() {
            @Override
            public void onTimeSet(android.widget.TimePicker view, int hourOfDay, int minute) {
                String time = DateUtils.formatTime(hourOfDay, minute);
                prefManager.saveSomeoneTime(time);
                firebaseHelper.setSomeoneTime(currentCouple.getCoupleId(), time, new FirebaseHelper.DataCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean data) {
                        notificationHelper.scheduleDailyNotification(time);
                        Toast.makeText(getContext(), "Someone Time set to " + time, Toast.LENGTH_SHORT).show();
                    }
                    
                    @Override
                    public void onFailure(String error) {
                        Toast.makeText(getContext(), "Error setting Someone Time: " + error, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, 20, 0, true); // Default to 8:00 PM
        
        dialog.setTitle("Set Someone Time");
        dialog.setMessage("Choose a time to receive daily notifications. This cannot be changed later.");
        dialog.setCancelable(false);
        dialog.show();
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (partnerAnswerListener != null) {
            String partnerId = getPartnerId();
            if (partnerId != null) {
                firebaseHelper.removeAnswerListener(
                        currentCouple.getCoupleId(),
                        DateUtils.getCurrentDate(),
                        partnerId,
                        partnerAnswerListener
                );
            }
        }
        binding = null;
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        // Save the current date as last checked
        if (prefManager != null) {
            prefManager.saveLastCheckedDate(DateUtils.getCurrentDate());
        }
    }
    
    // Custom TimePickerDialog class
    private static class TimePickerDialog extends AlertDialog {
        private final OnTimeSetListener listener;
        private android.widget.TimePicker timePicker;
        
        interface OnTimeSetListener {
            void onTimeSet(android.widget.TimePicker view, int hourOfDay, int minute);
        }
        
        TimePickerDialog(android.content.Context context, OnTimeSetListener listener, 
                        int hourOfDay, int minute, boolean is24HourView) {
            super(context);
            this.listener = listener;
            
            timePicker = new android.widget.TimePicker(context);
            timePicker.setIs24HourView(is24HourView);
            timePicker.setHour(hourOfDay);
            timePicker.setMinute(minute);
            
            setView(timePicker);
            
            setButton(DialogInterface.BUTTON_POSITIVE, "Set", new OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (listener != null) {
                        listener.onTimeSet(timePicker, timePicker.getHour(), timePicker.getMinute());
                    }
                }
            });
        }
    }
}