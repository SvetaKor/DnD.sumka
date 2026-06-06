package com.example.dndsumka.models;

/**
 * Модель данных персонажа для игры D&D.
 * Содержит полную информацию о персонаже: характеристики, параметры, биографию.
 */
public class Character {

    // =========================== ИДЕНТИФИКАЦИЯ ===========================
    private String id; // уникальный идентификатор
    private String name; // имя персонажа
    private int level; // уровень
    private String characterClass; // класс
    private String race; // раса
    private String background; // предыстория
    private String alignment; // мировоззрение

    // =========================== ХАРАКТЕРИСТИКИ ===========================
    private int strength; // сила (STR)
    private int dexterity; // ловкость (DEX)
    private int constitution; // телосложение (CON)
    private int intelligence; // интеллект (INT)
    private int wisdom; // мудрость (WIS)
    private int charisma; // харизма (CHA)

    // =========================== БОЕВЫЕ ПАРАМЕТРЫ ===========================
    private int currentHp; // текущие хиты
    private int maxHp; // максимальные хиты
    private int speed; // скорость передвижения
    private int armorClass; // класс доспеха

    // =========================== ФИЗИЧЕСКИЕ ДАННЫЕ ===========================
    private int height; // рост
    private int weight; // вес
    private int age; // возраст

    // =========================== ОПИСАНИЕ И ЛИЧНОСТЬ ===========================
    private String biography; // биография
    private String appearance; // внешность
    private String ideals; // идеалы
    private String flaws; // слабости

    // =========================== МЕДИА ===========================
    private String portraitPath; // путь к файлу портрета во внутреннем хранилище

    // =========================== ГЕТТЕРЫ И СЕТТЕРЫ ===========================
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public String getCharacterClass() {
        return characterClass;
    }

    public void setCharacterClass(String characterClass) {
        this.characterClass = characterClass;
    }

    public String getRace() {
        return race;
    }

    public void setRace(String race) {
        this.race = race;
    }

    public String getBackground() {
        return background;
    }

    public void setBackground(String background) {
        this.background = background;
    }

    public String getAlignment() {
        return alignment;
    }

    public void setAlignment(String alignment) {
        this.alignment = alignment;
    }

    public int getStrength() {
        return strength;
    }

    public void setStrength(int strength) {
        this.strength = strength;
    }

    public int getDexterity() {
        return dexterity;
    }

    public void setDexterity(int dexterity) {
        this.dexterity = dexterity;
    }

    public int getConstitution() {
        return constitution;
    }

    public void setConstitution(int constitution) {
        this.constitution = constitution;
    }

    public int getIntelligence() {
        return intelligence;
    }

    public void setIntelligence(int intelligence) {
        this.intelligence = intelligence;
    }

    public int getWisdom() {
        return wisdom;
    }

    public void setWisdom(int wisdom) {
        this.wisdom = wisdom;
    }

    public int getCharisma() {
        return charisma;
    }

    public void setCharisma(int charisma) {
        this.charisma = charisma;
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public void setCurrentHp(int currentHp) {
        this.currentHp = currentHp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setMaxHp(int maxHp) {
        this.maxHp = maxHp;
    }

    public int getSpeed() {
        return speed;
    }

    public void setSpeed(int speed) {
        this.speed = speed;
    }

    public int getArmorClass() {
        return armorClass;
    }

    public void setArmorClass(int armorClass) {
        this.armorClass = armorClass;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getBiography() {
        return biography;
    }

    public void setBiography(String biography) {
        this.biography = biography;
    }

    public String getAppearance() {
        return appearance;
    }

    public void setAppearance(String appearance) {
        this.appearance = appearance;
    }

    public String getIdeals() {
        return ideals;
    }

    public void setIdeals(String ideals) {
        this.ideals = ideals;
    }

    public String getFlaws() {
        return flaws;
    }

    public void setFlaws(String flaws) {
        this.flaws = flaws;
    }

    public String getPortraitPath() {
        return portraitPath;
    }

    public void setPortraitPath(String portraitPath) {
        this.portraitPath = portraitPath;
    }
}
