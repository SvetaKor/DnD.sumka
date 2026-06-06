package com.example.dndsumka.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.dndsumka.R;
import com.example.dndsumka.ui.character.CharactersCatalogue;

/**
 * Главная активность приложения.
 * Отображает стартовый экран и служит точкой входа.
 * По нажатию кнопки переходит к каталогу персонажей.
 */
public class MainActivity extends AppCompatActivity {

    // =========================== ЖИЗНЕННЫЙ ЦИКЛ ===========================a

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
    }

    // =========================== ОБРАБОТЧИКИ СОБЫТИЙ ===========================

    /**
     * Обработчик кнопки входа в приложение.
     * @param view кнопка, вызвавшая метод
     */
    public void enterApp(View view) {
        Intent intent = new Intent(this, CharactersCatalogue.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }
}
