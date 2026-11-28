package com.example.android.notepad.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.text.TextUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 图片笔记的本地文件管理：选中的图片会复制到应用私有目录，避免外部 URI 失效。
 */
public final class MediaFiles {

    private static final String MEDIA_DIR = "media";

    private MediaFiles() {
    }

    /**
     * 复制图片到应用私有目录，返回相对于 filesDir 的路径（形如 media/img_xxx.jpg）。
     */
    public static String importImage(Context context, Uri source) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        String mime = resolver.getType(source);
        File dir = new File(context.getFilesDir(), MEDIA_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("无法创建图片目录");
        }

        String fileName = "img_" + System.currentTimeMillis() + "."
                + extensionFor(mime);
        File destination = new File(dir, fileName);

        InputStream input = resolver.openInputStream(source);
        if (input == null) {
            throw new IOException("无法读取所选图片");
        }
        OutputStream output = new FileOutputStream(destination);
        try {
            byte[] buffer = new byte[8 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.flush();
        } finally {
            try {
                input.close();
            } catch (IOException ignored) {
            }
            try {
                output.close();
            } catch (IOException ignored) {
            }
        }

        if (destination.length() == 0) {
            destination.delete();
            throw new IOException("图片内容为空");
        }
        return MEDIA_DIR + "/" + fileName;
    }

    public static File resolve(Context context, String relativePath) {
        if (TextUtils.isEmpty(relativePath)) {
            return null;
        }
        File file = new File(relativePath);
        if (file.isAbsolute()) {
            return file;
        }
        return new File(context.getFilesDir(), relativePath);
    }

    /**
     * 按目标尺寸做二次采样解码，避免大图导致 OOM。
     */
    public static Bitmap loadBitmap(File file, int maxWidth, int maxHeight) {
        if (file == null || !file.exists() || file.length() == 0) {
            return null;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }

        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxWidth
                && bounds.outHeight / (sample * 2) >= maxHeight) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try {
            return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (OutOfMemoryError error) {
            return null;
        }
    }

    private static String extensionFor(String mime) {
        if (mime == null) {
            return "jpg";
        }
        String lower = mime.toLowerCase();
        if (lower.contains("png")) {
            return "png";
        }
        if (lower.contains("webp")) {
            return "webp";
        }
        if (lower.contains("gif")) {
            return "gif";
        }
        if (lower.contains("bmp")) {
            return "bmp";
        }
        return "jpg";
    }
}
