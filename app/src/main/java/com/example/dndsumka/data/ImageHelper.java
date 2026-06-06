package com.example.dndsumka.data;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Вспомогательный класс для работы с изображениями:
 * сохранение/загрузка из внутреннего хранилища,
 * преобразование URI в Bitmap с масштабированием и обрезкой до квадрата,
 * получение аватара текущего пользователя.
 */
public class ImageHelper {

    // =========================== КОНСТАНТЫ ===========================
    /** Имя файла SharedPreferences (должно совпадать с ProfileActivity) */
    private static final String PREFS_NAME = "user_prefs";

    /** Ключ: авторизован ли пользователь */
    private static final String KEY_IS_AUTH = "is_authenticated";

    /** Ключ: email пользователя */
    private static final String KEY_EMAIL = "user_email";

    /** Префикс для хранения пути аватара в SharedPreferences */
    private static final String AVATAR_KEY_PREFIX = "avatar_path_";

    /** Качество сжатия JPEG */
    private static final int JPEG_QUALITY = 85;

    // =========================== РАБОТА С ФАЙЛАМИ ===========================

    /**
     * Сохраняет Bitmap во внутреннем хранилище приложения.
     *
     * @param context контекст приложения
     * @param bitmap изображение для сохранения
     * @param fileName имя файла (с расширением)
     * @return абсолютный путь к сохранённому файлу или null в случае ошибки
     */
    public static String saveImageToInternalStorage(Context context, Bitmap bitmap, String fileName) {
        File directory = context.getFilesDir();
        File file = new File(directory, fileName);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            fos.flush();
            return file.getAbsolutePath();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Загружает Bitmap из файла по абсолютному пути.
     *
     * @param path путь к файлу
     * @return Bitmap или null, если файл не существует или повреждён
     */
    public static Bitmap loadImageFromPath(String path) {
        if (path == null || path.isEmpty()) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeFile(path, options);
    }

    // =========================== ПРЕОБРАЗОВАНИЕ URI В BITMAP ===========================

    /**
     * Загружает изображение из URI, масштабирует до указанных размеров и обрезает до квадрата.
     * Используется для выбора аватара из галереи.
     *
     * @param context контекст
     * @param uri URI изображения
     * @param targetWidth целевая ширина (до обрезки)
     * @param targetHeight целевая высота (до обрезки)
     * @return Bitmap квадратной формы, центрированный, или null при ошибке
     */
    public static Bitmap getBitmapFromUri(Context context, Uri uri, int targetWidth, int targetHeight) {
        try {
            ContentResolver resolver = context.getContentResolver();

            // Определяем размеры исходного изображения без декодирования
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            try (InputStream inputStream = resolver.openInputStream(uri)) {
                if (inputStream == null) return null;
                BitmapFactory.decodeStream(inputStream, null, options);
            }

            int imageWidth = options.outWidth;
            int imageHeight = options.outHeight;

            // Вычисляем коэффициент масштабирования
            int scaleFactor = Math.min(imageWidth / targetWidth, imageHeight / targetHeight);
            scaleFactor = Math.max(scaleFactor, 1);

            // Декодируем с масштабированием
            options.inJustDecodeBounds = false;
            options.inSampleSize = scaleFactor;
            options.inPreferredConfig = Bitmap.Config.RGB_565;

            Bitmap bitmap;
            try (InputStream inputStream = resolver.openInputStream(uri)) {
                if (inputStream == null) return null;
                bitmap = BitmapFactory.decodeStream(inputStream, null, options);
            }
            if (bitmap == null) return null;

            // Обрезаем до квадрата (центрированно)
            int size = Math.min(bitmap.getWidth(), bitmap.getHeight());
            int x = (bitmap.getWidth() - size) / 2;
            int y = (bitmap.getHeight() - size) / 2;
            return Bitmap.createBitmap(bitmap, x, y, size, size);

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // =========================== АВАТАР ТЕКУЩЕГО ПОЛЬЗОВАТЕЛЯ ===========================

    /**
     * Загружает аватар текущего авторизованного пользователя из SharedPreferences.
     *
     * @param context контекст
     * @return Bitmap аватара или null, если пользователь не авторизован или аватар не сохранён
     */
    public static Bitmap getAvatarForCurrentUser(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean isAuth = prefs.getBoolean(KEY_IS_AUTH, false);
        if (!isAuth) return null;

        String email = prefs.getString(KEY_EMAIL, "");
        if (email.isEmpty()) return null;

        String key = AVATAR_KEY_PREFIX + email.replace(".", "_").replace("@", "_");
        String path = prefs.getString(key, null);
        if (path == null) return null;

        return loadImageFromPath(path);
    }
}
