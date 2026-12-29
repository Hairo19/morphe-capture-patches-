package app.template.extension;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class AvatarGifOverride {

    private static final String TAG = "AvatarGifOverride";
    private static final String DIRECTORY = "MessengerAvatarEffects";
    private static final Object LOCK = new Object();

    private AvatarGifOverride() { }

    private static void writeLog(String message) {
        synchronized (LOCK) {
            try {
                File downloads = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS);
                File directory = new File(downloads, DIRECTORY);

                if (!directory.exists() && !directory.mkdirs()
                        && !directory.isDirectory()) {
                    throw new IllegalStateException(
                            "Cannot create " + directory);
                }

                File log = new File(directory, "avatar-override.log");

                String timestamp = new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
                        Locale.US
                ).format(new Date());

                String line = timestamp + "\t" + message + "\n";

                try (FileOutputStream stream =
                             new FileOutputStream(log, true)) {
                    stream.write(line.getBytes(StandardCharsets.UTF_8));
                    stream.flush();
                }

                Log.i(TAG, "Saved: " + message);
            } catch (Throwable failure) {
                Log.e(TAG, "Could not append avatar log", failure);
            }
        }
    }

    public static void logEntry(Context context) {
        writeLog("METHOD_ENTRY | AvatarPowerUpDecoration.A00 reached"
                + " | context=" + (context == null ? "null"
                : context.getClass().getName()));
    }

    public static Uri override(Context context, Enum<?> effect, Uri original) {
        writeLog("OVERRIDE_CALLED | effect="
                + (effect == null ? "null" : effect.name())
                + " | original=" + original);

        if (context == null || effect == null) {
            writeLog("RETURN_ORIGINAL | context or effect is null");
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
                writeLog("UNKNOWN_EFFECT | " + effect.name());
                return original;
        }

        try {
            File downloads = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            File gif = new File(new File(downloads, DIRECTORY), filename);

            writeLog("CHECK_GIF | path=" + gif.getAbsolutePath()
                    + " | exists=" + gif.exists()
                    + " | readable=" + gif.canRead()
                    + " | size=" + gif.length());

            if (!gif.isFile() || !gif.canRead() || gif.length() <= 0) {
                writeLog("RETURN_ORIGINAL | GIF unavailable");
                return original;
            }

            Uri replacement = Uri.fromFile(gif);
            writeLog("RETURN_REPLACEMENT | " + replacement);
            return replacement;

        } catch (Throwable failure) {
            writeLog("OVERRIDE_ERROR | " + failure);
            return original;
        }
    }
}
