package com.project.couple_app.fragments;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.project.couple_app.R;
import com.project.couple_app.databinding.FragmentCalendarBinding;
import com.project.couple_app.databinding.BottomSheetAnswersBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.models.Answer;
import com.project.couple_app.models.Question;
import com.project.couple_app.utils.DateUtils;
import com.project.couple_app.utils.SharedPrefManager;

import java.util.Calendar;
import java.util.List;

public class CalendarFragment extends Fragment {
    
    private FragmentCalendarBinding binding;
    private FirebaseHelper firebaseHelper;
    private SharedPrefManager prefManager;
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        firebaseHelper = FirebaseHelper.getInstance(requireContext());
        prefManager = SharedPrefManager.getInstance(requireContext());
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, 
                           @Nullable ViewGroup container, 
                           @Nullable Bundle savedInstanceState) {
        binding = FragmentCalendarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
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
                requireContext(),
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
        
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.noAnswersText.setVisibility(View.GONE);
        binding.answersContainer.setVisibility(View.GONE);
        
        firebaseHelper.getAnswersForDate(coupleId, dateStr, new FirebaseHelper.DataCallback<List<Answer>>() {
            @Override
            public void onSuccess(List<Answer> answers) {
                binding.progressBar.setVisibility(View.GONE);
                if (answers.size() == 2) {
                    showAnswers(selectedDate, answers);
                } else {
                    binding.noAnswersText.setVisibility(View.VISIBLE);
                    binding.answersContainer.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onFailure(String error) {
                binding.progressBar.setVisibility(View.GONE);
                binding.noAnswersText.setVisibility(View.VISIBLE);
                Toast.makeText(getContext(), 
                        getString(R.string.error_loading_data, error), Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void showAnswers(Calendar date, List<Answer> answers) {
        binding.answersContainer.setVisibility(View.VISIBLE);
        binding.noAnswersText.setVisibility(View.GONE);
        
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
        BottomSheetDialog bottomSheet = new BottomSheetDialog(requireContext());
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
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}