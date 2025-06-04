package com.project.couple_app.activities;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.DayViewDecorator;
import com.prolificinteractive.materialcalendarview.DayViewFacade;
import com.prolificinteractive.materialcalendarview.MaterialCalendarView;
import com.prolificinteractive.materialcalendarview.OnDateSelectedListener;
import com.prolificinteractive.materialcalendarview.spans.DotSpan;
import com.project.couple_app.R;
import com.project.couple_app.databinding.ActivityCalendarBinding;
import com.project.couple_app.databinding.BottomSheetAnswersBinding;
import com.project.couple_app.helpers.FirebaseHelper;
import com.project.couple_app.models.Answer;
import com.project.couple_app.models.Question;
import com.project.couple_app.utils.DateUtils;
import com.project.couple_app.utils.SharedPrefManager;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CalendarActivity extends AppCompatActivity {
    
    private ActivityCalendarBinding binding;
    private FirebaseHelper firebaseHelper;
    private SharedPrefManager prefManager;
    private Set<CalendarDay> datesWithAnswers;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCalendarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Answer History");
        
        firebaseHelper = FirebaseHelper.getInstance();
        prefManager = SharedPrefManager.getInstance(this);
        datesWithAnswers = new HashSet<>();
        
        setupCalendar();
        loadAnswerDates();
    }
    
    private void setupCalendar() {
        binding.calendarView.setOnDateChangedListener(new OnDateSelectedListener() {
            @Override
            public void onDateSelected(MaterialCalendarView widget, CalendarDay date, boolean selected) {
                if (selected) {
                    checkDateForAnswers(date);
                }
            }
        });
        
        // Set max date to today
        binding.calendarView.state().edit()
                .setMaximumDate(CalendarDay.today())
                .commit();
        
        // Set min date to connection date
        long connectionDate = prefManager.getConnectionDate();
        if (connectionDate > 0) {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(connectionDate);
            CalendarDay minDate = CalendarDay.from(cal);
            binding.calendarView.state().edit()
                    .setMinimumDate(minDate)
                    .commit();
        }
    }
    
    private void loadAnswerDates() {
        // This is a simplified version. In production, you might want to
        // fetch all dates with answers in a more efficient way
        binding.progressBar.setVisibility(View.VISIBLE);
        
        // For demo purposes, we'll just check the last 30 days
        Calendar calendar = Calendar.getInstance();
        long today = calendar.getTimeInMillis();
        calendar.add(Calendar.DAY_OF_MONTH, -30);
        
        while (calendar.getTimeInMillis() <= today) {
            String dateStr = DateUtils.formatDate(calendar.getTimeInMillis());
            checkDateHasAnswers(dateStr);
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
        
        binding.progressBar.setVisibility(View.GONE);
    }
    
    private void checkDateHasAnswers(String dateStr) {
        String coupleId = prefManager.getCoupleId();
        firebaseHelper.getAnswersForDate(coupleId, dateStr, new FirebaseHelper.DataCallback<List<Answer>>() {
            @Override
            public void onSuccess(List<Answer> answers) {
                if (answers.size() == 2) { // Both partners answered
                    String[] parts = dateStr.split("-");
                    CalendarDay day = CalendarDay.from(
                            Integer.parseInt(parts[0]),
                            Integer.parseInt(parts[1]) - 1,
                            Integer.parseInt(parts[2])
                    );
                    datesWithAnswers.add(day);
                    updateCalendarDecorators();
                }
            }
            
            @Override
            public void onFailure(String error) {
                // Ignore individual date failures
            }
        });
    }
    
    private void updateCalendarDecorators() {
        binding.calendarView.removeDecorators();
        binding.calendarView.addDecorator(new AnsweredDayDecorator(datesWithAnswers));
    }
    
    private void checkDateForAnswers(CalendarDay date) {
        String dateStr = String.format("%04d-%02d-%02d", 
                date.getYear(), date.getMonth() + 1, date.getDay());
        String coupleId = prefManager.getCoupleId();
        
        binding.progressBar.setVisibility(View.VISIBLE);
        
        firebaseHelper.getAnswersForDate(coupleId, dateStr, new FirebaseHelper.DataCallback<List<Answer>>() {
            @Override
            public void onSuccess(List<Answer> answers) {
                binding.progressBar.setVisibility(View.GONE);
                if (answers.size() == 2) {
                    showAnswersBottomSheet(date, answers);
                } else {
                    Toast.makeText(CalendarActivity.this, 
                            "No answers for this date", Toast.LENGTH_SHORT).show();
                }
            }
            
            @Override
            public void onFailure(String error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(CalendarActivity.this, 
                        "Error loading answers: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }
    
    private void showAnswersBottomSheet(CalendarDay date, List<Answer> answers) {
        BottomSheetDialog bottomSheet = new BottomSheetDialog(this);
        BottomSheetAnswersBinding sheetBinding = BottomSheetAnswersBinding.inflate(getLayoutInflater());
        bottomSheet.setContentView(sheetBinding.getRoot());
        
        // Calculate day number
        long connectionDate = prefManager.getConnectionDate();
        Calendar cal = Calendar.getInstance();
        cal.set(date.getYear(), date.getMonth(), date.getDay());
        int dayNumber = DateUtils.getDaysBetween(connectionDate, cal.getTimeInMillis()) + 1;
        
        sheetBinding.dateText.setText(String.format("Day %d - %s", 
                dayNumber, DateUtils.formatDate(cal.getTimeInMillis())));
        
        // Load question
        firebaseHelper.getQuestion(dayNumber > 100 ? ((dayNumber - 1) % 100) + 1 : dayNumber, 
                new FirebaseHelper.DataCallback<Question>() {
            @Override
            public void onSuccess(Question question) {
                sheetBinding.questionText.setText(question.getText());
            }
            
            @Override
            public void onFailure(String error) {
                sheetBinding.questionText.setText("Question not available");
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
    
    // Custom decorator for days with answers
    private static class AnsweredDayDecorator implements DayViewDecorator {
        private final Set<CalendarDay> dates;
        
        public AnsweredDayDecorator(Set<CalendarDay> dates) {
            this.dates = new HashSet<>(dates);
        }
        
        @Override
        public boolean shouldDecorate(CalendarDay day) {
            return dates.contains(day);
        }
        
        @Override
        public void decorate(DayViewFacade view) {
            view.addSpan(new DotSpan(5, android.graphics.Color.RED));
        }
    }
}