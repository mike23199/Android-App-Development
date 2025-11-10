package com.example.parkhonolulumanager;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;

public class LoginManagerActivity extends AppCompatActivity {

    private EditText EmailEditText;
    private EditText passwordEditText;
    private Button loginButton;

    private Button ForgotButton;
    private ProgressBar loadingProgressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d("LoginManagerActivity", "Activity started");
        setContentView(R.layout.activity_loginmanager);

        EmailEditText = findViewById(R.id.email);
        passwordEditText = findViewById(R.id.password);
        loginButton = findViewById(R.id.login);
        loadingProgressBar = findViewById(R.id.loading);
        ForgotButton = findViewById(R.id.forgot);

        TextWatcher afterTextChangedListener = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                validateLoginForm();
            }
        };

        EmailEditText.addTextChangedListener(afterTextChangedListener);
        passwordEditText.addTextChangedListener(afterTextChangedListener);

        passwordEditText.setOnEditorActionListener((TextView v, int actionId, KeyEvent event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        loginButton.setOnClickListener(v -> attemptLogin());

        ForgotButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginManagerActivity.this, GetEmailActivity.class);
                startActivity(intent);
            }
        });

    }

    private void validateLoginForm() {
        String email = EmailEditText.getText().toString();
        String password = passwordEditText.getText().toString();
        loginButton.setEnabled(!email.isEmpty() && !password.isEmpty());
    }

    private void attemptLogin() {

        String email = EmailEditText.getText().toString().trim().toLowerCase();
        String password = passwordEditText.getText().toString();

        // Step 1: Validate email format
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            EmailEditText.setError("Invalid email format.");
            EmailEditText.requestFocus();
            return;
        }

        loadingProgressBar.setVisibility(View.VISIBLE);
        loginButton.setEnabled(false);

        // Step 2: Verify email exists and is a Manager
        Manager.verifyManagerEmail(email,
                unused -> {
                    // Step 3: Attempt login (email & password verification happens here)
                    Manager.loginAsManager(email, password,
                            unused2 -> {
                                loadingProgressBar.setVisibility(View.GONE);
                                Toast.makeText(LoginManagerActivity.this, "successful", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(LoginManagerActivity.this, AuthManagerPasswordActivity.class);
                                intent.putExtra("managerEmail", email);
                                startActivity(intent);
                                finish();
                            },
                            e -> {
                                loadingProgressBar.setVisibility(View.GONE);
                                loginButton.setEnabled(true);

                                if (e instanceof FirebaseAuthInvalidCredentialsException) {
                                    passwordEditText.setError("Incorrect password.");
                                    passwordEditText.requestFocus();
                                } else {
                                    Toast.makeText(LoginManagerActivity.this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                }

                                Log.e("LOGIN_ERROR", "Login failed: " + e.getMessage());
                            });
                },
                e -> {
                    loadingProgressBar.setVisibility(View.GONE);
                    loginButton.setEnabled(true);

                    if (e instanceof FirebaseAuthInvalidUserException) {
                        EmailEditText.setError("No account found with this email.");
                        EmailEditText.requestFocus();
                    } else if (e.getMessage() != null && e.getMessage().contains("Manager")) {
                        EmailEditText.setError("This email is not registered as a Manager.");
                        EmailEditText.requestFocus();
                    } else {
                        Toast.makeText(LoginManagerActivity.this, "Login error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        Log.e("LOGIN_ERROR", "Email check failed: " + e.getMessage());
                    }
                });

    }
}