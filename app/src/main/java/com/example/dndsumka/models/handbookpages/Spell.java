package com.example.dndsumka.models.handbookpages;

/**
 * Краткая информация о заклинании (для списка).
 * Содержит название, уровень, школу, компоненты и признак концентрации.
 */
public class Spell {

    // =========================== ПОЛЯ ===========================
    private String name; // название заклинания
    private String url; // ссылка на страницу с подробным описанием
    private int level; // уровень (0 = заговор, 1..9)
    private String school; // школа магии

    // =========================== КОНСТРУКТОР ===========================
    public Spell(String name, String url, int level, String school) {
        this.name = name;
        this.url = url;
        this.level = level;
        this.school = school;
    }

    // =========================== ГЕТТЕРЫ ===========================
    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public int getLevel() {
        return level;
    }

    public String getSchool() {
        return school;
    }
}
