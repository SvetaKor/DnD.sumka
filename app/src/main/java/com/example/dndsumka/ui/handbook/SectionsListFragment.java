package com.example.dndsumka.ui.handbook;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dndsumka.R;
import com.example.dndsumka.adapters.SectionsAdapter;
import com.example.dndsumka.viewmodels.SharedViewModel;

import java.util.Arrays;
import java.util.List;

/**
 * Фрагмент, отображающий боковое меню справочника – список разделов.
 * Управляет кнопкой-бургером, состоянием развёрнутости меню через SharedViewModel,
 * и адаптером для RecyclerView.
 */
public class SectionsListFragment extends Fragment {

    // =========================== КОНСТАНТЫ ===========================
    /** Названия разделов справочника */
    private static final List<String> SECTIONS = Arrays.asList(
            "Классы", "Расы", "Заклинания", "Предметы/артефакты", "Бестиарий"
    );

    /** Отступ вокруг кнопки-бургера в dp */
    private static final int MENU_BUTTON_PADDING_DP = 16;

    // =========================== ПОЛЯ ===========================
    private SharedViewModel sharedViewModel;
    private RecyclerView recyclerView;
    private SectionsAdapter adapter;
    private ImageButton menuToggleButton;

    private Drawable menuOpenIcon; // иконка "меню открыто"
    private Drawable menuClosedIcon; // иконка "меню закрыто"

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ФРАГМЕНТА ===========================

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sharedViewModel = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        LinearLayout root = createRootLayout();
        setupMenuButton();
        setupRecyclerView(root);
        setupObservers();

        return root;
    }

    // =========================== ИНИЦИАЛИЗАЦИЯ UI ===========================

    /** Создаёт корневой LinearLayout с вертикальной ориентацией */
    private LinearLayout createRootLayout() {
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        return root;
    }

    /** Настраивает кнопку-бургер (иконка, отступы) */
    private void setupMenuButton() {
        menuToggleButton = new ImageButton(requireContext());
        menuToggleButton.setImageResource(R.drawable.menu);
        menuToggleButton.setBackgroundColor(Color.TRANSPARENT);
        menuToggleButton.setScaleType(ImageView.ScaleType.CENTER);
        menuToggleButton.setScaleType(ImageView.ScaleType.CENTER);

        int paddingPx = (int) (MENU_BUTTON_PADDING_DP *
                requireContext().getResources().getDisplayMetrics().density);
        menuToggleButton.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);

        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        menuToggleButton.setLayoutParams(buttonParams);

        // Загружаем иконки
        menuOpenIcon = ResourcesCompat.getDrawable(getResources(), R.drawable.menu_open, null);
        menuClosedIcon = ResourcesCompat.getDrawable(getResources(), R.drawable.menu, null);
        if (menuOpenIcon == null) menuOpenIcon = getResources().getDrawable(R.drawable.menu_open, null);
        if (menuClosedIcon == null) menuClosedIcon = getResources().getDrawable(R.drawable.menu, null);
    }

    /** Настраивает RecyclerView со списком разделов и добавляет его в корневой layout */
    private void setupRecyclerView(LinearLayout root) {
        recyclerView = new RecyclerView(requireContext());
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f // занимает всё оставшееся место под кнопкой
        ));

        adapter = new SectionsAdapter(SECTIONS, section -> sharedViewModel.selectSection(section));
        recyclerView.setAdapter(adapter);

        root.addView(menuToggleButton);
        root.addView(recyclerView);
    }

    // =========================== НАБЛЮДАТЕЛИ ===========================

    /** Подписывается на изменения состояния меню из ViewModel */
    private void setupObservers() {
        sharedViewModel.getMenuExpanded().observe(getViewLifecycleOwner(), expanded -> {
            if (adapter != null) {
                adapter.setMenuExpanded(expanded);
            }
            // Показываем/скрываем RecyclerView (при свёрнутом меню скрываем список)
            recyclerView.setVisibility(expanded ? View.VISIBLE : View.GONE);
            // Меняем иконку кнопки
            if (expanded) {
                menuToggleButton.setImageDrawable(menuOpenIcon);
            } else {
                menuToggleButton.setImageDrawable(menuClosedIcon);
            }
        });

        menuToggleButton.setOnClickListener(v -> {
            boolean current = sharedViewModel.getMenuExpanded().getValue() != null &&
                    sharedViewModel.getMenuExpanded().getValue();
            sharedViewModel.setMenuExpanded(!current);
        });
    }
}