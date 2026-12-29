package app.template.extension;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class AvatarGifOverride {

    private static final String TAG = "AvatarGifOverride";
    private static final String DIRECTORY = "MessengerAvatarEffects";

    private AvatarGifOverride() { }

    private static String timestamp() {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss.SSS", Locale.US
        ).format(new Date());
    }

    private static void append(File file, String line) throws IOException {
        File parent = file.getParentFile();

        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create directory: " + parent);
        }

        try (FileWriter writer = new FileWriter(file, true)) {
            writer.write(line);
            writer.flush();
        }
    }

    private static synchronized void writeLog(Context context, String message) {
        String line = timestamp() + " | " + message + "\n";
        Log.i(TAG, message);

        File downloads = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);
        File publicLog = new File(
                new File(downloads, DIRECTORY), "avatar-override.log");

        try {
            append(publicLog, line);
        } catch (Exception error) {
            Log.e(TAG, "Downloads log failed: " + error);
        }

        try {
            File appDirectory = context.getExternalFilesDir(null);

            if (appDirectory == null) {
                throw new IOException("getExternalFilesDir returned null");
            }

            File appLog = new File(appDirectory, "avatar-override.log");
            append(appLog, line);
        } catch (Exception error) {
            Log.e(TAG, "App-specific log failed: " + error);
        }
    }

    public static void logEntry(Context context) {
        if (context == null) {
            Log.e(TAG, "METHOD ENTRY | context is NULL");
            return;
        }

        writeLog(context, "METHOD ENTRY | AvatarPowerUpDecoration.A00 reached");
    }

    public static Uri override(Context context, Enum<?> effect, Uri original) {
        if (context == null) {
            Log.e(TAG, "override() called with NULL context");
            return original;
        }

        writeLog(context, "override() CALLED | effect="
                + (effect == null ? "null" : effect.name())
                + " | original=" + original);

        if (effect == null) {
            writeLog(context, "Returning original: effect is null");
            return original;
        }

        String filename;

        switch (effect.name()) {
            case "AvatarHeart":
                filename = "avatar_love.gif";
                break;
            case "AvatarAngry":
                filename = "avatar_anger.gif";
                break;
            case "AvatarLaugh":
                filename = "avatar_laugh.gif";
                break;
            case "AvatarCry":
                filename = "avatar_cry.gif";
                break;
            default:
                writeLog(context, "UNKNOWN EFFECT NAME: " + effect.name());
                return original;
        }

        try {
            File downloads = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            File gif = new File(
                    new File(downloads, DIRECTORY), filename);

            writeLog(context, "Checking GIF: " + gif.getAbsolutePath()
                    + " | exists=" + gif.exists()
                    + " | isFile=" + gif.isFile()
                    + " | readable=" + gif.canRead()
                    + " | size=" + gif.length());

            if (!gif.isFile() || !gif.canRead() || gif.length() <= 0) {
                writeLog(context, "GIF unavailable; returning original URI");
                return original;
            }

            Uri replacement = Uri.fromFile(gif);
            writeLog(context, "RETURNING REPLACEMENT: " + replacement);
            return replacement;

        } catch (RuntimeException error) {
            writeLog(context, "OVERRIDE ERROR: " + error);
            return original;
        }
    }
}
