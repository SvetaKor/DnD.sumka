package com.example.dndsumka.data;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.dndsumka.models.handbookpages.DnDClass;
import com.example.dndsumka.models.handbookpages.Race;
import com.example.dndsumka.models.handbookpages.RaceDetail;
import com.example.dndsumka.models.handbookpages.RaceSection;
import com.example.dndsumka.models.handbookpages.Spell;
import com.example.dndsumka.models.handbookpages.SpellDetail;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Репозиторий для загрузки данных с dnd.su (классы, расы, заклинания).
 * Использует Jsoup для парсинга HTML и JSON для заклинаний.
 * Все сетевые запросы выполняются в фоновом потоке.
 */
public class Repository {

    // =========================== КОНСТАНТЫ ===========================
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36";
    private static final String BASE_URL = "https://dnd.su";

    // URLs
    private static final String RACES_URL = BASE_URL + "/race/";
    private static final String SPELLS_INDEX_URL = BASE_URL + "/piece/spells/index-list/";

    // CSS селекторы
    private static final String CLASS_TABLE_SELECTOR = "table.class_table";
    private static final String H1_CENTER_PAGE_TITLE = "h1.center-page_title a";
    private static final String ADDITIONAL_INFO_BLOCK = ".additionalInfo:has(h3:contains(Хиты, владение и снаряжение))";
    private static final String HIT_DIE_PARAGRAPH = "p:matches(Кость Хитов)";
    private static final String HIT_DIE_PATTERN = "\\d+к\\d+";
    private static final String FEATURE_HEADER_SELECTOR = "h3.underlined[id^=feature]";
    private static final String SUBCLASS_HEADER_SELECTOR = "h2.bigSectionTitle";

    // =========================== ПОЛЯ ===========================
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<DnDClass> currentClassLiveData = new MutableLiveData<>();
    private final Map<String, String> classUrls = new HashMap<>();
    private final MutableLiveData<List<Race>> racesLiveData = new MutableLiveData<>();
    private final MutableLiveData<RaceDetail> currentRaceDetailLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<Spell>> spellsLiveData = new MutableLiveData<>();
    private final MutableLiveData<SpellDetail> currentSpellDetailLiveData = new MutableLiveData<>();

    // =========================== КОНСТРУКТОР ===========================
    public Repository() {
        initClassUrls();
    }

    /** Заполняет соответствия имён классов и URL на dnd.su */
    private void initClassUrls() {
        classUrls.put("Варвар", "https://dnd.su/class/87-barbarian/");
        classUrls.put("Бард", "https://dnd.su/class/88-bard/");
        classUrls.put("Жрец", "https://dnd.su/class/89-cleric/");
        classUrls.put("Друид", "https://dnd.su/class/90-druid/");
        classUrls.put("Воин", "https://dnd.su/class/91-fighter/");
        classUrls.put("Монах", "https://dnd.su/class/93-monk/");
        classUrls.put("Паладин", "https://dnd.su/class/94-paladin/");
        classUrls.put("Следопыт", "https://dnd.su/class/97-ranger/");
        classUrls.put("Плут", "https://dnd.su/class/99-rogue/");
        classUrls.put("Чародей", "https://dnd.su/class/101-sorcerer/");
        classUrls.put("Колдун", "https://dnd.su/class/104-warlock/");
        classUrls.put("Волшебник", "https://dnd.su/class/105-wizard/");
        classUrls.put("Изобретатель", "https://dnd.su/class/137-artificer/");
    }

    // =========================== ПУБЛИЧНЫЕ МЕТОДЫ ===========================
    public LiveData<DnDClass> getCurrentClassLiveData() {
        return currentClassLiveData;
    }

    public LiveData<List<Race>> getRacesLiveData() {
        return racesLiveData;
    }

    public LiveData<RaceDetail> getCurrentRaceDetailLiveData() {
        return currentRaceDetailLiveData;
    }

    public LiveData<List<Spell>> getSpellsLiveData() {
        return spellsLiveData;
    }

    public LiveData<SpellDetail> getCurrentSpellDetailLiveData() {
        return currentSpellDetailLiveData;
    }

    // =========================== КЛАССЫ ===========================

    /**
     * Асинхронно загружает и парсит информацию о классе.
     *
     * @param className название класса (должно быть ключом в classUrls)
     */
    public void fetchClass(String className) {
        String url = classUrls.get(className);
        if (url == null) {
            currentClassLiveData.postValue(null);
            return;
        }

        executor.execute(() -> {
            try {
                Document doc = Jsoup.connect(url).userAgent(USER_AGENT).get();

                String parsedName = doc.select(H1_CENTER_PAGE_TITLE).first().text();
                Element infoBlock = doc.select(ADDITIONAL_INFO_BLOCK).first();
                String hitDie = parseHitDie(infoBlock);
                Map<String, String> proficiencies = parseProficiencies(infoBlock);
                List<DnDClass.ClassLevelInfo> levelTable = parseClassTable(className, doc);
                List<DnDClass.ClassFeature> features = parseClassFeatures(doc);
                List<DnDClass.Subclass> subclasses = parseSubclasses(doc);

                DnDClass dndClass = new DnDClass(parsedName, hitDie, proficiencies, levelTable, features, subclasses);
                currentClassLiveData.postValue(dndClass);

            } catch (IOException e) {
                Log.e("Repository", "Error fetching class: " + className, e);
                currentClassLiveData.postValue(null);
            }
        });
    }

    /** Извлекает кость хитов из блока информации */
    private String parseHitDie(Element infoBlock) {
        if (infoBlock == null) return "";
        Element hitDieParagraph = infoBlock.select(HIT_DIE_PARAGRAPH).first();
        if (hitDieParagraph == null) return "";
        String fullText = hitDieParagraph.text();
        Pattern pattern = Pattern.compile(HIT_DIE_PATTERN);
        Matcher matcher = pattern.matcher(fullText);
        return matcher.find() ? matcher.group() : "";
    }

    /** Извлекает владения (доспехи, оружие, спасброски, навыки) */
    private Map<String, String> parseProficiencies(Element infoBlock) {
        Map<String, String> proficiencies = new HashMap<>();
        if (infoBlock == null) return proficiencies;
        proficiencies.put("armor", extractTextAfterLabel(infoBlock, "Доспехи:"));
        proficiencies.put("weapons", extractTextAfterLabel(infoBlock, "Оружие:"));
        proficiencies.put("savingThrows", extractTextAfterLabel(infoBlock, "Спасброски:"));
        proficiencies.put("skills", extractTextAfterLabel(infoBlock, "Навыки:"));
        return proficiencies;
    }

    private String extractTextAfterLabel(Element parent, String label) {
        Element p = parent.select("p:contains(" + label + ")").first();
        return p != null ? p.text().replace(label, "").trim() : "";
    }

    /** Парсит таблицу уровней класса в зависимости от типа класса */
    private List<DnDClass.ClassLevelInfo> parseClassTable(String className, Document doc) {
        Element mainTable = doc.select(CLASS_TABLE_SELECTOR).first();
        if (mainTable == null) return new ArrayList<>();
        Elements rows = mainTable.select("tbody tr");
        if (rows.isEmpty()) return new ArrayList<>();

        String classType = getClassType(className);
        List<DnDClass.ClassLevelInfo> levelTable = new ArrayList<>();

        for (int i = 1; i < rows.size(); i++) {
            Element row = rows.get(i);
            Elements cells = row.select("td");
            try {
                DnDClass.ClassLevelInfo info = parseRowByType(classType, cells);
                if (info != null) levelTable.add(info);
            } catch (Exception e) {
                Log.e("TableParse", "Error parsing row " + i + " for class " + className, e);
            }
        }
        return levelTable;
    }

    /** Определяет тип класса для выбора схемы парсинга таблицы */
    private String getClassType(String className) {
        switch (className) {
            case "Варвар": return "barbarian";
            case "Воин": return "fighter";
            case "Плут": return "rogue";
            case "Паладин":
            case "Следопыт": return "paladin_ranger";
            case "Бард": return "bard";
            case "Чародей": return "sorcerer";
            case "Волшебник":
            case "Друид":
            case "Жрец": return "divine_caster";
            case "Колдун": return "warlock";
            case "Изобретатель": return "artificer";
            case "Монах": return "monk";
            default: return "unknown";
        }
    }

    /** Парсит одну строку таблицы в зависимости от типа класса */
    private DnDClass.ClassLevelInfo parseRowByType(String type, Elements cells) {
        switch (type) {
            case "barbarian":
                if (cells.size() >= 5) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("rages", cells.get(3).text());
                    extra.put("rageDamage", cells.get(4).text());
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "fighter":
                if (cells.size() >= 3) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    return new DnDClass.ClassLevelInfo(level, prof, features, new HashMap<>());
                }
                break;
            case "rogue":
                if (cells.size() >= 4) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(3).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("stealthAttack", cells.get(2).text());
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "paladin_ranger":
                if (cells.size() >= 8) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("slot1", cells.get(3).text());
                    extra.put("slot2", cells.get(4).text());
                    extra.put("slot3", cells.get(5).text());
                    extra.put("slot4", cells.get(6).text());
                    extra.put("slot5", cells.get(7).text());
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "bard":
                if (cells.size() >= 14) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("cantrips", cells.get(3).text());
                    extra.put("spellsKnown", cells.get(4).text());
                    for (int s = 0; s < 9; s++) {
                        extra.put("slot" + (s+1), cells.get(5 + s).text());
                    }
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "sorcerer":
                if (cells.size() >= 15) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(3).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("sorceryPoints", cells.get(2).text());
                    extra.put("cantrips", cells.get(4).text());
                    extra.put("spellsKnown", cells.get(5).text());
                    for (int s = 0; s < 9; s++) {
                        extra.put("slot" + (s+1), cells.get(6 + s).text());
                    }
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "divine_caster":
                if (cells.size() >= 13) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("cantrips", cells.get(3).text());
                    extra.put("spellsKnown", "—");
                    for (int s = 0; s < 9; s++) {
                        extra.put("slot" + (s+1), cells.get(4 + s).text());
                    }
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "warlock":
                if (cells.size() >= 8) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("cantrips", cells.get(3).text());
                    extra.put("spellsKnown", cells.get(4).text());
                    extra.put("spellCells", cells.get(5).text());
                    extra.put("cellsLevel", cells.get(6).text());
                    extra.put("appealsKnown", cells.get(7).text());
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                } else {
                    Log.w("TableParse", "Warlock table has unexpected columns: " + cells.size());
                }
                break;
            case "artificer":
                if (cells.size() >= 9) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("infusions_known", cells.get(3).text());
                    extra.put("infused_items", cells.get(4).text());
                    extra.put("cantrips", cells.get(5).text());
                    for (int s = 0; s < 5; s++) {
                        extra.put("slot" + (s+1), cells.get(6 + s).text());
                    }
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            case "monk":
                if (cells.size() >= 6) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(5).text();
                    Map<String, String> extra = new HashMap<>();
                    extra.put("martialArts", cells.get(2).text());
                    extra.put("kiPoints", cells.get(3).text());
                    extra.put("unarmoredSpeed", cells.get(4).text());
                    return new DnDClass.ClassLevelInfo(level, prof, features, extra);
                }
                break;
            default: // unknown
                if (cells.size() >= 3) {
                    int level = Integer.parseInt(cells.get(0).text());
                    int prof = Integer.parseInt(cells.get(1).text().replace("+", ""));
                    String features = cells.get(2).text();
                    return new DnDClass.ClassLevelInfo(level, prof, features, new HashMap<>());
                }
        }
        return null;
    }

    /** Парсит основные классовые умения */
    private List<DnDClass.ClassFeature> parseClassFeatures(Document doc) {
        List<DnDClass.ClassFeature> featuresList = new ArrayList<>();
        Elements featureHeaders = doc.select(FEATURE_HEADER_SELECTOR);
        for (Element header : featureHeaders) {
            String id = header.attr("id");
            String name = header.text();
            Element p = header.nextElementSibling();
            StringBuilder description = new StringBuilder();
            while (p != null && !p.tagName().equals("h3")) {
                description.append(p.text()).append(" ");
                p = p.nextElementSibling();
                if (p == null || p.hasClass("underlined")) break;
            }
            featuresList.add(new DnDClass.ClassFeature(id, name, description.toString().trim(), 0));
        }
        return featuresList;
    }

    /** Парсит подклассы (архетипы) */
    private List<DnDClass.Subclass> parseSubclasses(Document doc) {
        List<DnDClass.Subclass> subclasses = new ArrayList<>();
        Elements pathHeaders = doc.select(SUBCLASS_HEADER_SELECTOR);
        for (Element pathHeader : pathHeaders) {
            String pathName = extractSubclassName(pathHeader);
            if (pathName.isEmpty()) continue;

            Element wrapper = findWrapperAfterHeader(pathHeader);
            if (wrapper == null) continue;

            // Проверяем наличие умений
            Elements pathFeatureHeaders = wrapper.select("h3.smallSectionTitle");
            if (pathFeatureHeaders.isEmpty()) continue;

            wrapper.select("div.table-wrapper, table, .rolltable, .class_table, .additionalInfo").remove();
            List<DnDClass.ClassFeature> pathFeatures = new ArrayList<>();
            for (Element featHeader : pathFeatureHeaders) {
                String featName = featHeader.text();
                Element descElem = featHeader.nextElementSibling();
                StringBuilder description = new StringBuilder();
                while (descElem != null && !descElem.tagName().equals("h3")) {
                    description.append(descElem.text()).append(" ");
                    descElem = descElem.nextElementSibling();
                    if (descElem == null || descElem.hasClass("smallSectionTitle")) break;
                }
                pathFeatures.add(new DnDClass.ClassFeature(featName, featName, description.toString().trim(), 0));
            }
            subclasses.add(new DnDClass.Subclass(pathName, pathFeatures));
        }
        return subclasses;
    }

    private String extractSubclassName(Element header) {
        Element nameSpan = header.select("span[id^=primal], span[id^=archetype]").first();
        String pathName = (nameSpan != null) ? nameSpan.text() : header.ownText().trim();
        if (pathName.isEmpty()) pathName = header.text().trim();
        // Фильтруем ложные заголовки
        if (pathName.isEmpty() ||
                pathName.contains("Углублённая предыстория") ||
                pathName.contains("XGE") || pathName.contains("TCE") ||
                pathName.contains("Источник:") || pathName.length() < 3 ||
                pathName.contains("Unearthed Arcana") ||
                pathName.contains("Unofficial") ||
                pathName.contains("Homebrew")) {
            return "";
        }
        return pathName;
    }

    private Element findWrapperAfterHeader(Element header) {
        Element wrapper = header.nextElementSibling();
        while (wrapper != null && !wrapper.hasClass("hide-wrapper") && !wrapper.hasClass("spoiler_body")) {
            wrapper = wrapper.nextElementSibling();
        }
        return wrapper;
    }

    // =========================== РАСЫ ===========================

    /** Асинхронно загружает список рас */
    public void fetchRaces() {
        executor.execute(() -> {
            try {
                Document doc = Jsoup.connect(RACES_URL).userAgent(USER_AGENT).get();
                List<Race> races = new ArrayList<>();
                Elements tiles = doc.select("div.tile a.tile-wrapper.race");
                for (Element tile : tiles) {
                    String url = tile.attr("abs:href");
                    String name = tile.select("span.article_title").text();
                    if (!name.isEmpty() && !url.isEmpty()) {
                        races.add(new Race(name, url));
                    }
                }
                racesLiveData.postValue(races);
            } catch (IOException e) {
                Log.e("Repository", "Error fetching races", e);
                racesLiveData.postValue(null);
            }
        });
    }

    /** Асинхронно загружает детали расы по URL */
    public void fetchRaceDetail(String url) {
        executor.execute(() -> {
            try {
                Document doc = Jsoup.connect(url).userAgent(USER_AGENT).get();
                Element contentDiv = doc.select("div.desc, div.new-article").first();
                if (contentDiv == null) {
                    currentRaceDetailLiveData.postValue(null);
                    return;
                }
                String raceName = doc.select("h1.center-page_title a, h2.card-title a").first().text();
                List<RaceSection> sections = new ArrayList<>();
                parseRaceContent(contentDiv, sections);
                currentRaceDetailLiveData.postValue(new RaceDetail(raceName, sections));
            } catch (IOException e) {
                Log.e("Repository", "Error fetching race detail", e);
                currentRaceDetailLiveData.postValue(null);
            }
        });
    }

    /** Рекурсивно парсит контент расы, разбивая на разделы по заголовкам */
    private void parseRaceContent(Element contentDiv, List<RaceSection> sections) {
        Elements headers = contentDiv.select("h2.bigSectionTitle, h3.underlined, h3.smallSectionTitle, h4.underlined, h4.tableTitle");
        List<Element> validHeaders = new ArrayList<>();
        for (Element h : headers) {
            if (h.text().contains("Homebrew")) continue;
            if (h.parent().hasClass("additionalInfo") || h.parent().hasClass("hide-wrapper")) continue;
            validHeaders.add(h);
        }

        if (validHeaders.isEmpty()) {
            String allText = cleanHtml(contentDiv.html());
            if (!allText.isEmpty()) sections.add(new RaceSection("Описание", allText));
            return;
        }

        for (int i = 0; i < validHeaders.size(); i++) {
            Element header = validHeaders.get(i);
            String title = header.text().trim();
            StringBuilder contentBuilder = new StringBuilder();
            Element sibling = header.nextElementSibling();
            while (sibling != null && (i == validHeaders.size() - 1 || !sibling.equals(validHeaders.get(i + 1)))) {
                if (!sibling.hasClass("table-wrapper") && !sibling.hasClass("additionalInfo") &&
                        !sibling.hasClass("hide-wrapper") && !sibling.tagName().equals("table")) {
                    String html = cleanHtml(sibling.outerHtml());
                    if (!html.isEmpty()) contentBuilder.append(html).append("\n\n");
                }
                sibling = sibling.nextElementSibling();
            }
            String content = contentBuilder.toString().trim();
            if (!content.isEmpty()) sections.add(new RaceSection(title, content));
        }

        // Обрабатываем мультиблоки (подрасы)
        Elements multiBlocks = contentDiv.select("div.multiforo-block");
        for (Element mBlock : multiBlocks) {
            for (Element mf : mBlock.select("div.multiforo")) {
                String caption = mf.attr("caption");
                String subraceTitle = Jsoup.parse(caption).text();
                Element contentElem = mf.select("div[data-typo-ref]").first();
                if (contentElem != null) {
                    sections.add(new RaceSection(subraceTitle, cleanHtml(contentElem.html())));
                }
            }
        }

        mergeMonsterAdventurerSections(sections);
        // Фильтруем пустые
        sections.removeIf(sec -> !isSectionWorthKeeping(sec));
    }

    private String cleanHtml(String html) {
        Document fragment = Jsoup.parseBodyFragment(html);
        fragment.select("a").unwrap();
        fragment.select("script, style").remove();
        fragment.select("span.dice, span.tooltip").unwrap();
        return fragment.body().html();
    }

    private void mergeMonsterAdventurerSections(List<RaceSection> sections) {
        int monsterIndex = -1;
        for (int i = 0; i < sections.size(); i++) {
            if (sections.get(i).getTitle().contains("Монстры как искатели приключений")) {
                monsterIndex = i;
                break;
            }
        }
        if (monsterIndex == -1) return;

        List<String> titlesToMerge = Arrays.asList(
                "Почему персонаж-монстр?", "Редкость или обыденность?",
                "Изгой или посол?", "Друзья или враги?"
        );
        StringBuilder merged = new StringBuilder(sections.get(monsterIndex).getContent());
        for (int i = monsterIndex + 1; i < sections.size(); ) {
            String title = sections.get(i).getTitle();
            if (titlesToMerge.contains(title)) {
                merged.append("\n\n<h4>").append(title).append("</h4>\n").append(sections.get(i).getContent());
                sections.remove(i);
            } else {
                break;
            }
        }
        sections.set(monsterIndex, new RaceSection("Монстры как искатели приключений", merged.toString()));
    }

    private boolean isSectionWorthKeeping(RaceSection section) {
        String title = section.getTitle().toLowerCase();
        if (title.contains("таблиц") || title.contains("таблица") || title.contains("homebrew") ||
                title.contains("происхождение монстра") || title.contains("unofficial") ||
                title.contains("источник:") || title.contains("примечание")) {
            return false;
        }
        String textOnly = Jsoup.parseBodyFragment(section.getContent()).body().text().trim();
        if (textOnly.length() < 50) return false;
        List<String> emptyPatterns = Arrays.asList(
                "этот раздел приводит несколько таблиц", "ниже приведены",
                "таблицы которые будут полезны", "следующие таблицы"
        );
        String lowerText = textOnly.toLowerCase();
        for (String pattern : emptyPatterns) {
            if (lowerText.contains(pattern)) return false;
        }
        return true;
    }

    // =========================== ЗАКЛИНАНИЯ ===========================

    /** Асинхронно загружает список заклинаний из JSON на dnd.su */
    public void fetchSpells() {
        executor.execute(() -> {
            try {
                Document doc = Jsoup.connect(SPELLS_INDEX_URL).userAgent(USER_AGENT).get();
                String html = doc.html();
                String jsonString = extractSpellsJson(html);
                if (jsonString == null) {
                    spellsLiveData.postValue(null);
                    return;
                }
                JSONObject list = new JSONObject(jsonString);
                JSONArray cards = list.getJSONArray("cards");
                List<Spell> allSpells = new ArrayList<>();
                for (int i = 0; i < cards.length(); i++) {
                    JSONObject card = cards.getJSONObject(i);
                    String name = card.getString("title");
                    String url = card.getString("link");
                    if (!url.startsWith("http")) url = BASE_URL + url;
                    int level = parseSpellLevel(card.optString("level"));
                    String school = card.optString("school");
                    allSpells.add(new Spell(name, url, level, school));
                }
                spellsLiveData.postValue(allSpells);
            } catch (Exception e) {
                Log.e("SpellsParser", "Error fetching spells", e);
                spellsLiveData.postValue(null);
            }
        });
    }

    private String extractSpellsJson(String html) {
        String searchFor = "window.LIST = ";
        int startIndex = html.indexOf(searchFor);
        if (startIndex == -1) return null;
        startIndex += searchFor.length();
        int braceLevel = 0;
        int endIndex = -1;
        boolean inString = false;
        for (int i = startIndex; i < html.length(); i++) {
            char c = html.charAt(i);
            if (c == '"' && (i == 0 || html.charAt(i-1) != '\\')) inString = !inString;
            if (!inString) {
                if (c == '{') braceLevel++;
                else if (c == '}') {
                    braceLevel--;
                    if (braceLevel == 0) {
                        endIndex = i + 1;
                        break;
                    }
                }
            }
        }
        return (endIndex != -1 && braceLevel == 0) ? html.substring(startIndex, endIndex) : null;
    }

    private int parseSpellLevel(String levelText) {
        if (levelText == null) return -1;
        if (levelText.equalsIgnoreCase("Заговор")) return 0;
        try {
            return Integer.parseInt(levelText);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Асинхронно загружает детали заклинания по URL */
    public void fetchSpellDetail(String url) {
        executor.execute(() -> {
            try {
                Document doc = Jsoup.connect(url).userAgent(USER_AGENT).get();
                String name = extractSpellName(doc);
                int level = 0;
                String school = "";
                Element typeElem = doc.select("li.size-type-alignment").first();
                if (typeElem != null) {
                    String levelSchool = typeElem.text();
                    String[] parts = levelSchool.split(",");
                    if (parts.length == 2) {
                        String levelStr = parts[0].trim();
                        level = levelStr.equalsIgnoreCase("Заговор") ? 0 : Integer.parseInt(levelStr.split(" ")[0]);
                        school = parts[1].trim();
                    }
                }
                Function<String, String> extract = label -> {
                    Element li = doc.select("li:has(strong:contains(" + label + "))").first();
                    return li != null ? li.text().replace(label, "").trim() : "";
                };
                String castingTime = extract.apply("Время накладывания:");
                String range = extract.apply("Дистанция:");
                String components = extract.apply("Компоненты:");
                String duration = extract.apply("Длительность:");
                String classes = extract.apply("Классы:");
                Element descDiv = doc.select("li.subsection.desc div[itemprop=description]").first();
                String description = "";
                if (descDiv != null) {
                    descDiv.select("span.dice").unwrap();
                    description = descDiv.html();
                }
                SpellDetail detail = new SpellDetail(name, level, school, castingTime,
                        range, components, duration, classes, description);
                currentSpellDetailLiveData.postValue(detail);
            } catch (IOException e) {
                Log.e("Repository", "Error fetching spell detail", e);
                currentSpellDetailLiveData.postValue(null);
            }
        });
    }

    private String extractSpellName(Document doc) {
        Element nameElem = doc.select("h2.card-title span").first();
        String fullName = nameElem != null ? nameElem.text() : "";
        return fullName.split("\\[")[0].trim();
    }
}
