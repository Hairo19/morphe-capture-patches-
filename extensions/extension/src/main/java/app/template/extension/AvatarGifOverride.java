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

    private static synchronized void writeLog(Context context, String message) {
        String line = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss.SSS", Locale.US
        ).format(new Date()) + " | " + message + "\n";

        Log.i(TAG, message);

        try {
            File downloads = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            File folder = new File(downloads, DIRECTORY);

            if (!folder.exists() && !folder.mkdirs()) {
                Log.e(TAG, "Cannot create log directory: " + folder);
                return;
            }

            File logFile = new File(folder, "avatar-override.log");

            try (FileWriter writer = new FileWriter(logFile, true)) {
                writer.write(line);
                writer.flush();
            }

        } catch (IOException | RuntimeException error) {
            Log.e(TAG, "Could not write diagnostic log", error);
        }
    }

    public static Uri override(Context context, Enum<?> effect, Uri original) {
        if (context == null) {
            Log.e(TAG, "override called with null context");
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
