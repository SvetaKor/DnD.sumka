package com.example.dndsumka.ui.handbook;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.constraintlayout.widget.Guideline;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import com.example.dndsumka.data.ImageHelper;
import com.example.dndsumka.R;
import com.example.dndsumka.viewmodels.SharedViewModel;
import com.example.dndsumka.ui.auth.ProfileActivity;
import com.example.dndsumka.ui.character.CharactersCatalogue;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.imageview.ShapeableImageView;

/**
 * Активность справочника (D&D правила, описания классов, рас и т.д.).
 * Использует ConstraintLayout с динамической горизонтальной направляющей (Guideline)
 * для управления шириной бокового меню. Меню может быть свёрнуто/развёрнуто через SharedViewModel.
 * Содержит два фрагмента:
 * - {@link SectionsListFragment} – список разделов
 * - {@link ContentDisplayFragment} – отображение выбранного содержимого
 */
public class HandbookActivity extends AppCompatActivity {

    // =========================== UI КОМПОНЕНТЫ ===========================
    private ConstraintLayout rootLayout;
    private Guideline guideline;
    private BottomNavigationView bottomNavigation;

    // =========================== ДАННЫЕ ===========================
    private SharedViewModel sharedViewModel;

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_handbook);
        EdgeToEdge.enable(this);
        setupBottomNavigation();

        rootLayout = findViewById(R.id.root_layout);
        guideline = findViewById(R.id.guideline);
        sharedViewModel = new ViewModelProvider(this).get(SharedViewModel.class);

        // Наблюдаем за состоянием меню (развёрнуто/свёрнуто)
        sharedViewModel.getMenuExpanded().observe(this, expanded -> {
            TransitionManager.beginDelayedTransition(rootLayout); // плавная анимация
            ConstraintSet constraintSet = new ConstraintSet();
            constraintSet.clone(rootLayout);
            if (expanded) {
                // Меню занимает 30% ширины
                constraintSet.setGuidelinePercent(guideline.getId(), 0.3f);
            } else {
                // Меню занимает 12%
                constraintSet.setGuidelinePercent(guideline.getId(), 0.12f);
            }
            constraintSet.applyTo(rootLayout);
        });

        // Загружаем фрагменты только при первом создании
        if (savedInstanceState == null) {
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            transaction.setReorderingAllowed(true);
            transaction.add(R.id.sectionsListContainer, new SectionsListFragment());
            transaction.add(R.id.contentDisplayContainer, new ContentDisplayFragment());
            transaction.commit();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateAvatarInToolbar();
    }

    // =========================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===========================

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
    private void setupBottomNavigation() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        if (bottomNavigation == null) return;

        // Устанавливаем иконки вручную
        Menu menu = bottomNavigation.getMenu();
        MenuItem charactersItem = menu.findItem(R.id.navigation_characters);
        if (charactersItem != null) {
            charactersItem.setIcon(R.drawable.catalogue);
        }
        MenuItem handbookItem = menu.findItem(R.id.navigation_handbook);
        if (handbookItem != null) {
            handbookItem.setIcon(R.drawable.handbook);
        }

        // Отключаем перекрашивание иконок
        bottomNavigation.setItemIconTintList(null);

        // Настройка слушателя
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_characters) {
                Intent intent = new Intent(this, CharactersCatalogue.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                return true;
            } else if (id == R.id.navigation_handbook) {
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
