package com.example.dndsumka.models.handbookpages;

import java.util.List;
import java.util.Map;

/**
 * Модель данных для класса D&D.
 * Содержит всю информацию о классе
 */
public class DnDClass {

    // =========================== ПОЛЯ ===========================
    private String name; // название класса
    private String hitDie; // кость хитов
    private Map<String, String> proficiencies; // владения: доспехи, оружие, спасброски, навыки
    private List<ClassLevelInfo> levelTable; // таблица развития по уровням
    private List<ClassFeature> features; // основные классовые умения
    private List<Subclass> subclasses; // архетипы (подклассы)

    // =========================== КОНСТРУКТОР ===========================
    public DnDClass(String name, String hitDie, Map<String, String> proficiencies,
                    List<ClassLevelInfo> levelTable, List<ClassFeature> features,
                    List<Subclass> subclasses) {
        this.name = name;
        this.hitDie = hitDie;
        this.proficiencies = proficiencies;
        this.levelTable = levelTable;
        this.features = features;
        this.subclasses = subclasses;
    }

    // =========================== ГЕТТЕРЫ ===========================
    public String getName() { return name; }
    public String getHitDie() { return hitDie; }
    public Map<String, String> getProficiencies() { return proficiencies; }
    public List<ClassLevelInfo> getLevelTable() { return levelTable; }
    public List<ClassFeature> getFeatures() { return features; }
    public List<Subclass> getSubclasses() { return subclasses; }

    // =========================== ВНУТРЕННИЕ КЛАССЫ ===========================

    /** Информация об одном уровне класса (строка таблицы) */
    public static class ClassLevelInfo {
        public int level; // уровень
        public int proficiencyBonus; // бонус мастерства
        public String features; // умения, получаемые на этом уровне
        public Map<String, String> extra; // дополнительные поля (зависит от класса)

        public ClassLevelInfo(int level, int proficiencyBonus, String features, Map<String, String> extra) {
            this.level = level;
            this.proficiencyBonus = proficiencyBonus;
            this.features = features;
            this.extra = extra;
        }
    }

    /** Классовое умение (способность) */
    public static class ClassFeature {
        public String id; // идентификатор (якорь на странице)
        public String name; // название умения
        public String description; // описание
        public int level; // уровень, на котором получается (может быть 0, если не указан)

        public ClassFeature(String id, String name, String description, int level) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.level = level;
        }
    }

    /** Подкласс (архетип) */
    public static class Subclass {
        public String name; // название архетипа
        public List<ClassFeature> features; // умения архетипа

        public Subclass(String name, List<ClassFeature> features) {
            this.name = name;
            this.features = features;
        }
    }
}
