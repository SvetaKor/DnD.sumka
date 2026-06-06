package com.example.dndsumka.models.handbookpages;

/**
 * Один раздел в описании расы.
 * Содержит заголовок и html-контент.
 */
public class RaceSection {

    // =========================== ПОЛЯ ===========================
    private String title; // заголовок раздела
    private String content; // содержимое в формате HTML

    // =========================== КОНСТРУКТОР ===========================
    public RaceSection(String title, String content) {
        this.title = title;
        this.content = content;
    }

    // =========================== ГЕТТЕРЫ ===========================
    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }
}
