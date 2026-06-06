package com.example.dndsumka.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.dndsumka.models.Character;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Класс для хранения и управления персонажами (Character).
 * Данные сохраняются во внутреннем хранилище приложения в JSON-файлах,
 * привязанных к пользователю (email или "guest" для неавторизованного режима).
 * Поддерживает миграцию персонажей между гостевым режимом и авторизованным аккаунтом,
 * а также между разными email (при смене email пользователя).
 */
public class CharacterStorage {

    // =========================== КОНСТАНТЫ ===========================
    private static final String PREFS_NAME = "user_prefs";
    private static final String KEY_IS_AUTHENTICATED = "is_authenticated";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String FILE_PREFIX = "characters_";
    private static final String GUEST_USER_KEY = "guest";
    private static final String FILE_EXTENSION = ".json";

    // =========================== ПОЛЯ ===========================
    private final Context context;
    private final Gson gson;

    // =========================== КОНСТРУКТОР ===========================

    /**
     * @param context Контекст приложения (для доступа к файловой системе и SharedPreferences)
     */
    public CharacterStorage(Context context) {
        this.context = context;
        this.gson = new Gson();
    }

    // =========================== ПРИВАТНЫЕ ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===========================

    /**
     * Возвращает идентификатор текущего пользователя для формирования имени файла.
     * - Если пользователь авторизован – используется его email (с заменой '.' и '@' на '_').
     * - Иначе – строка "guest".
     *
     * @return идентификатор пользователя (безопасное имя файла)
     */
    private String getCurrentUserKey() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isAuth = prefs.getBoolean(KEY_IS_AUTHENTICATED, false);
        if (!isAuth) {
            return GUEST_USER_KEY;
        }
        String email = prefs.getString(KEY_USER_EMAIL, "");
        if (email.isEmpty()) {
            return GUEST_USER_KEY;
        }
        // Заменяем спецсимволы для безопасного имени файла
        return email.replace(".", "_").replace("@", "_");
    }

    /** Возвращает полное имя файла для текущего пользователя */
    private String getCurrentCharacterFileName() {
        return FILE_PREFIX + getCurrentUserKey() + FILE_EXTENSION;
    }

    /**
     * Сохраняет список персонажей в указанный файл.
     *
     * @param fileName имя файла
     * @param characters список персонажей
     */
    private void saveCharactersToFile(String fileName, List<Character> characters) {
        String json = gson.toJson(characters);
        try (FileOutputStream fos = context.openFileOutput(fileName, Context.MODE_PRIVATE)) {
            fos.write(json.getBytes());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Загружает список персонажей из указанного файла.
     * Если файл не существует, возвращает пустой список.
     *
     * @param fileName имя файла
     * @return список персонажей (может быть пустым)
     */
    private List<Character> loadCharactersFromFile(String fileName) {
        File file = new File(context.getFilesDir(), fileName);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (FileInputStream fis = context.openFileInput(fileName);
             InputStreamReader isr = new InputStreamReader(fis);
             BufferedReader reader = new BufferedReader(isr)) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            Type type = new TypeToken<List<Character>>() {}.getType();
            return gson.fromJson(sb.toString(), type);
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // =========================== ПУБЛИЧНЫЕ МЕТОДЫ ===========================

    /**
     * Сохраняет список персонажей текущего пользователя.
     *
     * @param characters список персонажей
     */
    public void saveCharacters(List<Character> characters) {
        saveCharactersToFile(getCurrentCharacterFileName(), characters);
    }

    /**
     * Загружает список персонажей текущего пользователя.
     *
     * @return список персонажей (может быть пустым)
     */
    public List<Character> loadCharacters() {
        return loadCharactersFromFile(getCurrentCharacterFileName());
    }

    /**
     * Добавляет одного персонажа к списку текущего пользователя.
     *
     * @param character персонаж для добавления
     */
    public void addCharacter(Character character) {
        List<Character> list = loadCharacters();
        list.add(character);
        saveCharacters(list);
    }

    /**
     * Находит персонажа по его ID.
     *
     * @param id уникальный идентификатор персонажа
     * @return персонаж или null, если не найден
     */
    public Character getCharacterById(String id) {
        for (Character c : loadCharacters()) {
            if (c.getId().equals(id)) {
                return c;
            }
        }
        return null;
    }

    /**
     * Обновляет данные существующего персонажа.
     *
     * @param updated персонаж с обновлёнными полями (должен существовать)
     */
    public void updateCharacter(Character updated) {
        List<Character> list = loadCharacters();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId().equals(updated.getId())) {
                list.set(i, updated);
                break;
            }
        }
        saveCharacters(list);
    }

    /**
     * Удаляет персонажа по ID.
     *
     * @param id идентификатор удаляемого персонажа
     */
    public void deleteCharacter(String id) {
        List<Character> list = loadCharacters();
        list.removeIf(c -> c.getId().equals(id));
        saveCharacters(list);
    }

    /**
     * Мигрирует персонажей со старого email на новый.
     * Используется при смене email пользователя.
     *
     * @param oldEmail старый email
     * @param newEmail новый email
     */
    public void migrateCharacters(String oldEmail, String newEmail) {
        String oldKey = oldEmail.replace(".", "_").replace("@", "_");
        String newKey = newEmail.replace(".", "_").replace("@", "_");
        String oldFileName = FILE_PREFIX + oldKey + FILE_EXTENSION;
        String newFileName = FILE_PREFIX + newKey + FILE_EXTENSION;

        File oldFile = new File(context.getFilesDir(), oldFileName);
        if (!oldFile.exists()) {
            return;
        }

        List<Character> oldCharacters = loadCharactersFromFile(oldFileName);
        if (oldCharacters.isEmpty()) {
            return;
        }

        List<Character> newCharacters = loadCharactersFromFile(newFileName);
        // Объединяем, избегая дубликатов по ID
        for (Character oldChar : oldCharacters) {
            boolean exists = false;
            for (Character newChar : newCharacters) {
                if (newChar.getId().equals(oldChar.getId())) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                newCharacters.add(oldChar);
            }
        }

        saveCharactersToFile(newFileName, newCharacters);
        // Удаляем старый файл после успешного переноса
        oldFile.delete();
    }

    /**
     * Переносит персонажей из гостевого файла в файл текущего авторизованного пользователя.
     * Вызывать только после успешного входа/регистрации.
     */
    public void migrateGuestCharactersToCurrentUser() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isAuth = prefs.getBoolean(KEY_IS_AUTHENTICATED, false);
        if (!isAuth) {
            return; // не авторизован – некуда переносить
        }

        String userEmail = prefs.getString(KEY_USER_EMAIL, "");
        if (userEmail.isEmpty()) {
            return;
        }

        // Файл гостя
        String guestFileName = FILE_PREFIX + GUEST_USER_KEY + FILE_EXTENSION;
        List<Character> guestCharacters = loadCharactersFromFile(guestFileName);
        if (guestCharacters.isEmpty()) {
            return; // нет гостевых персонажей
        }

        // Файл текущего пользователя
        String userFileName = getCurrentCharacterFileName();
        List<Character> userCharacters = loadCharactersFromFile(userFileName);

        // Добавляем гостевых персонажей, если их ID ещё нет у пользователя
        for (Character guestChar : guestCharacters) {
            boolean exists = false;
            for (Character userChar : userCharacters) {
                if (userChar.getId().equals(guestChar.getId())) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                userCharacters.add(guestChar);
            }
        }

        // Сохраняем объединённый список
        saveCharactersToFile(userFileName, userCharacters);
        // Удаляем гостевой файл (чтобы при следующем входе не переносилось заново)
        File guestFile = new File(context.getFilesDir(), guestFileName);
        if (guestFile.exists()) {
            guestFile.delete();
        }
    }
}
