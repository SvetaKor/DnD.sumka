package com.example.dndsumka.ui.handbook;

import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SearchView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.dndsumka.R;
import com.example.dndsumka.viewmodels.SharedViewModel;
import com.example.dndsumka.models.handbookpages.DnDClass;
import com.example.dndsumka.models.handbookpages.Race;
import com.example.dndsumka.models.handbookpages.RaceDetail;
import com.example.dndsumka.models.handbookpages.RaceSection;
import com.example.dndsumka.models.handbookpages.Spell;
import com.example.dndsumka.models.handbookpages.SpellDetail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Фрагмент для отображения контента в справочнике (HandbookActivity).
 * Содержимое зависит от выбранного раздела: классы, расы, заклинания, предметы, бестиарий.
 * Поддерживает поиск, фильтрацию, сворачиваемые блоки и отображение таблиц.
 */
public class ContentDisplayFragment extends Fragment {

    // =========================== КОНСТАНТЫ ===========================
    private static final int PADDING_MAIN_DP = 32;
    private static final int PADDING_TABLE_CELL_DP = 10;
    private static final int PADDING_TABLE_ROW_DP = 3;
    private static final int PADDING_FEATURE_DP = 16;
    private static final int PADDING_RACE_CONTENT_LEFT_DP = 32;
    private static final int PADDING_RACE_CONTENT_TOP_BOTTOM_DP = 8;
    private static final int PADDING_RACE_CONTENT_RIGHT_DP = 16;
    private static final int MARGIN_BUTTONS_DP = 16;
    private static final int MARGIN_BUTTONS_VERTICAL_DP = 8;
    private static final int MARGIN_SECTION_HEADER_DP = 8;
    private static final int MARGIN_FILTER_PANEL_DP = 10;
    private static final int CORNER_RADIUS_FILTER_PANEL_DP = 20;

    private static final float TITLE_TEXT_SIZE_SP = 24;
    private static final float SECTION_TITLE_TEXT_SIZE_SP = 18;
    private static final float REGULAR_TEXT_SIZE_SP = 14;
    private static final String[] CLASS_NAMES = {
            "Варвар", "Бард", "Жрец", "Друид", "Воин",
            "Монах", "Паладин", "Следопыт", "Плут", "Чародей",
            "Колдун", "Волшебник", "Изобретатель"
    };

    // =========================== UI КОМПОНЕНТЫ ===========================
    private LinearLayout contentContainer; // основной контейнер для динамического контента
    private SearchView searchView; // поиск
    private ProgressBar progressBar; // индикатор загрузки
    private LinearLayout currentButtonsLayout; // для кнопок классов/рас (для фильтрации)
    private Spinner levelSpinner; // фильтр по уровню заклинаний
    private Spinner schoolSpinner; // фильтр по школе магии
    private Button resetFiltersButton; // сброс фильтров
    private LinearLayout spellsContainer; // контейнер для списка заклинаний

    // =========================== ДАННЫЕ ===========================
    private SharedViewModel sharedViewModel;
    private Drawable arrowDown; // иконка "развернуть"
    private Drawable arrowRight; // иконка "свернуть"
    private List<Race> allRaces = new ArrayList<>(); // все расы (для фильтрации)
    private List<Spell> allSpells = new ArrayList<>(); // все заклинания

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
        arrowDown = getResources().getDrawable(R.drawable.arrow_drop_down, null);
        arrowRight = getResources().getDrawable(R.drawable.arrow_right, null);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        LinearLayout rootLayout = createRootLayout();
        setupSearchView(rootLayout);
        setupScrollableContent(rootLayout);
        setupProgressBar(rootLayout);
        observeViewModels();
        return rootLayout;
    }

    // =========================== ИНИЦИАЛИЗАЦИЯ РАЗМЕТКИ ===========================
    private LinearLayout createRootLayout() {
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        int paddingPx = dpToPx(PADDING_MAIN_DP);
        root.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);
        return root;
    }

    private void setupSearchView(LinearLayout root) {
        searchView = new SearchView(requireContext());
        searchView.setQueryHint("Поиск по статье...");
        searchView.setIconifiedByDefault(false);
        searchView.setBackgroundResource(R.drawable.search_view_rounded);
        // Стилизация текста поиска
        int searchEditId = searchView.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        if (searchEditId != 0) {
            android.widget.EditText searchEditText = searchView.findViewById(searchEditId);
            if (searchEditText != null) {
                searchEditText.setTextColor(getResources().getColor(R.color.black_white));
                searchEditText.setHintTextColor(getResources().getColor(R.color.black_white));
                searchEditText.setHighlightColor(getResources().getColor(R.color.black_white));
            }
        }
        searchView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(searchView);
    }

    private void setupScrollableContent(LinearLayout root) {
        ScrollView scrollView = new ScrollView(requireContext());
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        contentContainer = new LinearLayout(requireContext());
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollView.addView(contentContainer);
        root.addView(scrollView);
    }

    private void setupProgressBar(LinearLayout root) {
        progressBar = new ProgressBar(requireContext());
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar);
    }

    // =========================== НАБЛЮДАТЕЛИ ДАННЫХ ===========================
    private void observeViewModels() {
        // Классы
        sharedViewModel.getCurrentClass().observe(getViewLifecycleOwner(), dndClass -> {
            progressBar.setVisibility(View.GONE);
            if (dndClass != null) {
                displayClassData(dndClass);
            } else if (sharedViewModel.getSelectedClassName().getValue() != null) {
                Toast.makeText(getContext(), "Ошибка загрузки данных", Toast.LENGTH_SHORT).show();
            }
        });

        // Расы (список)
        sharedViewModel.getRaces().observe(getViewLifecycleOwner(), races -> {
            progressBar.setVisibility(View.GONE);
            if (races != null && !races.isEmpty()) {
                displayRacesList(races);
            } else if (races == null && "Расы".equals(sharedViewModel.getSelectedSection().getValue())) {
                Toast.makeText(getContext(), "Ошибка загрузки данных", Toast.LENGTH_SHORT).show();
            }
        });

        // Детали расы
        sharedViewModel.getCurrentRaceDetail().observe(getViewLifecycleOwner(), raceDetail -> {
            progressBar.setVisibility(View.GONE);
            if (raceDetail != null) {
                displayRaceDetail(raceDetail);
            } else if (sharedViewModel.getSelectedRaceUrl().getValue() != null) {
                Toast.makeText(getContext(), "Ошибка загрузки расы", Toast.LENGTH_SHORT).show();
            }
        });

        // Детали заклинания
        sharedViewModel.getCurrentSpellDetail().observe(getViewLifecycleOwner(), spellDetail -> {
            progressBar.setVisibility(View.GONE);
            if (spellDetail != null) {
                displaySpellDetail(spellDetail);
            } else {
                Toast.makeText(getContext(), "Ошибка загрузки заклинания", Toast.LENGTH_SHORT).show();
            }
        });

        // Выбранный раздел
        sharedViewModel.getSelectedSection().observe(getViewLifecycleOwner(), this::updateContent);
    }

    // =========================== ОБНОВЛЕНИЕ КОНТЕНТА ПО РАЗДЕЛУ ===========================
    private void updateContent(String section) {
        contentContainer.removeAllViews();
        searchView.setOnQueryTextListener(null);
        resetStateVariables();

        if (section == null) {
            showPlaceholder();
            return;
        }

        switch (section) {
            case "Классы":
                showClassesButtons();
                break;
            case "Расы":
                progressBar.setVisibility(View.VISIBLE);
                sharedViewModel.fetchRaces();
                break;
            case "Заклинания":
                showSpellsList();
                break;
            case "Предметы/артефакты":
                progressBar.setVisibility(View.VISIBLE);
                showWebPage("https://dnd.su/items/");
                break;
            case "Бестиарий":
                progressBar.setVisibility(View.VISIBLE);
                showWebPage("https://dnd.su/bestiary/");
                break;
            default:
                showPlaceholder();
                break;
        }
    }

    private void resetStateVariables() {
        currentButtonsLayout = null;
        levelSpinner = null;
        schoolSpinner = null;
        resetFiltersButton = null;
        spellsContainer = null;
    }

    private void showPlaceholder() {
        searchView.setVisibility(View.GONE); // Поисковая строка неактивна
        TextView textView = new TextView(requireContext());
        textView.setTextSize(REGULAR_TEXT_SIZE_SP);
        textView.setText("Выберите раздел из списка");
        contentContainer.addView(textView);
    }

    // =========================== КЛАССЫ ===========================
    private void showClassesButtons() {
        searchView.setVisibility(View.VISIBLE); // Поисковая строка активна

        LinearLayout buttonsLayout = new LinearLayout(requireContext());
        buttonsLayout.setOrientation(LinearLayout.VERTICAL);
        int marginPx = dpToPx(MARGIN_BUTTONS_DP);
        int marginHalfPx = dpToPx(MARGIN_BUTTONS_VERTICAL_DP);

        for (String className : CLASS_NAMES) {
            Button button = createStyledButton(className);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) button.getLayoutParams();
            params.setMargins(0, marginPx, 0, marginHalfPx);
            button.setLayoutParams(params);
            button.setOnClickListener(v -> {
                sharedViewModel.selectClass(className);
                progressBar.setVisibility(View.VISIBLE);
                contentContainer.removeAllViews();
            });
            buttonsLayout.addView(button);
        }

        currentButtonsLayout = buttonsLayout;
        contentContainer.addView(buttonsLayout);
        setupClassSearch();
    }

    private Button createStyledButton(String text) {
        Button button = new Button(requireContext());
        button.setText(text);
        button.setTextColor(getResources().getColor(R.color.white));
        button.setBackgroundResource(R.drawable.handbook_buttons_rounded);
        button.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return button;
    }

    private void setupClassSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { filterClassButtons(query); return true; }
            @Override public boolean onQueryTextChange(String newText) { filterClassButtons(newText); return true; }
        });
    }

    private void filterClassButtons(String query) {
        if (currentButtonsLayout == null) return;
        String lowerQuery = query.toLowerCase().trim();
        for (int i = 0; i < currentButtonsLayout.getChildCount(); i++) {
            View child = currentButtonsLayout.getChildAt(i);
            if (child instanceof Button) {
                Button btn = (Button) child;
                btn.setVisibility(lowerQuery.isEmpty() || btn.getText().toString().toLowerCase().contains(lowerQuery)
                        ? View.VISIBLE : View.GONE);
            }
        }
    }

    private void displayClassData(DnDClass dndClass) {
        contentContainer.removeAllViews();
        searchView.setVisibility(View.GONE); // Поисковая строка неактивна
        addTitle(dndClass.getName());
        addHitDie(dndClass.getHitDie());
        displayProficiencies(dndClass);
        displayClassTable(dndClass);
        displayClassFeatures(dndClass);
        displaySubclasses(dndClass);
    }

    private void addTitle(String title) {
        TextView text = new TextView(requireContext());
        text.setTextSize(TITLE_TEXT_SIZE_SP);
        text.setText(title);
        text.setTextColor(getResources().getColor(R.color.accent_secondary));
        contentContainer.addView(text);
    }

    private void addHitDie(String hitDie) {
        if (hitDie == null || hitDie.isEmpty()) return;
        TextView text = new TextView(requireContext());
        text.setText("Кость Хитов: " + hitDie);
        text.setTextColor(getResources().getColor(R.color.secondary));
        contentContainer.addView(text);
    }

    private void displayProficiencies(DnDClass dndClass) {
        Map<String, String> prof = dndClass.getProficiencies();
        if (prof == null || prof.isEmpty()) return;

        addSectionTitle("Владения");

        LinearLayout profLayout = new LinearLayout(requireContext());
        profLayout.setOrientation(LinearLayout.VERTICAL);
        profLayout.setPadding(dpToPx(PADDING_FEATURE_DP), 0, dpToPx(PADDING_FEATURE_DP), 0);

        TextView armor = new TextView(requireContext());
        armor.setText("Доспехи: " + prof.getOrDefault("armor", "—"));
        armor.setTextColor(getResources().getColor(R.color.secondary));
        armor.setPadding(0, dpToPx(4), 0, dpToPx(4));
        profLayout.addView(armor);

        TextView weapons = new TextView(requireContext());
        weapons.setText("Оружие: " + prof.getOrDefault("weapons", "—"));
        weapons.setTextColor(getResources().getColor(R.color.secondary));
        weapons.setPadding(0, dpToPx(4), 0, dpToPx(4));
        profLayout.addView(weapons);

        TextView savingThrows = new TextView(requireContext());
        savingThrows.setText("Спасброски: " + prof.getOrDefault("savingThrows", "—"));
        savingThrows.setTextColor(getResources().getColor(R.color.secondary));
        savingThrows.setPadding(0, dpToPx(4), 0, dpToPx(4));
        profLayout.addView(savingThrows);

        TextView skills = new TextView(requireContext());
        skills.setText("Навыки: " + prof.getOrDefault("skills", "—"));
        skills.setTextColor(getResources().getColor(R.color.secondary));
        skills.setPadding(0, dpToPx(4), 0, dpToPx(4));
        profLayout.addView(skills);

        contentContainer.addView(profLayout);
    }

    private void displayClassTable(DnDClass dndClass) {
        String className = dndClass.getName();

        // Горизонтальная прокрутка
        HorizontalScrollView scrollView = new HorizontalScrollView(requireContext());
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        TableLayout tableLayout = new TableLayout(requireContext());
        tableLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Определяем заголовки и получаем списки строк в зависимости от класса
        String[] headers;
        List<String[]> rows = new ArrayList<>();

        switch (className) {
            case "Варвар":
                headers = new String[]{"Ур", "БМ", "Умения", "Ярость", "Урон ярости"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    String rageText = level.extra.getOrDefault("rages", "0");
                    String damage = level.extra.getOrDefault("rageDamage", "+0");
                    rows.add(new String[]{
                            String.valueOf(level.level),
                            "+" + level.proficiencyBonus,
                            level.features,
                            rageText,
                            damage
                    });
                }
                break;
            case "Воин":
                headers = new String[]{"Ур", "БМ", "Умения"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    rows.add(new String[]{
                            String.valueOf(level.level),
                            "+" + level.proficiencyBonus,
                            level.features
                    });
                }
                break;
            case "Плут":
                headers = new String[]{"Ур", "БМ", "Скрытая атака", "Умения"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    rows.add(new String[]{
                            String.valueOf(level.level),
                            "+" + level.proficiencyBonus,
                            level.extra.getOrDefault("stealthAttack", "0"),
                            level.features
                    });
                }
                break;
            case "Паладин":
            case "Следопыт":
                headers = new String[]{"Ур", "БМ", "Умения", "1", "2", "3", "4", "5"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    rows.add(new String[]{
                            String.valueOf(level.level),
                            "+" + level.proficiencyBonus,
                            level.features,
                            level.extra.getOrDefault("slot1", "-"),
                            level.extra.getOrDefault("slot2", "-"),
                            level.extra.getOrDefault("slot3", "-"),
                            level.extra.getOrDefault("slot4", "-"),
                            level.extra.getOrDefault("slot5", "-")
                    });
                }
                break;
            case "Бард":
                headers = new String[]{"Ур", "БМ", "Умения", "Заговоры", "Изв.закл.", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    String[] row = new String[15];
                    row[0] = String.valueOf(level.level);
                    row[1] = "+" + level.proficiencyBonus;
                    row[2] = level.features;
                    row[3] = level.extra.getOrDefault("cantrips", "0");
                    row[4] = level.extra.getOrDefault("spellsKnown", "0");
                    for (int i = 1; i <= 9; i++) {
                        row[4 + i] = level.extra.getOrDefault("slot" + i, "-");
                    }
                    rows.add(row);
                }
                break;
            case "Чародей":
                headers = new String[]{"Ур", "БМ", "Очки чар.", "Умения", "Заговоры", "Изв.закл.", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    String[] row = new String[15];
                    row[0] = String.valueOf(level.level);
                    row[1] = "+" + level.proficiencyBonus;
                    row[2] = level.extra.getOrDefault("sorceryPoints", "0");
                    row[3] = level.features;
                    row[4] = level.extra.getOrDefault("cantrips", "0");
                    row[5] = level.extra.getOrDefault("spellsKnown", "0");
                    for (int i = 1; i <= 9; i++) {
                        row[5 + i] = level.extra.getOrDefault("slot" + i, "-");
                    }
                    rows.add(row);
                }
                break;
            case "Волшебник":
            case "Друид":
            case "Жрец":
                headers = new String[]{"Ур", "БМ", "Умения", "Заговоры", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    String[] row = new String[14];
                    row[0] = String.valueOf(level.level);
                    row[1] = "+" + level.proficiencyBonus;
                    row[2] = level.features;
                    row[3] = level.extra.getOrDefault("cantrips", "0");
                    for (int i = 1; i <= 9; i++) {
                        row[3 + i] = level.extra.getOrDefault("slot" + i, "-");
                    }
                    rows.add(row);
                }
                break;
            case "Колдун":
                headers = new String[]{"Ур", "БМ", "Умения", "Заговоры", "Изв.закл.", "Ячейки", "Уровень ячеек", "Изв. воззвания"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    String[] row = new String[10];
                    row[0] = String.valueOf(level.level);
                    row[1] = "+" + level.proficiencyBonus;
                    row[2] = level.features;
                    row[3] = level.extra.getOrDefault("cantrips", "0");
                    row[4] = level.extra.getOrDefault("spellsKnown", "0");
                    row[5] = level.extra.getOrDefault("spellCells", "0");
                    row[6] = level.extra.getOrDefault("cellsLevel", "0");
                    row[7] = level.extra.getOrDefault("appealsKnown", "0");
                    rows.add(row);
                }
                break;
            case "Изобретатель":
                headers = new String[]{"Ур", "БМ", "Умения", "Инф.изв.", "Инф.пред.", "Заговоры", "1", "2", "3", "4", "5"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    String[] row = new String[11];
                    row[0] = String.valueOf(level.level);
                    row[1] = "+" + level.proficiencyBonus;
                    row[2] = level.features;
                    row[3] = level.extra.getOrDefault("infusions_known", "0");
                    row[4] = level.extra.getOrDefault("infused_items", "0");
                    row[5] = level.extra.getOrDefault("cantrips", "0");
                    for (int i = 1; i <= 5; i++) {
                        row[5 + i] = level.extra.getOrDefault("slot" + i, "-");
                    }
                    rows.add(row);
                }
                break;
            case "Монах":
                headers = new String[]{"Ур", "БМ", "Боевые иск.", "Очки Ци", "Скорость", "Умения"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    rows.add(new String[]{
                            String.valueOf(level.level),
                            "+" + level.proficiencyBonus,
                            level.extra.getOrDefault("martialArts", "-"),
                            level.extra.getOrDefault("kiPoints", "0"),
                            level.extra.getOrDefault("unarmoredSpeed", "0"),
                            level.features
                    });
                }
                break;
            default:
                headers = new String[]{"Ур", "БМ", "Умения"};
                for (DnDClass.ClassLevelInfo level : dndClass.getLevelTable()) {
                    rows.add(new String[]{
                            String.valueOf(level.level),
                            "+" + level.proficiencyBonus,
                            level.features
                    });
                }
                break;
        }

        // Добавляем заголовок
        addTableRow(tableLayout, headers, true);
        // Добавляем строки данных
        for (String[] row : rows) {
            addTableRow(tableLayout, row, false);
        }

        scrollView.addView(tableLayout);
        contentContainer.addView(scrollView);
    }

    private void addTableRow(TableLayout table, String[] cells, boolean isHeader) {
        TableRow row = new TableRow(requireContext());
        int paddingPx = dpToPx(PADDING_TABLE_CELL_DP);
        for (String cell : cells) {
            TextView textView = new TextView(requireContext());
            textView.setText(cell);
            textView.setPadding(paddingPx, dpToPx(PADDING_TABLE_ROW_DP),
                    paddingPx, dpToPx(PADDING_TABLE_ROW_DP));
            textView.setTypeface(null, isHeader ? Typeface.BOLD : Typeface.NORMAL);
            textView.setTextColor(getResources().getColor(isHeader ? R.color.accent_secondary : R.color.secondary));
            row.addView(textView);
        }
        table.addView(row);
    }

    private void displayClassFeatures(DnDClass dndClass) {
        if (dndClass.getFeatures() == null || dndClass.getFeatures().isEmpty()) return;
        addSectionTitle("Классовые умения");
        for (DnDClass.ClassFeature feature : dndClass.getFeatures()) {
            TextView featureView = new TextView(requireContext());
            featureView.setText(feature.name + "\n" + feature.description);
            featureView.setTextColor(getResources().getColor(R.color.secondary));
            featureView.setPadding(dpToPx(PADDING_FEATURE_DP), dpToPx(PADDING_TABLE_ROW_DP),
                    dpToPx(PADDING_FEATURE_DP), dpToPx(PADDING_TABLE_ROW_DP));
            contentContainer.addView(featureView);
        }
    }

    private void displaySubclasses(DnDClass dndClass) {
        if (dndClass.getSubclasses() == null || dndClass.getSubclasses().isEmpty()) return;
        addSectionTitle("Архетипы");
        for (DnDClass.Subclass subclass : dndClass.getSubclasses()) {
            addCollapsibleSection(subclass.name, () -> {
                LinearLayout featuresContainer = new LinearLayout(requireContext());
                featuresContainer.setOrientation(LinearLayout.VERTICAL);
                for (DnDClass.ClassFeature feature : subclass.features) {
                    TextView featureView = new TextView(requireContext());
                    featureView.setText(feature.name + "\n" + feature.description);
                    featureView.setTextColor(getResources().getColor(R.color.secondary));
                    featureView.setPadding(dpToPx(PADDING_FEATURE_DP * 2), dpToPx(PADDING_TABLE_ROW_DP),
                            dpToPx(PADDING_FEATURE_DP), dpToPx(PADDING_TABLE_ROW_DP));
                    featuresContainer.addView(featureView);
                }
                return featuresContainer;
            });
        }
    }

    // =========================== РАСЫ ===========================
    private void displayRacesList(List<Race> races) {
        contentContainer.removeAllViews();
        searchView.setVisibility(View.VISIBLE); // Поисковая строка активна

        allRaces = races;
        currentButtonsLayout = new LinearLayout(requireContext());
        currentButtonsLayout.setOrientation(LinearLayout.VERTICAL);
        contentContainer.addView(currentButtonsLayout);
        populateRaceButtons(races);
        setupRaceSearch();
    }

    private void populateRaceButtons(List<Race> races) {
        if (currentButtonsLayout == null) return;
        currentButtonsLayout.removeAllViews();
        int marginPx = dpToPx(MARGIN_BUTTONS_VERTICAL_DP);
        for (Race race : races) {
            Button btn = createStyledButton(race.getName());
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) btn.getLayoutParams();
            params.setMargins(0, marginPx, 0, 0);
            btn.setLayoutParams(params);
            btn.setOnClickListener(v -> {
                sharedViewModel.selectRace(race.getUrl(), race.getName());
                progressBar.setVisibility(View.VISIBLE);
                contentContainer.removeAllViews();
            });
            currentButtonsLayout.addView(btn);
        }
    }

    private void setupRaceSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { filterRaces(query); return true; }
            @Override public boolean onQueryTextChange(String newText) { filterRaces(newText); return true; }
        });
    }

    private void filterRaces(String query) {
        String lowerQuery = query.toLowerCase().trim();
        if (lowerQuery.isEmpty()) {
            populateRaceButtons(allRaces);
            return;
        }
        List<Race> filtered = new ArrayList<>();
        for (Race race : allRaces) {
            if (race.getName().toLowerCase().contains(lowerQuery)) filtered.add(race);
        }
        populateRaceButtons(filtered);
    }

    private void displayRaceDetail(RaceDetail raceDetail) {
        contentContainer.removeAllViews();
        searchView.setVisibility(View.GONE); // Поисковая строка неактивна

        addTitle(raceDetail.getName());
        for (RaceSection section : raceDetail.getSections()) {
            addCollapsibleSection(section.getTitle(), () -> {
                TextView contentText = new TextView(requireContext());
                contentText.setTextColor(getResources().getColor(R.color.secondary));
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    contentText.setText(android.text.Html.fromHtml(section.getContent(),
                            android.text.Html.FROM_HTML_MODE_LEGACY));
                } else {
                    contentText.setText(android.text.Html.fromHtml(section.getContent()));
                }
                contentText.setLineSpacing(4, 1.2f);
                contentText.setPadding(dpToPx(PADDING_RACE_CONTENT_LEFT_DP),
                        dpToPx(PADDING_RACE_CONTENT_TOP_BOTTOM_DP),
                        dpToPx(PADDING_RACE_CONTENT_RIGHT_DP),
                        dpToPx(PADDING_RACE_CONTENT_TOP_BOTTOM_DP));
                return contentText;
            });
        }
    }

    // =========================== ЗАКЛИНАНИЯ ===========================
    private void showSpellsList() {
        searchView.setVisibility(View.VISIBLE); // Поисковая строка активна
        progressBar.setVisibility(View.VISIBLE);
        if (levelSpinner == null) {
            createFilterPanel();
        }
        if (spellsContainer == null) {
            spellsContainer = new LinearLayout(requireContext());
            spellsContainer.setOrientation(LinearLayout.VERTICAL);
            contentContainer.addView(spellsContainer);
        } else {
            spellsContainer.removeAllViews();
        }

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { applyFilters(); return true; }
            @Override public boolean onQueryTextChange(String newText) { applyFilters(); return true; }
        });

        sharedViewModel.fetchSpells();
        sharedViewModel.getSpells().observe(getViewLifecycleOwner(), spells -> {
            progressBar.setVisibility(View.GONE);
            if (spells != null && !spells.isEmpty()) {
                allSpells = spells;
                applyFilters();
            } else if (spells == null) {
                Toast.makeText(getContext(), "Ошибка загрузки заклинаний", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void createFilterPanel() {
        LinearLayout filterPanel = new LinearLayout(requireContext());
        filterPanel.setOrientation(LinearLayout.HORIZONTAL);
        filterPanel.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        // Фон с закруглениями
        android.graphics.drawable.GradientDrawable roundedBg = new android.graphics.drawable.GradientDrawable();
        roundedBg.setColor(getResources().getColor(R.color.secondary));
        float density = getResources().getDisplayMetrics().density;
        roundedBg.setCornerRadius(CORNER_RADIUS_FILTER_PANEL_DP * density);
        filterPanel.setBackground(roundedBg);
        filterPanel.setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12));
        LinearLayout.LayoutParams panelParams = (LinearLayout.LayoutParams) filterPanel.getLayoutParams();
        panelParams.setMargins(0, dpToPx(MARGIN_FILTER_PANEL_DP), 0, dpToPx(MARGIN_FILTER_PANEL_DP));
        filterPanel.setLayoutParams(panelParams);

        levelSpinner = createSpinner(getLevelOptions());
        schoolSpinner = createSpinner(getSchoolOptions());
        resetFiltersButton = new Button(requireContext());
        resetFiltersButton.setText("Сбросить");
        resetFiltersButton.setBackgroundResource(R.drawable.handbook_buttons_rounded);
        resetFiltersButton.setTextColor(getResources().getColor(R.color.secondary));
        resetFiltersButton.setOnClickListener(v -> {
            levelSpinner.setSelection(0);
            schoolSpinner.setSelection(0);
            applyFilters();
        });

        filterPanel.addView(levelSpinner, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        filterPanel.addView(schoolSpinner, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        filterPanel.addView(resetFiltersButton, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        contentContainer.addView(filterPanel);
    }

    private Spinner createSpinner(List<String> options) {
        Spinner spinner = new Spinner(requireContext());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                R.layout.spinner_item, options);
        adapter.setDropDownViewResource(R.layout.dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { applyFilters(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        return spinner;
    }

    private List<String> getLevelOptions() {
        List<String> options = new ArrayList<>();
        options.add("Ур.");
        options.add("Заговоры");
        for (int i = 1; i <= 9; i++) options.add(i + " уровень");
        return options;
    }

    private List<String> getSchoolOptions() {
        return Arrays.asList("Шк.", "Воплощение", "Вызов", "Иллюзия", "Некромантия",
                "Ограждение", "Очарование", "Преобразование", "Прорицание");
    }

    private void applyFilters() {
        if (allSpells.isEmpty()) return;
        Integer selectedLevel = null;
        String selectedLevelStr = levelSpinner.getSelectedItem().toString();
        if (!selectedLevelStr.equals("Ур.")) {
            selectedLevel = selectedLevelStr.equals("Заговоры") ? 0 : Integer.parseInt(selectedLevelStr.split(" ")[0]);
        }
        String selectedSchool = schoolSpinner.getSelectedItem().toString();
        if (selectedSchool.equals("Шк.")) selectedSchool = null;
        filterSpells(searchView.getQuery().toString(), selectedLevel, selectedSchool);
    }

    private void filterSpells(String query, Integer levelFilter, String schoolFilter) {
        List<Spell> filtered = new ArrayList<>(allSpells);
        if (query != null && !query.isEmpty()) {
            filtered.removeIf(s -> !s.getName().toLowerCase().contains(query.toLowerCase()));
        }
        if (levelFilter != null) {
            filtered.removeIf(s -> s.getLevel() != levelFilter);
        }
        if (schoolFilter != null && !schoolFilter.isEmpty()) {
            filtered.removeIf(s -> !s.getSchool().toLowerCase().contains(schoolFilter.toLowerCase()));
        }
        displaySpellsList(filtered);
    }

    private void displaySpellsList(List<Spell> spells) {
        if (spellsContainer == null) return;
        spellsContainer.removeAllViews();
        Map<Integer, List<Spell>> grouped = new LinkedHashMap<>();
        for (Spell s : spells) {
            int level = s.getLevel();
            if (!grouped.containsKey(level)) grouped.put(level, new ArrayList<>());
            grouped.get(level).add(s);
        }
        for (Map.Entry<Integer, List<Spell>> entry : grouped.entrySet()) {
            int level = entry.getKey();
            String levelTitle = level == 0 ? "Заговоры" : level + " уровень";
            addSectionTitle(levelTitle, spellsContainer);
            LinearLayout spellsLayout = new LinearLayout(requireContext());
            spellsLayout.setOrientation(LinearLayout.VERTICAL);
            int marginPx = dpToPx(MARGIN_BUTTONS_VERTICAL_DP);
            for (Spell spell : entry.getValue()) {
                Button btn = createStyledButton(spell.getName());
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) btn.getLayoutParams();
                params.setMargins(0, marginPx, 0, marginPx);
                btn.setLayoutParams(params);
                btn.setOnClickListener(v -> openSpellDetail(spell.getUrl()));
                spellsLayout.addView(btn);
            }
            spellsContainer.addView(spellsLayout);
        }
    }

    private void openSpellDetail(String url) {
        progressBar.setVisibility(View.VISIBLE);
        contentContainer.removeAllViews();
        sharedViewModel.fetchSpellDetail(url);
    }

    private void displaySpellDetail(SpellDetail spell) {
        contentContainer.removeAllViews();
        searchView.setVisibility(View.GONE); // Поисковая строка неактивна

        addTitle(spell.getName() + " (" + (spell.getLevel() == 0 ? "Заговор" : spell.getLevel() + " уровень") + ")");
        addInfoRow("Школа", spell.getSchool());
        addInfoRow("Время накладывания", spell.getCastingTime());
        addInfoRow("Дистанция", spell.getRange());
        addInfoRow("Компоненты", spell.getComponents());
        addInfoRow("Длительность", spell.getDuration());
        addInfoRow("Классы", spell.getClasses());
        addSectionTitle("Описание");
        TextView desc = new TextView(requireContext());
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            desc.setText(android.text.Html.fromHtml(spell.getDescription(), android.text.Html.FROM_HTML_MODE_LEGACY));
        } else {
            desc.setText(android.text.Html.fromHtml(spell.getDescription()));
        }
        desc.setTextColor(getResources().getColor(R.color.secondary));
        desc.setLineSpacing(4, 1.2f);
        contentContainer.addView(desc);
    }

    private void addInfoRow(String label, String value) {
        if (value == null || value.isEmpty()) return;
        TextView row = new TextView(requireContext());
        row.setText(label + ": " + value);
        row.setTextColor(getResources().getColor(R.color.secondary));
        row.setPadding(0, dpToPx(4), 0, dpToPx(4));
        contentContainer.addView(row);
    }

    // =========================== WEBVIEW (ПРЕДМЕТЫ / БЕСТИАРИЙ) ===========================
    private void showWebPage(String url) {
        contentContainer.removeAllViews();
        searchView.setVisibility(View.GONE); // Поисковая строка неактивна

        WebView webView = new WebView(requireContext());
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                view.loadUrl(request.getUrl().toString());
                return true;
            }
            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
            }
        });
        webView.loadUrl(url);
        contentContainer.addView(webView);
    }

    // =========================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ UI ===========================
    private void addSectionTitle(String title) {
        addSectionTitle(title, contentContainer);
    }

    private void addSectionTitle(String title, LinearLayout container) {
        TextView textView = new TextView(requireContext());
        textView.setText(title);
        textView.setTextSize(SECTION_TITLE_TEXT_SIZE_SP);
        textView.setTextColor(getResources().getColor(R.color.accent_secondary));
        textView.setPadding(0, dpToPx(32), 0, dpToPx(16));
        container.addView(textView);
    }

    private void addCollapsibleSection(String title, ViewCreator contentCreator) {
        LinearLayout sectionLayout = new LinearLayout(requireContext());
        sectionLayout.setOrientation(LinearLayout.VERTICAL);
        sectionLayout.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView header = new TextView(requireContext());
        header.setText(title);
        header.setTextSize(SECTION_TITLE_TEXT_SIZE_SP);
        header.setTextColor(getResources().getColor(R.color.white));
        header.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
        header.setBackgroundResource(R.drawable.handbook_buttons_rounded);
        header.setClickable(true);
        header.setCompoundDrawablesWithIntrinsicBounds(arrowRight, null, null, null);
        header.setCompoundDrawablePadding(dpToPx(16));
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        headerParams.setMargins(0, dpToPx(MARGIN_SECTION_HEADER_DP), 0, dpToPx(MARGIN_SECTION_HEADER_DP));
        header.setLayoutParams(headerParams);

        View contentView = contentCreator.createView();
        contentView.setVisibility(View.GONE);

        sectionLayout.addView(header);
        sectionLayout.addView(contentView);
        contentContainer.addView(sectionLayout);

        final boolean[] isExpanded = {false};
        header.setOnClickListener(v -> {
            if (contentView.getVisibility() == View.VISIBLE) {
                contentView.setVisibility(View.GONE);
                header.setCompoundDrawablesWithIntrinsicBounds(arrowRight, null, null, null);
                isExpanded[0] = false;
            } else {
                contentView.setVisibility(View.VISIBLE);
                header.setCompoundDrawablesWithIntrinsicBounds(arrowDown, null, null, null);
                isExpanded[0] = true;
            }
        });
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }

    @FunctionalInterface
    private interface ViewCreator {
        View createView();
    }
}
