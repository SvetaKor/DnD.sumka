package com.example.dndsumka.ui.auth;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.dndsumka.data.CharacterStorage;
import com.example.dndsumka.R;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Активность аутентификации (вход/регистрация).
 * Позволяет пользователю войти в существующий аккаунт или зарегистрировать новый.
 * При успешной аутентификации сохраняет статус в SharedPreferences и выполняет
 * миграцию гостевых персонажей.
 */
public class AuthActivity extends AppCompatActivity {

    // =========================== КОНСТАНТЫ ===========================
    private static final String PREFS_NAME = "user_prefs";
    private static final String KEY_IS_AUTHENTICATED = "is_authenticated";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USERNAME = "username";
    private static final String DEFAULT_USERNAME = "Игрок";
    private static final int MIN_PASSWORD_LENGTH = 6;

    // =========================== UI КОМПОНЕНТЫ ===========================
    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnRegister;

    // =========================== FIREBASE ===========================
    private FirebaseAuth mAuth;

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);
        EdgeToEdge.enable(this);

        mAuth = FirebaseAuth.getInstance();

        initViews();
        setupClickListeners();
    }

    // =========================== ИНИЦИАЛИЗАЦИЯ ===========================

    /** Находит все View по ID */
    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
    }

    /** Назначает обработчики кликов для кнопок */
    private void setupClickListeners() {
        btnLogin.setOnClickListener(v -> loginUser());
        btnRegister.setOnClickListener(v -> registerUser());
    }

    // =========================== АУТЕНТИФИКАЦИЯ ===========================

    /** Вход пользователя с проверкой полей */
    private void loginUser() {
        String email = getTrimmedEmail();
        String password = getTrimmedPassword();

        if (!validateFields(email, password)) {
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        saveAuthStatus(true, email);
                        Toast.makeText(this, "Вход выполнен", Toast.LENGTH_SHORT).show();
                        finish(); // закрываем активность, возвращаемся в профиль
                    } else {
                        String errorMessage = task.getException() != null
                                ? task.getException().getMessage()
                                : "Неизвестная ошибка";
                        Toast.makeText(this, "Ошибка входа: " + errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    /** Регистрация нового пользователя с проверкой полей и длины пароля */
    private void registerUser() {
        String email = getTrimmedEmail();
        String password = getTrimmedPassword();

        if (!validateFields(email, password)) {
            return;
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            Toast.makeText(this, "Пароль должен быть не менее " + MIN_PASSWORD_LENGTH + " символов", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        saveAuthStatus(true, email);
                        Toast.makeText(this, "Регистрация успешна", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        String errorMessage = task.getException() != null
                                ? task.getException().getMessage()
                                : "Неизвестная ошибка";
                        Toast.makeText(this, "Ошибка регистрации: " + errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // =========================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===========================

    /** Возвращает email из поля ввода */
    private String getTrimmedEmail() {
        return etEmail.getText().toString().trim();
    }

    /** Возвращает пароль из поля ввода */
    private String getTrimmedPassword() {
        return etPassword.getText().toString().trim();
    }

    /**
     * Проверяет, что email и пароль не пусты.
     * @return true, если поля заполнены, иначе false (с показом Toast)
     */
    private boolean validateFields(String email, String password) {
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    /**
     * Сохраняет статус аутентификации и email в SharedPreferences.
     * При первом входе устанавливает имя пользователя по умолчанию.
     * Если пользователь авторизовался, запускает миграцию гостевых персонажей.
     *
     * @param isAuth флаг авторизации
     * @param email email пользователя
     */
    private void saveAuthStatus(boolean isAuth, String email) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_IS_AUTHENTICATED, isAuth);
        editor.putString(KEY_USER_EMAIL, email);

        // Если имя пользователя ещё не установлено, ставим значение по умолчанию
        if (!prefs.contains(KEY_USERNAME)) {
            editor.putString(KEY_USERNAME, DEFAULT_USERNAME);
        }
        editor.apply();

        // Миграция персонажей: гостевые в аккаунт текущего пользователя
        if (isAuth && email != null && !email.isEmpty()) {
            CharacterStorage storage = new CharacterStorage(this);
            storage.migrateGuestCharactersToCurrentUser();
        }
    }

    // =========================== НАВИГАЦИЯ ===========================

    /** Обработчик кнопки "Назад" на тулбаре */
    public void goBack(View view) {
        finish();
    }
}
