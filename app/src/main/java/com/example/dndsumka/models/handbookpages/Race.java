package com.example.dndsumka.models.handbookpages;

/**
 * Модель данных для краткой информации о расе.
 * Содержит название расы и ссылку на страницу с подробным описанием.
 */
public class Race {

    // =========================== ПОЛЯ ===========================
    private String name; // название расы
    private String url; // URL страницы расы на dnd.su

    // =========================== КОНСТРУКТОР ===========================
    public Race(String name, String url) {
        this.name = name;
        this.url = url;
    }

    // =========================== ГЕТТЕРЫ ===========================
    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }
}
