package com.lsagwityi.campusscanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvSignup;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);

        db = new DatabaseHelper(this);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvSignup = findViewById(R.id.tvSignup);

        btnLogin.setOnClickListener(v -> attemptLogin());

        tvSignup.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();

        if (email.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        if ((email.equals("2021398892@ufs4life.ac.za") && pass.equals("AdminLukhanyo")) ||
                (email.equals("2021838368@ufs4life.ac.za") && pass.equals("AdminTyrone"))) {

            getSharedPreferences("session", MODE_PRIVATE)
                    .edit()
                    .putString("username", email)
                    .putString("role", "admin")
                    .apply();

            Toast.makeText(this, "Admin login successful", Toast.LENGTH_SHORT).show();
            Intent i = new Intent(LoginActivity.this, DashboardActivity.class);
            i.putExtra("role", "admin");
            i.putExtra("email", email);
            startActivity(i);
            finish();
            return;
        }

        if (db.checkUser(email, pass)) {
            String role = db.getUserRole(email);

            getSharedPreferences("session", MODE_PRIVATE)
                    .edit()
                    .putString("username", email)
                    .putString("role", role == null ? "user" : role)
                    .apply();

            Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(LoginActivity.this, DashboardActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
        }
    }
}
