package com.example.dndsumka.ui.character;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.dndsumka.models.Character;
import com.example.dndsumka.data.CharacterStorage;
import com.example.dndsumka.ui.handbook.HandbookActivity;
import com.example.dndsumka.data.ImageHelper;
import com.example.dndsumka.ui.auth.ProfileActivity;
import com.example.dndsumka.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.UUID;

/**
 * Активность для создания и редактирования персонажа D&D.
 * Содержит форму со всеми характеристиками, автоматическими расчётами
 * (модификаторы, инициатива, максимальные хиты) и выбором портрета.
 */
public class CharacterConstructor extends AppCompatActivity {

    // =========================== КОНСТАНТЫ ===========================
    /** Имя SharedPreferences (должно совпадать с другими активностями) */
    private static final String PREFS_NAME = "user_prefs";
    private static final String KEY_IS_AUTH = "is_authenticated";
    private static final int MIN_LEVEL = 1;
    private static final int MAX_LEVEL = 20;
    private static final int MIN_ABILITY = 3;
    private static final int MAX_ABILITY = 20;
    private static final int DEFAULT_ABILITY = 10;
    private static final int MIN_HP = 1;
    private static final int MIN_SPEED = 0;
    private static final int MAX_SPEED = 100;
    private static final int DEFAULT_SPEED = 30;
    private static final int MIN_AC = 0;
    private static final int MAX_AC = 30;
    private static final int DEFAULT_AC = 10;
    private static final int DEFAULT_CURRENT_HP = 0;
    private static final int DEFAULT_MAX_HP = 1;

    // Коэффициенты хитов для классов
    private static final int HIT_DICE_BARBARIAN = 12;
    private static final int HIT_DICE_FIGHTER_PALADIN_RANGER = 10;
    private static final int HIT_DICE_BARD_CLERIC_DRUID_MONK_ROGUE_WARLOCK = 8;
    private static final int HIT_DICE_WIZARD_SORCERER_ARTIFICER = 6;

    // Средние значения хитов (округление вниз)
    private static final int AVERAGE_HP_D12 = 7; // (1+12)/2 = 6.5 => 7
    private static final int AVERAGE_HP_D10 = 6; // (1+10)/2 = 5.5 => 6
    private static final int AVERAGE_HP_D8  = 5; // (1+8)/2 = 4.5 => 5
    private static final int AVERAGE_HP_D6  = 4; // (1+6)/2 = 3.5 => 4

    // Стандартный набор характеристик
    private static final int[] STANDARD_ARRAY = {15, 14, 13, 12, 10, 8};

    // =========================== UI КОМПОНЕНТЫ ===========================
    // --- Основная информация ---
    private TextInputEditText etName;
    private TextInputEditText etLevel;
    private AutoCompleteTextView classSpinner;
    private AutoCompleteTextView raceSpinner;
    private AutoCompleteTextView backgroundSpinner;
    private AutoCompleteTextView alignmentSpinner;
    private BottomNavigationView bottomNavigation;

    // --- Характеристики ---
    private TextInputEditText strValue, dexValue, conValue, intValue, wisValue, chaValue;
    private TextView strMod, dexMod, conMod, intMod, wisMod, chaMod;

    // --- Боевые параметры ---
    private TextView initiative;
    private TextInputEditText currentHp, maxHp, speed, ac;

    // --- Описание ---
    private TextInputEditText biography;
    private TextInputEditText height, weight, age, flaws;
    private TextInputLayout appearance, ideals;

    // --- Портрет ---
    private ImageView portraitImageView;
    private Button choosePortraitButton;
    private String currentPortraitPath;

    // --- Кнопки действий ---
    private Button levelUpButton;
    private Button standardArrayButton;
    private Button saveButton;

    // --- Вспомогательные UI ---
    private ScrollView scrollView;
    private View rootView;

    // =========================== ПЕРЕМЕННЫЕ СОСТОЯНИЯ ===========================
    private String editingCharacterId; // null при создании нового персонажа

    // =========================== ЛАУНЧЕР ===========================
    private ActivityResultLauncher<String> portraitLauncher;

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_character_constructor);

        initViews();
        setupPortraitPicker();
        setupSpinners();
        setupAbilityWatchers();
        setupLevelValidation();
        setupHpValidation();
        setupSpeedValidation();
        setupAcValidation();
        setupListeners();
        adjustScrollViewPadding();

        // Проверяем, редактируем ли существующего персонажа
        editingCharacterId = getIntent().getStringExtra("character_id");
        Log.d("CharacterConstructor", "Received character_id: " + editingCharacterId);
        if (editingCharacterId != null) {
            loadCharacterForEditing(editingCharacterId);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateAvatarInToolbar();
    }

    // =========================== ИНИЦИАЛИЗАЦИЯ UI ===========================

    /** Находит все View по ID */
    private void initViews() {
        // Основное
        etName = findViewById(R.id.etName);
        etLevel = findViewById(R.id.etLevel);
        classSpinner = findViewById(R.id.classSpinner);
        raceSpinner = findViewById(R.id.raceSpinner);
        backgroundSpinner = findViewById(R.id.backgroundSpinner);
        alignmentSpinner = findViewById(R.id.alignmentSpinner);

        // Характеристики
        strValue = findViewById(R.id.strValue);
        dexValue = findViewById(R.id.dexValue);
        conValue = findViewById(R.id.conValue);
        intValue = findViewById(R.id.intValue);
        wisValue = findViewById(R.id.wisValue);
        chaValue = findViewById(R.id.chaValue);
        strMod = findViewById(R.id.strMod);
        dexMod = findViewById(R.id.dexMod);
        conMod = findViewById(R.id.conMod);
        intMod = findViewById(R.id.intMod);
        wisMod = findViewById(R.id.wisMod);
        chaMod = findViewById(R.id.chaMod);

        // Боевые
        initiative = findViewById(R.id.initiative);
        currentHp = findViewById(R.id.currentHp);
        maxHp = findViewById(R.id.maxHp);
        speed = findViewById(R.id.speed);
        ac = findViewById(R.id.ac);

        // Описание
        biography = findViewById(R.id.biography);
        height = findViewById(R.id.height);
        weight = findViewById(R.id.weight);
        age = findViewById(R.id.age);
        appearance = findViewById(R.id.appearance);
        ideals = findViewById(R.id.ideals);
        flaws = findViewById(R.id.flaws);

        // Портрет
        portraitImageView = findViewById(R.id.portraitImageView);
        choosePortraitButton = findViewById(R.id.choosePortraitButton);

        // Кнопки
        levelUpButton = findViewById(R.id.levelUpButton);
        standardArrayButton = findViewById(R.id.standardArrayButton);
        saveButton = findViewById(R.id.saveCharacterButton);

        // Скролл
        scrollView = findViewById(R.id.scrollView);
        rootView = findViewById(android.R.id.content);

        // Нижняя навигационная панель
        bottomNavigation = findViewById(R.id.bottomNavigation);
        setupBottomNavigation(bottomNavigation);
    }

    /** Настраивает выбор портрета из галереи (только для авторизованных) */
    private void setupPortraitPicker() {
        portraitLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) handlePortraitSelection(uri);
                });

        choosePortraitButton.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            boolean isAuth = prefs.getBoolean(KEY_IS_AUTH, false);
            if (!isAuth) {
                Toast.makeText(this, "Загружать портрет могут только авторизованные пользователи", Toast.LENGTH_SHORT).show();
                return;
            }
            portraitLauncher.launch("image/*");
        });
    }

    /** Обрабатывает выбранное изображение: сохраняет и отображает портрет */
    private void handlePortraitSelection(Uri uri) {
        Bitmap bitmap = ImageHelper.getBitmapFromUri(this, uri, 300, 300);
        if (bitmap == null) return;
        String fileName = "portrait_" + System.currentTimeMillis() + ".jpg";
        String path = ImageHelper.saveImageToInternalStorage(this, bitmap, fileName);
        if (path != null) {
            currentPortraitPath = path;
            portraitImageView.setImageBitmap(bitmap);
            Toast.makeText(this, "Портрет сохранён", Toast.LENGTH_SHORT).show();
        }
    }

    /** Настраивает выпадающие списки (классы, расы, предыстории, мировоззрения) */
    private void setupSpinners() {
        // Классы
        String[] classes = getResources().getStringArray(R.array.classes);
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, R.layout.dropdown_item, classes);
        classSpinner.setAdapter(classAdapter);
        classSpinner.setOnItemClickListener((parent, view, position, id) -> recalculateMaxHp());

        // Расы
        String[] races = getResources().getStringArray(R.array.races);
        ArrayAdapter<String> raceAdapter = new ArrayAdapter<>(this, R.layout.dropdown_item, races);
        raceSpinner.setAdapter(raceAdapter);

        // Предыстории
        String[] backgrounds = getResources().getStringArray(R.array.backgrounds);
        ArrayAdapter<String> backgroundAdapter = new ArrayAdapter<>(this, R.layout.dropdown_item, backgrounds);
        backgroundSpinner.setAdapter(backgroundAdapter);

        // Мировоззрения
        String[] alignments = getResources().getStringArray(R.array.alignments);
        ArrayAdapter<String> alignmentAdapter = new ArrayAdapter<>(this, R.layout.dropdown_item, alignments);
        alignmentSpinner.setAdapter(alignmentAdapter);
    }

    /** Настраивает обработчики изменения характеристик (обновление модификаторов, инициативы, хитов) */
    private void setupAbilityWatchers() {
        TextWatcher abilityWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                updateAllModifiers();
                updateInitiative();
                recalculateMaxHp();
            }
        };

        strValue.addTextChangedListener(abilityWatcher);
        dexValue.addTextChangedListener(abilityWatcher);
        conValue.addTextChangedListener(abilityWatcher);
        intValue.addTextChangedListener(abilityWatcher);
        wisValue.addTextChangedListener(abilityWatcher);
        chaValue.addTextChangedListener(abilityWatcher);
    }

    /** Настраивает валидацию уровня (диапазон 1–20) и пересчёт хитов */
    private void setupLevelValidation() {
        etLevel.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateLevelRange();
                recalculateMaxHp();
            }
        });
    }

    /** Настраивает валидацию хитов (текущие и максимальные) */
    private void setupHpValidation() {
        TextWatcher hpWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateHpFields();
            }
        };
        currentHp.addTextChangedListener(hpWatcher);
        maxHp.addTextChangedListener(hpWatcher);
    }

    /** Настраивает валидацию скорости */
    private void setupSpeedValidation() {
        speed.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateSpeedRange();
            }
        });
    }

    /** Настраивает валидацию класса доспеха (КД) */
    private void setupAcValidation() {
        ac.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                validateAcRange();
            }
        });
    }

    /** Настраивает обработчики для кнопок */
    private void setupListeners() {
        levelUpButton.setOnClickListener(v -> levelUp());
        standardArrayButton.setOnClickListener(v -> setStandardArray());
        saveButton.setOnClickListener(v -> saveCharacter());
    }

    /** Регулирует отступ ScrollView при появлении клавиатуры */
    private void adjustScrollViewPadding() {
        rootView.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            Rect r = new Rect();
            rootView.getWindowVisibleDisplayFrame(r);
            int screenHeight = rootView.getHeight();
            int keypadHeight = screenHeight - r.bottom;

            boolean isKeyboardVisible = keypadHeight > screenHeight * 0.15;

            if (isKeyboardVisible) {
                scrollView.setPadding(0, 0, 0, keypadHeight);
                if (bottomNavigation != null) {
                    bottomNavigation.setVisibility(View.GONE); // скрываем панель
                }
            } else {
                scrollView.setPadding(0, 0, 0, 0);
                if (bottomNavigation != null) {
                    bottomNavigation.setVisibility(View.VISIBLE); // показываем обратно
                }
            }
        });
    }

    // =========================== ЗАГРУЗКА ДАННЫХ ПРИ РЕДАКТИРОВАНИИ ===========================

    /** Загружает данные существующего персонажа в форму */
    private void loadCharacterForEditing(String id) {
        Log.d("CharacterConstructor", "Loading character with id: " + id);
        CharacterStorage storage = new CharacterStorage(this);
        Character character = storage.getCharacterById(id);
        if (character == null) return;

        etName.setText(character.getName());
        Log.d("CharacterConstructor", "etName text = " + etName.getText().toString());
        etLevel.setText(String.valueOf(character.getLevel()));
        classSpinner.setText(character.getCharacterClass(), false);
        raceSpinner.setText(character.getRace(), false);
        backgroundSpinner.setText(character.getBackground(), false);
        alignmentSpinner.setText(character.getAlignment(), false);

        strValue.setText(String.valueOf(character.getStrength()));
        dexValue.setText(String.valueOf(character.getDexterity()));
        conValue.setText(String.valueOf(character.getConstitution()));
        intValue.setText(String.valueOf(character.getIntelligence()));
        wisValue.setText(String.valueOf(character.getWisdom()));
        chaValue.setText(String.valueOf(character.getCharisma()));

        currentHp.setText(String.valueOf(character.getCurrentHp()));
        maxHp.setText(String.valueOf(character.getMaxHp()));
        speed.setText(String.valueOf(character.getSpeed()));
        ac.setText(String.valueOf(character.getArmorClass()));

        biography.setText(character.getBiography());
        height.setText(String.valueOf(character.getHeight()));
        weight.setText(String.valueOf(character.getWeight()));
        age.setText(String.valueOf(character.getAge()));
        if (appearance.getEditText() != null) {
            appearance.getEditText().setText(character.getAppearance());
        }
        if (ideals.getEditText() != null) {
            ideals.getEditText().setText(character.getIdeals());
        }
        flaws.setText(character.getFlaws());

        // Портрет
        String portraitPath = character.getPortraitPath();
        if (portraitPath != null && !portraitPath.isEmpty()) {
            Bitmap bmp = ImageHelper.loadImageFromPath(portraitPath);
            if (bmp != null) portraitImageView.setImageBitmap(bmp);
            currentPortraitPath = portraitPath;
        }

        updateAllModifiers(); // чтобы модификаторы пересчитались
    }

    // =========================== ВАЛИДАЦИЯ ПОЛЕЙ ===========================

    /** Валидирует уровень: от 1 до 20, корректирует при выходе */
    private void validateLevelRange() {
        int level = safeParseInt(etLevel, MIN_LEVEL);
        if (level < MIN_LEVEL) {
            etLevel.setText(String.valueOf(MIN_LEVEL));
            Toast.makeText(this, "Уровень не может быть меньше " + MIN_LEVEL, Toast.LENGTH_SHORT).show();
        } else if (level > MAX_LEVEL) {
            etLevel.setText(String.valueOf(MAX_LEVEL));
            Toast.makeText(this, "Максимальный уровень – " + MAX_LEVEL, Toast.LENGTH_SHORT).show();
        }
    }

    /** Валидирует поля хитов: текущие не отрицательны и не больше максимума, максимум не меньше 1 */
    private void validateHpFields() {
        int max = safeParseInt(maxHp, DEFAULT_MAX_HP);
        if (max < MIN_HP) {
            max = MIN_HP;
            maxHp.setText(String.valueOf(MIN_HP));
            Toast.makeText(this, "Максимальные хиты не могут быть меньше 1", Toast.LENGTH_SHORT).show();
        }

        int cur = safeParseInt(currentHp, DEFAULT_CURRENT_HP);
        if (cur < 0) {
            currentHp.setText("0");
            Toast.makeText(this, "Текущие хиты не могут быть отрицательными", Toast.LENGTH_SHORT).show();
        } else if (cur > max) {
            currentHp.setText(String.valueOf(max));
            Toast.makeText(this, "Текущие хиты не могут превышать максимальные", Toast.LENGTH_SHORT).show();
        }
    }

    /** Валидирует скорость: от 0 до 100 */
    private void validateSpeedRange() {
        int val = safeParseInt(speed, DEFAULT_SPEED);
        if (val < MIN_SPEED) {
            speed.setText(String.valueOf(MIN_SPEED));
            Toast.makeText(this, "Скорость не может быть отрицательной", Toast.LENGTH_SHORT).show();
        } else if (val > MAX_SPEED) {
            speed.setText(String.valueOf(MAX_SPEED));
            Toast.makeText(this, "Скорость не может превышать " + MAX_SPEED, Toast.LENGTH_SHORT).show();
        }
    }

    /** Валидирует КД: от 0 до 30 */
    private void validateAcRange() {
        int val = safeParseInt(ac, DEFAULT_AC);
        if (val < MIN_AC) {
            ac.setText(String.valueOf(MIN_AC));
            Toast.makeText(this, "КД не может быть отрицательным", Toast.LENGTH_SHORT).show();
        } else if (val > MAX_AC) {
            ac.setText(String.valueOf(MAX_AC));
            Toast.makeText(this, "КД не может превышать " + MAX_AC, Toast.LENGTH_SHORT).show();
        }
    }

    // =========================== РАСЧЁТЫ ===========================

    /** Обновляет все модификаторы характеристик */
    private void updateAllModifiers() {
        updateModifier(strValue, strMod);
        updateModifier(dexValue, dexMod);
        updateModifier(conValue, conMod);
        updateModifier(intValue, intMod);
        updateModifier(wisValue, wisMod);
        updateModifier(chaValue, chaMod);
    }

    /**
     * Обновляет один модификатор: вычисляет (значение - 10)/2 и отображает с плюсом.
     * При ошибках корректирует значение характеристики в диапазоне 3–20.
     */
    private void updateModifier(TextInputEditText valueView, TextView modView) {
        String text = valueView.getText().toString();
        if (text.isEmpty()) return;

        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            valueView.setText(String.valueOf(DEFAULT_ABILITY));
            Toast.makeText(this, "Значение характеристики должно быть числом", Toast.LENGTH_SHORT).show();
            return;
        }

        if (value < MIN_ABILITY) {
            valueView.setText(String.valueOf(MIN_ABILITY));
            Toast.makeText(this, "Минимальное значение характеристики – " + MIN_ABILITY, Toast.LENGTH_SHORT).show();
        } else if (value > MAX_ABILITY) {
            valueView.setText(String.valueOf(MAX_ABILITY));
            Toast.makeText(this, "Максимальное значение характеристики – " + MAX_ABILITY, Toast.LENGTH_SHORT).show();
        }

        int modifier = (value - 10) / 2;
        String sign = modifier >= 0 ? "+" : "";
        modView.setText(sign + modifier);
    }

    /** Обновляет инициативу (модификатор ловкости) */
    private void updateInitiative() {
        int dexModValue = getModifierValue(dexMod);
        String sign = dexModValue >= 0 ? "+" : "";
        initiative.setText(sign + dexModValue);
    }

    /** Возвращает числовое значение модификатора из TextView */
    private int getModifierValue(TextView modView) {
        String text = modView.getText().toString();
        if (text.isEmpty()) return 0;
        // Убираем знак + и парсим
        String trimmed = text.startsWith("+") ? text.substring(1) : text;
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Пересчитывает максимальные хиты на основе класса, уровня и модификатора телосложения */
    private void recalculateMaxHp() {
        String className = classSpinner.getText().toString();
        if (className.isEmpty()) return;

        int level = safeParseInt(etLevel, MIN_LEVEL);
        int conModValue = getModifierValue(conMod);
        int hitDice = getHitDiceByClass(className);
        int averageHp = getAverageHpForHitDice(hitDice);

        // Первый уровень: полный дайс + conMod
        int maxHpValue = hitDice + conModValue;
        // Уровни со 2-го: среднее значение + conMod за каждый уровень
        for (int i = 2; i <= level; i++) {
            maxHpValue += averageHp + conModValue;
        }
        if (maxHpValue < MIN_HP) maxHpValue = MIN_HP;

        maxHp.setText(String.valueOf(maxHpValue));

        // Корректируем текущие хиты, если они стали больше максимальных
        int currentHpValue = safeParseInt(currentHp, DEFAULT_CURRENT_HP);
        if (currentHpValue > maxHpValue) {
            currentHp.setText(String.valueOf(maxHpValue));
        }
    }

    /** Возвращает кость хитов по названию класса */
    private int getHitDiceByClass(String className) {
        switch (className) {
            case "Варвар": return HIT_DICE_BARBARIAN;
            case "Бард":
            case "Жрец":
            case "Друид":
            case "Монах":
            case "Плут":
            case "Колдун": return HIT_DICE_BARD_CLERIC_DRUID_MONK_ROGUE_WARLOCK;
            case "Воин":
            case "Паладин":
            case "Следопыт": return HIT_DICE_FIGHTER_PALADIN_RANGER;
            default: return HIT_DICE_WIZARD_SORCERER_ARTIFICER; // Волшебник, Чародей, Изобретатель
        }
    }

    /** Возвращает среднее значение хитов для дайса (округлённое вниз) */
    private int getAverageHpForHitDice(int hitDice) {
        switch (hitDice) {
            case 12: return AVERAGE_HP_D12;
            case 10: return AVERAGE_HP_D10;
            case 8:  return AVERAGE_HP_D8;
            default: return AVERAGE_HP_D6;
        }
    }

    // =========================== ДЕЙСТВИЯ (LEVEL UP, STANDARD ARRAY) ===========================

    /** Повышает уровень на 1 (до максимума 20) */
    private void levelUp() {
        int currentLevel = safeParseInt(etLevel, MIN_LEVEL);
        if (currentLevel >= MAX_LEVEL) {
            Toast.makeText(this, "Максимальный уровень достигнут", Toast.LENGTH_SHORT).show();
            return;
        }
        etLevel.setText(String.valueOf(currentLevel + 1));
        // recalculateMaxHp вызывается автоматически через watcher
    }

    /** Устанавливает стандартный набор характеристик, оптимизированный под выбранный класс */
    private void setStandardArray() {
        String selectedClass = classSpinner.getText().toString().trim();
        if (selectedClass.isEmpty()) {
            Toast.makeText(this, "Сначала выберите класс персонажа", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] order = getAbilityOrderForClass(selectedClass);
        for (int i = 0; i < order.length; i++) {
            String ability = order[i];
            int value = STANDARD_ARRAY[i];
            switch (ability) {
                case "str": strValue.setText(String.valueOf(value)); break;
                case "dex": dexValue.setText(String.valueOf(value)); break;
                case "con": conValue.setText(String.valueOf(value)); break;
                case "int": intValue.setText(String.valueOf(value)); break;
                case "wis": wisValue.setText(String.valueOf(value)); break;
                case "cha": chaValue.setText(String.valueOf(value)); break;
            }
        }
    }

    /** Возвращает порядок приоритета характеристик для стандартного набора в зависимости от класса */
    private String[] getAbilityOrderForClass(String className) {
        switch (className) {
            case "Варбар": // Варвар
                return new String[]{"str", "con", "dex", "wis", "cha", "int"};
            case "Бард":
                return new String[]{"cha", "dex", "con", "int", "wis", "str"};
            case "Жрец":
                return new String[]{"wis", "con", "cha", "str", "dex", "int"};
            case "Друид":
                return new String[]{"wis", "con", "dex", "cha", "int", "str"};
            case "Воин":
                return new String[]{"str", "con", "dex", "wis", "cha", "int"};
            case "Монах":
                return new String[]{"dex", "wis", "con", "str", "int", "cha"};
            case "Паладин":
                return new String[]{"str", "cha", "con", "wis", "dex", "int"};
            case "Следопыт":
                return new String[]{"dex", "con", "wis", "str", "int", "cha"};
            case "Плут":
                return new String[]{"dex", "cha", "int", "con", "wis", "str"};
            case "Чародей":
                return new String[]{"cha", "con", "dex", "wis", "int", "str"};
            case "Колдун":
                return new String[]{"cha", "con", "dex", "int", "wis", "str"};
            case "Волшебник":
                return new String[]{"int", "con", "dex", "wis", "cha", "str"};
            case "Изобретатель":
                return new String[]{"int", "con", "dex", "str", "wis", "cha"};
            default:
                return new String[]{"str", "dex", "con", "int", "wis", "cha"};
        }
    }

    // =========================== СОХРАНЕНИЕ ПЕРСОНАЖА ===========================

    /** Сохраняет персонажа (нового или обновлённого) в CharacterStorage */
    private void saveCharacter() {
        // Валидация обязательных полей
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Введите имя персонажа", Toast.LENGTH_SHORT).show();
            return;
        }

        int level = safeParseInt(etLevel, MIN_LEVEL);
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            Toast.makeText(this, "Уровень должен быть от " + MIN_LEVEL + " до " + MAX_LEVEL, Toast.LENGTH_SHORT).show();
            return;
        }

        String characterClass = classSpinner.getText().toString().trim();
        if (characterClass.isEmpty()) {
            Toast.makeText(this, "Выберите класс персонажа", Toast.LENGTH_SHORT).show();
            return;
        }

        // Создаём объект Character
        Character character = new Character();
        character.setId(editingCharacterId != null ? editingCharacterId : UUID.randomUUID().toString());
        character.setName(name);
        character.setLevel(level);
        character.setCharacterClass(characterClass);
        character.setRace(raceSpinner.getText().toString());
        character.setBackground(backgroundSpinner.getText().toString());
        character.setAlignment(alignmentSpinner.getText().toString());

        character.setStrength(safeParseInt(strValue, DEFAULT_ABILITY));
        character.setDexterity(safeParseInt(dexValue, DEFAULT_ABILITY));
        character.setConstitution(safeParseInt(conValue, DEFAULT_ABILITY));
        character.setIntelligence(safeParseInt(intValue, DEFAULT_ABILITY));
        character.setWisdom(safeParseInt(wisValue, DEFAULT_ABILITY));
        character.setCharisma(safeParseInt(chaValue, DEFAULT_ABILITY));

        character.setCurrentHp(safeParseInt(currentHp, DEFAULT_CURRENT_HP));
        character.setMaxHp(safeParseInt(maxHp, DEFAULT_MAX_HP));
        character.setSpeed(safeParseInt(speed, DEFAULT_SPEED));
        character.setArmorClass(safeParseInt(ac, DEFAULT_AC));

        character.setBiography(biography.getText().toString());
        character.setHeight(safeParseInt(height, 0));
        character.setWeight(safeParseInt(weight, 0));
        character.setAge(safeParseInt(age, 0));
        character.setAppearance(appearance.getEditText() != null ? appearance.getEditText().getText().toString() : "");
        character.setIdeals(ideals.getEditText() != null ? ideals.getEditText().getText().toString() : "");
        character.setFlaws(flaws.getText().toString());

        character.setPortraitPath(currentPortraitPath);

        // Сохраняем
        CharacterStorage storage = new CharacterStorage(this);
        if (editingCharacterId != null) {
            storage.updateCharacter(character);
            Toast.makeText(this, "Персонаж обновлён", Toast.LENGTH_SHORT).show();
        } else {
            storage.addCharacter(character);
            Toast.makeText(this, "Персонаж сохранён", Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    // =========================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===========================

    /**
     * Безопасно парсит число из TextInputEditText.
     * @param editText поле ввода
     * @param defaultValue значение по умолчанию при ошибке
     * @return целое число
     */
    private int safeParseInt(TextInputEditText editText, int defaultValue) {
        if (editText == null) return defaultValue;
        String text = editText.getText().toString();
        if (text == null || text.trim().isEmpty()) return defaultValue;
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** Обновляет аватар в toolbar */
    private void updateAvatarInToolbar() {
        ShapeableImageView profileButton = findViewById(R.id.profileButton);
        if (profileButton == null) return;
        Bitmap avatar = ImageHelper.getAvatarForCurrentUser(this);
        if (avatar != null) {
            profileButton.setImageBitmap(avatar);
        } else {
            profileButton.setImageResource(R.drawable.generic_avatar);
        }
    }

    // =========================== НАВИГАЦИЯ ===========================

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
                saveCharacter();
                return true;
            } else if (id == R.id.navigation_handbook) {
                Intent intent = new Intent(this, HandbookActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                saveCharacter();
                return true;
            }
            return false;
        });
        bottomNavigation.setSelectedItemId(R.id.navigation_characters);
    }

    /** Открыть профиль */
    public void openProfile(View view) {
        Intent intent = new Intent(this, ProfileActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }
}
