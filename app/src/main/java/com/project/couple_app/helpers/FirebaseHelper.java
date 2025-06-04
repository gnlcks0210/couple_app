package com.project.couple_app.helpers;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.project.couple_app.models.Answer;
import com.project.couple_app.models.Couple;
import com.project.couple_app.models.Question;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class FirebaseHelper {
    private static FirebaseHelper instance;
    private FirebaseAuth auth;
    private FirebaseDatabase database;
    private DatabaseReference databaseRef;
    private FirebaseUser currentUser;
    
    private FirebaseHelper() {
        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        databaseRef = database.getReference();
    }
    
    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }
    
    public interface AuthCallback {
        void onSuccess();
        void onFailure(String error);
    }
    
    public interface DataCallback<T> {
        void onSuccess(T data);
        void onFailure(String error);
    }
    
    public void signInAnonymously(AuthCallback callback) {
        auth.signInAnonymously().addOnCompleteListener(new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(Task<AuthResult> task) {
                if (task.isSuccessful()) {
                    currentUser = auth.getCurrentUser();
                    callback.onSuccess();
                } else {
                    callback.onFailure(task.getException().getMessage());
                }
            }
        });
    }
    
    public String generateConnectionCode() {
        Random random = new Random();
        return String.format("%06d", random.nextInt(1000000));
    }
    
    public void createCouple(String userName, DataCallback<Couple> callback) {
        if (currentUser == null) {
            callback.onFailure("User not authenticated");
            return;
        }
        
        String connectionCode = generateConnectionCode();
        String coupleId = databaseRef.child("couples").push().getKey();
        
        Couple couple = new Couple(coupleId, connectionCode, System.currentTimeMillis());
        Couple.User user = new Couple.User(currentUser.getUid(), userName, currentUser.getEmail());
        couple.getUsers().put(currentUser.getUid(), user);
        
        Map<String, Object> updates = new HashMap<>();
        updates.put("/couples/" + coupleId, couple);
        updates.put("/connectionCodes/" + connectionCode, coupleId);
        
        databaseRef.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                callback.onSuccess(couple);
            } else {
                callback.onFailure(task.getException().getMessage());
            }
        });
    }
    
    public void joinCouple(String connectionCode, String userName, DataCallback<Couple> callback) {
        if (currentUser == null) {
            callback.onFailure("User not authenticated");
            return;
        }
        
        databaseRef.child("connectionCodes").child(connectionCode)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String coupleId = snapshot.getValue(String.class);
                            joinCoupleById(coupleId, userName, callback);
                        } else {
                            callback.onFailure("Invalid connection code");
                        }
                    }
                    
                    @Override
                    public void onCancelled(DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }
    
    private void joinCoupleById(String coupleId, String userName, DataCallback<Couple> callback) {
        databaseRef.child("couples").child(coupleId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Couple couple = snapshot.getValue(Couple.class);
                            if (couple.getUsers().size() >= 2) {
                                callback.onFailure("Couple already has 2 members");
                                return;
                            }
                            
                            Couple.User user = new Couple.User(currentUser.getUid(), userName, currentUser.getEmail());
                            couple.getUsers().put(currentUser.getUid(), user);
                            
                            databaseRef.child("couples").child(coupleId).setValue(couple)
                                    .addOnCompleteListener(task -> {
                                        if (task.isSuccessful()) {
                                            callback.onSuccess(couple);
                                        } else {
                                            callback.onFailure(task.getException().getMessage());
                                        }
                                    });
                        } else {
                            callback.onFailure("Couple not found");
                        }
                    }
                    
                    @Override
                    public void onCancelled(DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }
    
    public void getCouple(String coupleId, DataCallback<Couple> callback) {
        databaseRef.child("couples").child(coupleId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Couple couple = snapshot.getValue(Couple.class);
                            callback.onSuccess(couple);
                        } else {
                            callback.onFailure("Couple not found");
                        }
                    }
                    
                    @Override
                    public void onCancelled(DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }
    
    public void getQuestion(int dayNumber, DataCallback<Question> callback) {
        String questionId = "day" + dayNumber;
        databaseRef.child("questions").child(questionId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Question question = new Question();
                            question.setId(questionId);
                            question.setText(snapshot.child("text").getValue(String.class));
                            question.setDayNumber(dayNumber);
                            callback.onSuccess(question);
                        } else {
                            callback.onFailure("Question not found");
                        }
                    }
                    
                    @Override
                    public void onCancelled(DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }
    
    public void saveAnswer(String coupleId, Answer answer, DataCallback<Boolean> callback) {
        String path = "answers/" + coupleId + "/" + answer.getDate() + "/" + answer.getUserId();
        databaseRef.child(path).setValue(answer)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        updateUserAnsweredStatus(coupleId, answer.getUserId(), true);
                        callback.onSuccess(true);
                    } else {
                        callback.onFailure(task.getException().getMessage());
                    }
                });
    }
    
    private void updateUserAnsweredStatus(String coupleId, String userId, boolean hasAnswered) {
        databaseRef.child("couples").child(coupleId).child("users")
                .child(userId).child("hasAnsweredToday").setValue(hasAnswered);
    }
    
    public void getAnswersForDate(String coupleId, String date, DataCallback<List<Answer>> callback) {
        databaseRef.child("answers").child(coupleId).child(date)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        List<Answer> answers = new ArrayList<>();
                        for (DataSnapshot childSnapshot : snapshot.getChildren()) {
                            Answer answer = childSnapshot.getValue(Answer.class);
                            if (answer != null) {
                                answers.add(answer);
                            }
                        }
                        callback.onSuccess(answers);
                    }
                    
                    @Override
                    public void onCancelled(DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }
    
    public void listenForPartnerAnswer(String coupleId, String date, String partnerId, 
                                      ValueEventListener listener) {
        databaseRef.child("answers").child(coupleId).child(date).child(partnerId)
                .addValueEventListener(listener);
    }
    
    public void removeAnswerListener(String coupleId, String date, String partnerId, 
                                   ValueEventListener listener) {
        databaseRef.child("answers").child(coupleId).child(date).child(partnerId)
                .removeEventListener(listener);
    }
    
    public void setSomeoneTime(String coupleId, String time, DataCallback<Boolean> callback) {
        databaseRef.child("couples").child(coupleId).child("someoneTime").setValue(time)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        callback.onSuccess(true);
                    } else {
                        callback.onFailure(task.getException().getMessage());
                    }
                });
    }
    
    public FirebaseUser getCurrentUser() {
        return currentUser;
    }
    
    public String getCurrentUserId() {
        return currentUser != null ? currentUser.getUid() : null;
    }
}