package app.template.extension;

import android.os.Environment;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Best-effort append-only logger for Messenger music-sticker and picker captures. */
public final class MusicCaptureLogger {
    private static final String TAG = "MusicCapture";
    private static final Object LOCK = new Object();
    private static final SimpleDateFormat TIME = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US);

    private MusicCaptureLogger() { }

    public static void logSticker(String xmaJson) {
        append("OUTGOING_MUSIC_STICKER_XMA", xmaJson);
    }

    public static void logSearch(String query, String product, int pageSize, String cursor) {
        append("MUSIC_PICKER_SEARCH", "query=" + safe(query) + "\tproduct=" + safe(product)
                + "\tpage_size=" + pageSize + "\tcursor=" + safe(cursor));
    }

    private static String safe(String value) {
        if (value == null) return "null";
        return value.replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
    }

    private static void append(String event, String payload) {
        synchronized (LOCK) {
            try {
                File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File directory = new File(downloads, "MessengerMusicCaptures");
                if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory()) {
                    throw new IllegalStateException("Cannot create " + directory);
                }
                File log = new File(directory, "music-captures.log");
                String line = TIME.format(new Date()) + "\t" + event + "\t" + safe(payload) + "\n";
                try (FileOutputStream stream = new FileOutputStream(log, true)) {
                    stream.write(line.getBytes(StandardCharsets.UTF_8));
                    stream.flush();
                }
                Log.i(TAG, "Saved " + event + " to " + log.getAbsolutePath());
            } catch (Throwable failure) {
                // Capture must never interrupt Messenger's send or search operation.
                Log.e(TAG, "Could not append music capture", failure);
            }
        }
    }
}
