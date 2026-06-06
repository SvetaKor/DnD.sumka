package com.example.dndsumka.models.handbookpages;

import java.util.List;

/**
 * Детальная информация о расе.
 * Содержит название и список разделов (RaceSection) с html-содержимым.
 */
public class RaceDetail {

    // =========================== ПОЛЯ ===========================
    private String name; // название расы
    private List<RaceSection> sections; // разделы описания

    // =========================== КОНСТРУКТОР ===========================
    public RaceDetail(String name, List<RaceSection> sections) {
        this.name = name;
        this.sections = sections;
    }

    // =========================== ГЕТТЕРЫ ===========================
    public String getName() {
        return name;
    }

    public List<RaceSection> getSections() {
        return sections;
    }
}
