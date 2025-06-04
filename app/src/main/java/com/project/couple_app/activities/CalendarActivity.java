package com.project.couple_app.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.DatePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.project.couple_app.databinding.ActivityCalendarBinding;
import com.project.couple_app.databinding.BottomSheetAnswersBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.models.Answer;
import com.project.couple_app.models.Question;
import com.project.couple_app.utils.DateUtils;
import com.project.couple_app.utils.SharedPrefManager;
import com.project.couple_app.R;

import java.util.Calendar;
import java.util.List;

public class CalendarActivity extends AppCompatActivity {
    
    private ActivityCalendarBinding binding;
    private FirebaseHelper firebaseHelper;
    private SharedPrefManager prefManager;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCalendarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.navigation_calendar);
        
        firebaseHelper = FirebaseHelper.getInstance(this);
        prefManager = SharedPrefManager.getInstance(this);
        
        setupCalendar();
    }
    
    private void setupCalendar() {
        binding.selectDateButton.setOnClickListener(v -> showDatePicker());
        
        // Show current date initially
        Calendar today = Calendar.getInstance();
        updateSelectedDate(today);
    }
    
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        long connectionDate = prefManager.getConnectionDate();
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        Calendar selectedDate = Calendar.getInstance();
                        selectedDate.set(year, month, dayOfMonth);
                        updateSelectedDate(selectedDate);
                        checkDateForAnswers(selectedDate);
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        
        // Set date range
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        if (connectionDate > 0) {
            datePickerDialog.getDatePicker().setMinDate(connectionDate);
        }
        
        datePickerDialog.show();
    }
    
    private void updateSelectedDate(Calendar date) {
        String dateStr = DateUtils.formatDate(date.getTimeInMillis());
        binding.selectedDateText.setText(dateStr);
    }
    
    private void checkDateForAnswers(Calendar selectedDate) {
        String dateStr = DateUtils.formatDate(selectedDate.getTimeInMillis());
        String coupleId = prefManager.getCoupleId();
        
        binding.progressBar.setVisibility(android.view.View.VISIBLE);
        binding.noAnswersText.setVisibility(android.view.View.GONE);
        binding.answersContainer.setVisibility(android.view.View.GONE);
        
        firebaseHelper.getAnswersForDate(coupleId, dateStr, new FirebaseHelper.DataCallback<List<Answer>>() {
            @Override
            public void onSuccess(List<Answer> answers) {
                binding.progressBar.setVisibility(android.view.View.GONE);
                if (answers.size() == 2) {
                    showAnswers(selectedDate, answers);
                } else {
                    binding.noAnswersText.setVisibility(android.view.View.VISIBLE);
                    binding.answersContainer.setVisibility(android.view.View.GONE);
                }
            }
            
            @Override
            public void onFailure(String error) {
                binding.progressBar.setVisibility(android.view.View.GONE);
                binding.noAnswersText.setVisibility(android.view.View.VISIBLE);
                Toast.makeText(CalendarActivity.this, 
                        getString(R.string.error_loading_data, error), Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void showAnswers(Calendar date, List<Answer> answers) {
        binding.answersContainer.setVisibility(android.view.View.VISIBLE);
        binding.noAnswersText.setVisibility(android.view.View.GONE);
        
        // Calculate day number
        long connectionDate = prefManager.getConnectionDate();
        int dayNumber = DateUtils.getDaysBetween(connectionDate, date.getTimeInMillis()) + 1;
        
        binding.dayNumberText.setText(getString(R.string.day_format, dayNumber));
        
        // Load question
        firebaseHelper.getQuestion(dayNumber > 100 ? ((dayNumber - 1) % 100) + 1 : dayNumber, 
                new FirebaseHelper.DataCallback<Question>() {
            @Override
            public void onSuccess(Question question) {
                binding.questionText.setText(question.getText());
            }
            
            @Override
            public void onFailure(String error) {
                binding.questionText.setText(getString(R.string.no_answers_for_date));
            }
        });
        
        // Display answers
        for (Answer answer : answers) {
            if (answer.getUserId().equals(firebaseHelper.getCurrentUserId())) {
                binding.myNameText.setText(answer.getUserName());
                binding.myAnswerText.setText(answer.getAnswerText());
            } else {
                binding.partnerNameText.setText(answer.getUserName());
                binding.partnerAnswerText.setText(answer.getAnswerText());
            }
        }
        
        // Set up view details button
        binding.viewDetailsButton.setOnClickListener(v -> showAnswersBottomSheet(date, answers));
    }
    
    private void showAnswersBottomSheet(Calendar date, List<Answer> answers) {
        BottomSheetDialog bottomSheet = new BottomSheetDialog(this);
        BottomSheetAnswersBinding sheetBinding = BottomSheetAnswersBinding.inflate(getLayoutInflater());
        bottomSheet.setContentView(sheetBinding.getRoot());
        
        // Calculate day number
        long connectionDate = prefManager.getConnectionDate();
        int dayNumber = DateUtils.getDaysBetween(connectionDate, date.getTimeInMillis()) + 1;
        
        sheetBinding.dateText.setText(String.format(getString(R.string.day_format) + " - %s", 
                dayNumber, DateUtils.formatDate(date.getTimeInMillis())));
        
        // Load question
        firebaseHelper.getQuestion(dayNumber > 100 ? ((dayNumber - 1) % 100) + 1 : dayNumber, 
                new FirebaseHelper.DataCallback<Question>() {
            @Override
            public void onSuccess(Question question) {
                sheetBinding.questionText.setText(question.getText());
            }
            
            @Override
            public void onFailure(String error) {
                sheetBinding.questionText.setText(getString(R.string.no_answers_for_date));
            }
        });
        
        // Display answers
        for (Answer answer : answers) {
            if (answer.getUserId().equals(firebaseHelper.getCurrentUserId())) {
                sheetBinding.myNameText.setText(answer.getUserName());
                sheetBinding.myAnswerText.setText(answer.getAnswerText());
            } else {
                sheetBinding.partnerNameText.setText(answer.getUserName());
                sheetBinding.partnerAnswerText.setText(answer.getAnswerText());
            }
        }
        
        bottomSheet.show();
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}