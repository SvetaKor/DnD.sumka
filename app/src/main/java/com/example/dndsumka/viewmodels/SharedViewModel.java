package com.example.dndsumka.viewmodels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.dndsumka.data.Repository;
import com.example.dndsumka.models.handbookpages.DnDClass;
import com.example.dndsumka.models.handbookpages.Race;
import com.example.dndsumka.models.handbookpages.RaceDetail;
import com.example.dndsumka.models.handbookpages.Spell;
import com.example.dndsumka.models.handbookpages.SpellDetail;

import java.util.List;

/**
 * ViewModel для активности HandbookActivity.
 * Хранит состояние выбранного раздела, состояние меню (развёрнуто/свёрнуто),
 * а также предоставляет LiveData для классов, рас, заклинаний и т.д.
 * Делегирует сетевые запросы репозиторию.
 */
public class SharedViewModel extends ViewModel {

    // =========================== СОСТОЯНИЕ ИНТЕРФЕЙСА ===========================
    private final MutableLiveData<String> selectedSection = new MutableLiveData<>();
    private final MutableLiveData<Boolean> menuExpanded = new MutableLiveData<>(true);

    // =========================== ДАННЫЕ (КЛАССЫ) ===========================
    private final MutableLiveData<String> selectedClassName = new MutableLiveData<>();

    // =========================== ДАННЫЕ (РАСЫ) ===========================
    private final MutableLiveData<List<Race>> races = new MutableLiveData<>();
    private final MutableLiveData<String> selectedRaceUrl = new MutableLiveData<>();
    private final MutableLiveData<RaceDetail> currentRaceDetail = new MutableLiveData<>();

    // =========================== ДАННЫЕ (ЗАКЛИНАНИЯ) ===========================
    private final MutableLiveData<List<Spell>> spells = new MutableLiveData<>();
    private final MutableLiveData<SpellDetail> currentSpellDetail = new MutableLiveData<>();

    // =========================== РЕПОЗИТОРИЙ ===========================
    private final Repository repository = new Repository();

    // =========================== КОНСТРУКТОР ===========================
    public SharedViewModel() {
        // Подписываемся на данные из репозитория и пробрасываем в LiveData ViewModel
        repository.getRacesLiveData().observeForever(races::setValue);
        repository.getCurrentRaceDetailLiveData().observeForever(currentRaceDetail::setValue);
        repository.getSpellsLiveData().observeForever(spells::setValue);
        repository.getCurrentSpellDetailLiveData().observeForever(currentSpellDetail::setValue);
    }

    // =========================== РАЗДЕЛЫ ===========================
    public void selectSection(String sectionId) {
        selectedSection.setValue(sectionId);
    }

    public LiveData<String> getSelectedSection() {
        return selectedSection;
    }

    // =========================== МЕНЮ ===========================
    public void setMenuExpanded(boolean expanded) {
        menuExpanded.setValue(expanded);
    }

    public LiveData<Boolean> getMenuExpanded() {
        return menuExpanded;
    }

    // =========================== КЛАССЫ ===========================
    public void selectClass(String className) {
        selectedClassName.setValue(className);
        repository.fetchClass(className);
    }

    public LiveData<String> getSelectedClassName() {
        return selectedClassName;
    }

    public LiveData<DnDClass> getCurrentClass() {
        return repository.getCurrentClassLiveData();
    }

    // =========================== РАСЫ ===========================
    public LiveData<List<Race>> getRaces() {
        return races;
    }

    public void fetchRaces() {
        repository.fetchRaces();
    }

    public void selectRace(String url, String raceName) {
        selectedRaceUrl.setValue(raceName);
        repository.fetchRaceDetail(url);
    }

    public LiveData<String> getSelectedRaceUrl() {
        return selectedRaceUrl;
    }

    public LiveData<RaceDetail> getCurrentRaceDetail() {
        return currentRaceDetail;
    }

    // =========================== ЗАКЛИНАНИЯ ===========================
    public LiveData<List<Spell>> getSpells() {
        return spells;
    }

    public void fetchSpells() {
        repository.fetchSpells();
    }

    public LiveData<SpellDetail> getCurrentSpellDetail() {
        return currentSpellDetail;
    }

    public void fetchSpellDetail(String url) {
        repository.fetchSpellDetail(url);
    }
}
