package com.example.parkhonolulumanager;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AuthManagerPasswordActivity extends AppCompatActivity {
    private Manager currentManager;
    private String managerEmail;
    private String otp;

    private EditText otpEditText;
    private Button verifyOtpButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_managerauth);

        otpEditText = findViewById(R.id.codeEditText);
        verifyOtpButton = findViewById(R.id.verifyButton);

        managerEmail = getIntent().getStringExtra("managerEmail");
        otp = generateOtp();

        if (managerEmail != null) {
            Log.d("ManagerAuthActivity", "Using passed email: " + managerEmail);
            new Thread(() -> {
                EmailUtils.sendOtpEmail(managerEmail, otp);
            }).start();
        } else {
            Toast.makeText(this, "Email missing", Toast.LENGTH_LONG).show();
            finish();
        }

        verifyOtpButton.setOnClickListener(v -> verifyOtp());
    }



    // Δημιουργία τυχαίου OTP
    private String generateOtp() {
        Random random = new Random();
        int otpNumber = 100000 + random.nextInt(900000); // 6-ψήφιο OTP
        return String.valueOf(otpNumber);
    }

    // Επαλήθευση του OTP που έβαλε ο χρήστης
    private void verifyOtp() {
        String enteredOtp = otpEditText.getText().toString();

        if (enteredOtp.isEmpty()) {
            Toast.makeText(this, "Please enter the code", Toast.LENGTH_SHORT).show();
            return;
        }

        if (enteredOtp.equals(otp)) {
            Log.d("ManagerAuthActivity", "Code verification successful");
            Toast.makeText(this, "Code verified successfully!", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(AuthManagerPasswordActivity.this, ManagerHomeDrawerActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra("managerEmail", getIntent().getStringExtra("managerEmail"));
            startActivity(intent);
            finish();

        } else {
            Toast.makeText(this, "Code verification failed.", Toast.LENGTH_SHORT).show();
        }
    }

}
