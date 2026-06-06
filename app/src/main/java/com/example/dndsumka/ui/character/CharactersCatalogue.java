package com.example.dndsumka.ui.character;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dndsumka.models.Character;
import com.example.dndsumka.adapters.CharacterListAdapter;
import com.example.dndsumka.data.CharacterStorage;
import com.example.dndsumka.ui.handbook.HandbookActivity;
import com.example.dndsumka.data.ImageHelper;
import com.example.dndsumka.ui.auth.ProfileActivity;
import com.example.dndsumka.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.List;

/**
 * Активность каталога персонажей.
 * Отображает список всех персонажей текущего пользователя с возможностью
 * редактирования, удаления или создания нового.
 */
public class CharactersCatalogue extends AppCompatActivity {

    // =========================== КОНСТАНТЫ ===========================
    /** Ключ для передачи ID персонажа в Intent */
    public static final String EXTRA_CHARACTER_ID = "character_id";

    // =========================== UI КОМПОНЕНТЫ ===========================
    private RecyclerView charactersRecyclerView;
    private CharacterListAdapter adapter;
    private BottomNavigationView bottomNavigation;

    // =========================== ДАННЫЕ ===========================
    private CharacterStorage storage;

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_characters_catalogue);
        setupBottomNavigation();

        storage = new CharacterStorage(this);
        charactersRecyclerView = findViewById(R.id.charactersRecyclerView);
        charactersRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new CharacterListAdapter(new CharacterListAdapter.OnCharacterClickListener() {
            @Override
            public void onEditClick(Character character) {
                Log.d("CharactersCatalogue", "Edit clicked: " + character.getName() + ", id = " + character.getId());
                openCharacterForEdit(character.getId());
            }

            @Override
            public void onDeleteClick(Character character) {
                storage.deleteCharacter(character.getId());
                refreshCharacterList();
                Toast.makeText(CharactersCatalogue.this, "Персонаж удалён", Toast.LENGTH_SHORT).show();
            }
        });
        charactersRecyclerView.setAdapter(adapter);

        refreshCharacterList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCharacterList(); // обновляем после возврата из конструктора
        updateAvatarInToolbar();
    }

    // =========================== ОТОБРАЖЕНИЕ СПИСКА ===========================

    /** Обновляет список персонажей с помощью адаптера и показывает сообщение, если список пуст  */
    private void refreshCharacterList() {
        List<Character> characters = storage.loadCharacters();
        adapter.submitList(characters);

        TextView emptyView = findViewById(R.id.emptyView);
        if (emptyView != null) {
            emptyView.setVisibility(characters.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    // =========================== НАВИГАЦИЯ ===========================

    /** Открывает активность редактирования персонажа */
    private void openCharacterForEdit(String id) {
        Log.d("CharactersCatalogue", "Opening edit with id: " + id);
        Intent intent = new Intent(this, CharacterConstructor.class);
        intent.putExtra(EXTRA_CHARACTER_ID, id);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }

    /** Создание нового персонажа */
    public void newCharacter(View view) {
        Intent intent = new Intent(this, CharacterConstructor.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }

    /** Инициализация нижней панели меню */
    private void setupBottomNavigation() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        if (bottomNavigation == null) return;

        Menu menu = bottomNavigation.getMenu();
        MenuItem charactersItem = menu.findItem(R.id.navigation_characters);
        if (charactersItem != null) {
            charactersItem.setIcon(R.drawable.catalogue);
        }
        MenuItem handbookItem = menu.findItem(R.id.navigation_handbook);
        if (handbookItem != null) {
            handbookItem.setIcon(R.drawable.handbook);
        }

        bottomNavigation.setItemIconTintList(null);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_characters) {
                return true;
            } else if (id == R.id.navigation_handbook) {
                Intent intent = new Intent(this, HandbookActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
                return true;
            }
            return false;
        });
    }

    /** Открыть профиль */
    public void openProfile(View view) {
        Intent intent = new Intent(this, ProfileActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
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
}
