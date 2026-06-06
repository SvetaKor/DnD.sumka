package com.example.dndsumka.ui.auth;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.dndsumka.models.Character;
import com.example.dndsumka.data.CharacterStorage;
import com.example.dndsumka.ui.MainActivity;
import com.example.dndsumka.ui.handbook.HandbookActivity;
import com.example.dndsumka.data.ImageHelper;
import com.example.dndsumka.R;
import com.example.dndsumka.ui.character.CharactersCatalogue;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * Активность профиля пользователя.
 * Позволяет просматривать и редактировать данные аккаунта, управлять аватаром,
 * просматривать список персонажей и экспортировать их в PDF.
 */
public class ProfileActivity extends AppCompatActivity {

    // =========================== КОНСТАНТЫ ===========================
    private static final String PREFS_NAME = "user_prefs";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_IS_AUTH = "is_authenticated";

    // =========================== UI КОМПОНЕНТЫ ===========================
    private ImageView avatarImageView;
    private TextInputEditText etUsername;
    private TextInputEditText etEmail;
    private Button btnChangePassword;
    private Button saveProfileButton;
    private Button btnLogout;
    private Button btnDeleteAccount;
    private Button btnLoginAction; // динамически добавляемая кнопка входа
    private LinearLayout charactersContainer;
    private LinearLayout charactersHeader;
    private ImageView expandCollapseIcon;

    private BottomNavigationView bottomNavigation;

    // =========================== ЛАУНЧЕРЫ ДЛЯ РАБОТЫ С ФАЙЛАМИ ===========================
    private ActivityResultLauncher<String> pickImageLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    // =========================== ПЕРЕМЕННЫЕ СОСТОЯНИЯ ===========================
    private boolean isAuthenticated; // авторизован ли пользователь
    private boolean isExpanded = true; // свёрнут/развёрнут список персонажей

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        initViews(); // находим все View
        initLaunchers(); // настраиваем ActivityResultLauncher
        setupAvatarClickListener(); // слушатель нажатий на аватар
        setupClickListeners(); // остальные клики (сохранить, выйти, смена пароля)

        loadUserData(); // загружаем данные из SharedPreferences
        loadAvatar(); // загружаем аватар
        updateUIForAuthState(); // обновляем UI в зависимости от статуса авторизации
        setupCharactersList(); // отображаем список персонажей
        setupExpandableCharacters(); // настраиваем сворачивание списка
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Обновляем данные при возврате на экран (после регистрации или подтверждения email)
        loadUserData();
        updateUIForAuthState();
//        syncEmailFromFirebase(); // синхронизируем email с Firebase
        loadAvatar();
        setupCharactersList();
    }

    // =========================== ИНИЦИАЛИЗАЦИЯ ===========================

    /** Находит все View по ID */
    private void initViews() {
        avatarImageView = findViewById(R.id.avatarImageView);
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        saveProfileButton = findViewById(R.id.saveProfileButton);
        btnLogout = findViewById(R.id.btnLogout);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);
        charactersContainer = findViewById(R.id.charactersContainer);
        expandCollapseIcon = findViewById(R.id.expandCollapseIcon);
        charactersHeader = findViewById(R.id.charactersHeader);

        bottomNavigation = findViewById(R.id.bottomNavigation);
        setupBottomNavigation(bottomNavigation);
    }

    /** Инициализация нижней панели меню */
    private void setupBottomNavigation(BottomNavigationView bottomNav) {
        if (bottomNav == null) return;

        // Устанавливаем иконки вручную
        Menu menu = bottomNav.getMenu();
        MenuItem charactersItem = menu.findItem(R.id.navigation_characters);
        if (charactersItem != null) {
            charactersItem.setIcon(R.drawable.catalogue);
        }
        MenuItem handbookItem = menu.findItem(R.id.navigation_handbook);
        if (handbookItem != null) {
            handbookItem.setIcon(R.drawable.handbook);
        }

        // Отключаем перекрашивание иконок
        bottomNav.setItemIconTintList(null);

        // Настройка слушателя
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_characters) {
                Intent intent = new Intent(this, CharactersCatalogue.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                return true;
            } else if (id == R.id.navigation_handbook) {
                Intent intent = new Intent(this, HandbookActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                return true;
            }
            return false;
        });
        bottomNavigation.setSelectedItemId(R.id.navigation_characters);
    }

    /** Регистрирует лаунчеры для выбора изображения и запроса разрешений */
    private void initLaunchers() {
        // Лаунчер для выбора изображения из галереи
        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        handleAvatarSelection(uri);
                    }
                });

        // Лаунчер для запроса разрешения на чтение внешнего хранилища
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        pickImageLauncher.launch("image/*");
                    } else {
                        Toast.makeText(this, "Разрешение необходимо для выбора изображения", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /** Настраивает клик по аватару: проверка разрешений и запуск выбора изображения */
    private void setupAvatarClickListener() {
        avatarImageView.setOnClickListener(v -> {
            if (!isAuthenticated) {
                Toast.makeText(this, "Войдите в аккаунт, чтобы загрузить аватар", Toast.LENGTH_SHORT).show();
                return;
            }
            // Запрашиваем разрешения в зависимости от версии Android
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
                    return;
                }
            } else {
                if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
                    return;
                }
            }
            pickImageLauncher.launch("image/*");
        });
    }

    /** Настраивает клики для кнопок: смена пароля, сохранение профиля, выход */
    private void setupClickListeners() {
        btnChangePassword.setOnClickListener(v -> changePassword());
        saveProfileButton.setOnClickListener(v -> saveProfile());
        btnLogout.setOnClickListener(v -> logout());
        btnDeleteAccount.setOnClickListener(v -> deleteAccountWithReauth());
    }

    // =========================== ЗАГРУЗКА ДАННЫХ ПОЛЬЗОВАТЕЛЯ ===========================

    /** Загружает данные пользователя из SharedPreferences и отображает в полях */
    private void loadUserData() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isAuthenticated = prefs.getBoolean(KEY_IS_AUTH, false);

        if (isAuthenticated) {
            String username = prefs.getString(KEY_USERNAME, "Игрок");
            String email = prefs.getString(KEY_EMAIL, "");
            etUsername.setText(username);
            etEmail.setText(email);
        } else {
            etUsername.setText("Гость");
            etEmail.setText("не указано");
        }
    }

    /** Загружает аватар из внутреннего хранилища по email пользователя, либо устанавливает дефолтный */
    private void loadAvatar() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String currentEmail = prefs.getString(KEY_EMAIL, "");
        if (currentEmail.isEmpty()) {
            avatarImageView.setImageResource(R.drawable.generic_avatar);
            return;
        }
        String key = getAvatarKeyForEmail(currentEmail);
        String path = prefs.getString(key, null);
        if (path != null) {
            Bitmap bitmap = ImageHelper.loadImageFromPath(path);
            if (bitmap != null) {
                avatarImageView.setImageBitmap(bitmap);
                return;
            }
        }
        avatarImageView.setImageResource(R.drawable.generic_avatar);
    }

    /**
     * Сохраняет аватар во внутреннем хранилище при выборе изображения.
     * @param uri URI выбранного изображения
     */
    private void handleAvatarSelection(Uri uri) {
        if (!isAuthenticated) return; // двойная проверка на всякий случай

        Bitmap bitmap = ImageHelper.getBitmapFromUri(this, uri, 200, 200);
        if (bitmap == null) return;

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String currentEmail = prefs.getString(KEY_EMAIL, "");
        if (currentEmail.isEmpty()) return;

        String fileName = "avatar_" + currentEmail.replace(".", "_").replace("@", "_") + ".jpg";
        String path = ImageHelper.saveImageToInternalStorage(this, bitmap, fileName);
        if (path != null) {
            String key = getAvatarKeyForEmail(currentEmail);
            prefs.edit().putString(key, path).apply();
            avatarImageView.setImageBitmap(bitmap);
            Toast.makeText(this, "Аватар сохранён", Toast.LENGTH_SHORT).show();
        }
    }

    /** Возвращает ключ для хранения пути аватара в SharedPreferences на основе email */
    private String getAvatarKeyForEmail(String email) {
        return "avatar_path_" + email.replace(".", "_").replace("@", "_");
    }

    // =========================== UI СОСТОЯНИЕ (АВТОРИЗАЦИЯ) ===========================

    /** Обновляет интерфейс в зависимости от того, авторизован ли пользователь */
    private void updateUIForAuthState() {
        LinearLayout parentLayout = (LinearLayout) saveProfileButton.getParent();

        if (!isAuthenticated) {
            // Режим "гость": поля заблокированы, кнопки управления аккаунтом скрыты, показываем кнопку входа
            etUsername.setEnabled(false);
            etEmail.setEnabled(false);
            btnChangePassword.setVisibility(View.GONE);
            saveProfileButton.setVisibility(View.GONE);
            btnLogout.setVisibility(View.GONE);
            btnDeleteAccount.setVisibility(View.GONE);

            if (btnLoginAction == null) {
                btnLoginAction = new MaterialButton(this);
                btnLoginAction.setText("Войти / Зарегистрироваться");
                btnLoginAction.setBackgroundTintList(getColorStateList(R.color.primary));
                btnLoginAction.setTextColor(getColor(R.color.white));
                btnLoginAction.setOnClickListener(v -> startActivity(new Intent(this, AuthActivity.class)));

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                int marginInDp = 16;
                int marginInPx = (int) (marginInDp * getResources().getDisplayMetrics().density);
                params.topMargin = marginInPx;
                btnLoginAction.setLayoutParams(params);
                parentLayout.addView(btnLoginAction);
            } else {
                btnLoginAction.setVisibility(View.VISIBLE);
            }
        } else {
            // Режим "авторизован": поля активны, показываем кнопки управления, скрываем кнопку входа
            etUsername.setEnabled(true);
            etEmail.setEnabled(true);
            btnChangePassword.setVisibility(View.VISIBLE);
            saveProfileButton.setVisibility(View.VISIBLE);
            btnLogout.setVisibility(View.VISIBLE);
            btnDeleteAccount.setVisibility(View.VISIBLE);
            if (btnLoginAction != null) btnLoginAction.setVisibility(View.GONE);
        }
    }

    // =========================== СОХРАНЕНИЕ ПРОФИЛЯ И СМЕНА EMAIL ===========================

    /** Сохраняет изменения имени и email (с подтверждением пароля при смене email) */
    private void saveProfile() {
        if (!isAuthenticated) {
            Toast.makeText(this, "Войдите в аккаунт, чтобы сохранить изменения", Toast.LENGTH_SHORT).show();
            return;
        }

        String newUsername = etUsername.getText().toString().trim();
        String newEmail = etEmail.getText().toString().trim();

        if (newUsername.isEmpty()) {
            Toast.makeText(this, "Имя не может быть пустым", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String oldEmail = prefs.getString(KEY_EMAIL, "");
        boolean emailChanged = !newEmail.equals(oldEmail) && !newEmail.isEmpty() && !newEmail.equals("не указано");

        if (!emailChanged) {
            saveUsernameToPrefs(newUsername);
            Toast.makeText(this, "Имя сохранено", Toast.LENGTH_SHORT).show();
            return;
        }

        // Если email изменён, запрашиваем текущий пароль для реавторизации
        showReauthDialogForEmailChange(newEmail, newUsername);
    }

    /** Показывает диалог ввода текущего пароля перед сменой email */
    private void showReauthDialogForEmailChange(String newEmail, String newUsername) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Подтверждение");
        builder.setMessage("После смены email ваш аватар будет сброшены, " +
                "а также вам нужно будет перезайти в аккаунт.\nВведите текущий пароль:");

        final android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(input);

        builder.setPositiveButton("Подтвердить", (dialog, which) -> {
            String currentPassword = input.getText().toString().trim();
            if (currentPassword.isEmpty()) {
                Toast.makeText(this, "Введите текущий пароль", Toast.LENGTH_SHORT).show();
                return;
            }
            reauthenticateUser(currentPassword, success -> {
                if (success) {
                    updateEmail(newEmail, newUsername);
                } else {
                    Toast.makeText(this, "Неверный пароль. Email не изменён.", Toast.LENGTH_LONG).show();
                }
            });
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    /** Реавторизация пользователя перед сменой важных данных (email, пароль) */
    private void reauthenticateUser(String password, AuthCallback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onResult(false);
            return;
        }
        com.google.firebase.auth.AuthCredential credential = com.google.firebase.auth.EmailAuthProvider
                .getCredential(user.getEmail(), password);
        user.reauthenticate(credential)
                .addOnCompleteListener(task -> callback.onResult(task.isSuccessful()));
    }

    /** Отправляет письмо для подтверждения смены email, а имя сохраняет сразу */
    private void updateEmail(String newEmail, String newUsername) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        // Сохраняем старый email до отправки письма
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String oldEmail = prefs.getString(KEY_EMAIL, "");

        user.verifyBeforeUpdateEmail(newEmail)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Переносим персонажей из старого email в новый, если email изменился
                        if (!oldEmail.isEmpty() && !oldEmail.equals(newEmail)) {
                            CharacterStorage storage = new CharacterStorage(this);
                            storage.migrateCharacters(oldEmail, newEmail);
                        }

                        Toast.makeText(this,
                                "Письмо для подтверждения отправлено на " + newEmail,
                                Toast.LENGTH_LONG).show();

                        // Сохраняем новое имя (оно вступит в силу после входа)
                        saveUsernameToPrefs(newUsername);

                        // Выход из аккаунта
                        FirebaseAuth.getInstance().signOut();
                        prefs.edit()
                                .putBoolean(KEY_IS_AUTH, false)
                                .remove(KEY_EMAIL)
                                .apply();

                        // Переход на главный экран
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        String error = task.getException() != null
                                ? task.getException().getMessage()
                                : "Неизвестная ошибка";
                        Toast.makeText(this, "Ошибка: " + error, Toast.LENGTH_LONG).show();
                    }
                });
    }

    /** Сохраняет имя пользователя в SharedPreferences */
    private void saveUsernameToPrefs(String username) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_USERNAME, username).apply();
    }

    /** Сохраняет email пользователя в SharedPreferences */
    private void saveEmailToPrefs(String email) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_EMAIL, email).apply();
    }

    // =========================== СМЕНА ПАРОЛЯ ===========================

    /** Запускает процесс смены пароля: запрос текущего пароля, затем нового */
    private void changePassword() {
        if (!isAuthenticated) {
            Toast.makeText(this, "Войдите в аккаунт, чтобы сменить пароль", Toast.LENGTH_SHORT).show();
            return;
        }

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Подтверждение");
        builder.setMessage("Введите текущий пароль:");

        final android.widget.EditText currentPassInput = new android.widget.EditText(this);
        currentPassInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(currentPassInput);

        builder.setPositiveButton("Далее", (dialog, which) -> {
            String currentPassword = currentPassInput.getText().toString().trim();
            if (currentPassword.isEmpty()) {
                Toast.makeText(this, "Введите текущий пароль", Toast.LENGTH_SHORT).show();
                return;
            }
            reauthenticateUser(currentPassword, success -> {
                if (success) {
                    showNewPasswordDialog();
                } else {
                    Toast.makeText(this, "Неверный пароль", Toast.LENGTH_LONG).show();
                }
            });
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    /** Диалог ввода нового пароля после успешной реавторизации */
    private void showNewPasswordDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Новый пароль");
        builder.setMessage("Введите новый пароль (не менее 6 символов)");

        final android.widget.EditText newPassInput = new android.widget.EditText(this);
        newPassInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(newPassInput);

        builder.setPositiveButton("Сменить", (dialog, which) -> {
            String newPassword = newPassInput.getText().toString().trim();
            if (newPassword.length() < 6) {
                Toast.makeText(this, "Пароль должен быть не менее 6 символов", Toast.LENGTH_SHORT).show();
                return;
            }
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                user.updatePassword(newPassword)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(this, "Пароль успешно изменён", Toast.LENGTH_LONG).show();
                            } else {
                                String error = task.getException() != null ? task.getException().getMessage() : "Ошибка";
                                Toast.makeText(this, "Ошибка: " + error, Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    // =========================== ВЫХОД ИЗ АККАУНТА ===========================

    /** Выход из аккаунта: сброс Firebase, SharedPreferences, обновление UI */
    private void logout() {
        FirebaseAuth.getInstance().signOut();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .remove(KEY_EMAIL)
                .putBoolean(KEY_IS_AUTH, false)
                .apply();

        isAuthenticated = false;
        loadUserData();
        updateUIForAuthState();
        avatarImageView.setImageResource(R.drawable.generic_avatar);
        Toast.makeText(this, "Вы вышли из аккаунта", Toast.LENGTH_SHORT).show();
    }

    // =========================== УДАЛЕНИЕ АККАУНТА ===========================

    private void deleteAccountWithReauth() {
        if (!isAuthenticated) return;

        // Показываем диалог для ввода пароля
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Удаление аккаунта");
        builder.setMessage("Вы уверены, что хотите удалить аккаунт? Это действие необратимо.\n\nВведите текущий пароль для подтверждения:");

        final android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(input);

        builder.setPositiveButton("Удалить", (dialog, which) -> {
            String password = input.getText().toString().trim();
            if (password.isEmpty()) {
                Toast.makeText(this, "Введите пароль", Toast.LENGTH_SHORT).show();
                return;
            }
            reauthenticateUser(password, success -> {
                if (success) {
                    deleteFirebaseAccount();
                } else {
                    Toast.makeText(this, "Неверный пароль. Удаление отменено.", Toast.LENGTH_LONG).show();
                }
            });
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    private void deleteFirebaseAccount() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;

        user.delete()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Очищаем локальные данные
                        clearUserDataOnAccountDeletion();
                        Toast.makeText(this, "Аккаунт удалён", Toast.LENGTH_LONG).show();
                        // Завершаем ProfileActivity и переходим на главный экран
                        Intent intent = new Intent(this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        String error = task.getException() != null ? task.getException().getMessage() : "Ошибка";
                        Toast.makeText(this, "Ошибка удаления: " + error, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void clearUserDataOnAccountDeletion() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        // Сохраняем email
        String currentEmail = prefs.getString(KEY_EMAIL, "");

        if (!currentEmail.isEmpty()) {
            // Удаляем файл персонажей
            String fileName = "characters_" + currentEmail.replace(".", "_").replace("@", "_") + ".json";
            File file = new File(getFilesDir(), fileName);
            if (file.exists()) file.delete();

            // Удаляем аватар
            String avatarKey = "avatar_path_" + currentEmail.replace(".", "_").replace("@", "_");
            String avatarPath = prefs.getString(avatarKey, null);
            if (avatarPath != null) {
                File avatarFile = new File(avatarPath);
                if (avatarFile.exists()) avatarFile.delete();
            }
        }

        // Очищаем SharedPreferences
        prefs.edit()
                .remove(KEY_EMAIL)
                .remove(KEY_USERNAME)
                .putBoolean(KEY_IS_AUTH, false)
                .apply();

        isAuthenticated = false;
        loadUserData(); // обновляем поля
        updateUIForAuthState();
        avatarImageView.setImageResource(R.drawable.generic_avatar);
    }

    // =========================== РАБОТА СО СПИСКОМ ПЕРСОНАЖЕЙ ===========================

    /** Отображает список персонажей текущего пользователя */
    private void setupCharactersList() {
        charactersContainer.removeAllViews();
        CharacterStorage storage = new CharacterStorage(this);
        List<Character> characters = storage.loadCharacters();

        if (characters.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText("У вас пока нет персонажей");
            emptyText.setPadding(16, 16, 16, 16);
            emptyText.setTextColor(getColor(R.color.accent_secondary));
            charactersContainer.addView(emptyText);
            return;
        }

        for (Character character : characters) {
            View card = getLayoutInflater().inflate(R.layout.character_item_for_profile, null);
            TextView nameLevel = card.findViewById(R.id.characterNameLevel);
            TextView classText = card.findViewById(R.id.characterClass);
            Button pdfButton = card.findViewById(R.id.exportPdfButton);

            nameLevel.setText(character.getName() + ", уровень " + character.getLevel());
            classText.setText(character.getCharacterClass());

            // Экспорт PDF доступен только авторизованным
            pdfButton.setEnabled(isAuthenticated);
            pdfButton.setAlpha(isAuthenticated ? 1f : 0.5f);
            pdfButton.setOnClickListener(v -> exportCharacterToPdf(character));

            charactersContainer.addView(card);
        }
    }

    /** Настраивает сворачивание/разворачивание списка персонажей по клику на заголовок */
    private void setupExpandableCharacters() {
        charactersHeader.setOnClickListener(v -> {
            if (isExpanded) {
                charactersContainer.setVisibility(View.GONE);
                expandCollapseIcon.setImageResource(R.drawable.arrow_right);
                isExpanded = false;
            } else {
                charactersContainer.setVisibility(View.VISIBLE);
                expandCollapseIcon.setImageResource(R.drawable.arrow_drop_down);
                isExpanded = true;
            }
        });
    }

    // =========================== ЭКСПОРТ В PDF ===========================

    /** Проверяет авторизацию и запускает генерацию PDF для выбранного персонажа */
    private void exportCharacterToPdf(Character character) {
        if (!isAuthenticated) {
            Toast.makeText(this, "Войдите в аккаунт для экспорта PDF", Toast.LENGTH_SHORT).show();
            return;
        }
        generatePdf(character);
    }

    /**
     * Генерирует PDF-файл с персонажем и сохраняет его в папку Загрузки.
     * @param character объект персонажа для экспорта
     */
    private void generatePdf(Character character) {
        PdfDocument pdfDocument = new PdfDocument();
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        int secondaryColor = getColor(R.color.accent_secondary);
        titlePaint.setColor(secondaryColor);
        titlePaint.setTextSize(18);
        titlePaint.setFakeBoldText(true);

        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(14);

        linePaint.setColor(Color.LTGRAY);
        linePaint.setStrokeWidth(2);

        int margin = 50;
        int startX = margin;
        int pageWidth = 595; // ширина A4 в пунктах
        int endX = pageWidth - margin;

        try {
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, 842, 1).create();
            PdfDocument.Page page = pdfDocument.startPage(pageInfo);
            Canvas canvas = page.getCanvas();

            float y = 70;

            // Имя персонажа
            canvas.drawText("Персонаж D&D: " + character.getName(), startX, y, titlePaint);
            y += 30;
            canvas.drawText("Уровень: " + character.getLevel() + " | Класс: " + character.getCharacterClass(), startX, y, textPaint);
            y += 25;
            canvas.drawText("Раса: " + character.getRace() + " | Предыстория: " + character.getBackground(), startX, y, textPaint);
            y += 35;
            drawLine(canvas, startX, endX, y, linePaint);
            y += 20;

            // Характеристики
            canvas.drawText("Характеристики", startX, y, titlePaint);
            y += 25;
            String stats = String.format("СИЛ: %d | ЛОВ: %d | ТЕЛ: %d | ИНТ: %d | МДР: %d | ХАР: %d",
                    character.getStrength(), character.getDexterity(), character.getConstitution(),
                    character.getIntelligence(), character.getWisdom(), character.getCharisma());
            canvas.drawText(stats, startX, y, textPaint);
            y += 35;
            drawLine(canvas, startX, endX, y, linePaint);
            y += 20;

            // Боевые параметры
            canvas.drawText("Боевые параметры", startX, y, titlePaint);
            y += 25;
            canvas.drawText("Хиты: " + character.getCurrentHp() + " / " + character.getMaxHp(), startX, y, textPaint);
            y += 25;
            canvas.drawText("Скорость: " + character.getSpeed() + " | Класс доспеха: " + character.getArmorClass(), startX, y, textPaint);
            y += 35;
            drawLine(canvas, startX, endX, y, linePaint);
            y += 20;

            // Общие сведения
            canvas.drawText("Общие сведения", startX, y, titlePaint);
            y += 25;
            canvas.drawText("Рост: " + character.getHeight() + " см | Вес: " + character.getWeight() + " кг | Возраст: " + character.getAge() + " лет", startX, y, textPaint);
            y += 25;
            canvas.drawText("Мировоззрение: " + character.getAlignment(), startX, y, textPaint);
            y += 35;
            drawLine(canvas, startX, endX, y, linePaint);
            y += 20;

            // Идеалы
            canvas.drawText("Идеалы", startX, y, titlePaint);
            y += 25;
            canvas.drawText(character.getIdeals(), startX, y, textPaint);
            y += 35;
            drawLine(canvas, startX, endX, y, linePaint);
            y += 20;

            // Слабости
            canvas.drawText("Слабости", startX, y, titlePaint);
            y += 25;
            canvas.drawText(character.getFlaws(), startX, y, textPaint);
            y += 35;
            drawLine(canvas, startX, endX, y, linePaint);
            y += 20;

            // Биография
            canvas.drawText("Биография", startX, y, titlePaint);
            y += 25;
            String bio = character.getBiography();
            if (bio.length() > 100) bio = bio.substring(0, 100) + "...";
            canvas.drawText(bio, startX, y, textPaint);

            pdfDocument.finishPage(page);

            // Сохраняем PDF в директорию Загрузки
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!downloadsDir.exists()) downloadsDir.mkdirs();
            String fileName = "character_" + character.getName() + ".pdf";
            File pdfFile = new File(downloadsDir, fileName);
            pdfDocument.writeTo(new FileOutputStream(pdfFile));

            Toast.makeText(this, "PDF сохранён в папку Загрузки", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Ошибка при создании PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            pdfDocument.close();
        }
    }

    /** Вспомогательный метод для рисования горизонтальной линии на Canvas */
    private void drawLine(Canvas canvas, float startX, float stopX, float y, Paint paint) {
        canvas.drawLine(startX, y, stopX, y, paint);
    }

    // =========================== ВСПОМОГАТЕЛЬНЫЕ ИНТЕРФЕЙСЫ ===========================

    /** Колбэк для результата асинхронной операции авторизации */
    interface AuthCallback {
        void onResult(boolean success);
    }
}
