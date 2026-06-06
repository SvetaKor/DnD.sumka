package com.example.dndsumka.models.handbookpages;

/**
 * Детальное описание заклинания.
 * Содержит все параметры.
 */
public class SpellDetail {

    // =========================== ПОЛЯ ===========================
    private String name; // название заклинания
    private int level; // уровень (0 — заговор)
    private String school; // школа магии
    private String castingTime; // время накладывания
    private String range; // дистанция
    private String components; // компоненты: В, С, М, К (вербальные, соматические, материальные, концентрация)
    private String duration; // длительность
    private String classes; // какие классы могут использовать
    private String description; // полное описание в HTML

    // =========================== КОНСТРУКТОР ===========================
    public SpellDetail(String name, int level, String school, String castingTime,
                       String range, String components, String duration,
                       String classes, String description) {
        this.name = name;
        this.level = level;
        this.school = school;
        this.castingTime = castingTime;
        this.range = range;
        this.components = components;
        this.duration = duration;
        this.classes = classes;
        this.description = description;
    }

    // =========================== ГЕТТЕРЫ ===========================
    public String getName() {
        return name;
    }

    public int getLevel() {
        return level;
    }

    public String getSchool() {
        return school;
    }

    public String getCastingTime() {
        return castingTime;
    }

    public String getRange() {
        return range;
    }

    public String getComponents() {
        return components;
    }

    public String getDuration() {
        return duration;
    }

    public String getClasses() {
        return classes;
    }

    public String getDescription() {
        return description;
    }
}
