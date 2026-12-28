package app.template.extension;

import android.os.Environment;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Best-effort append-only logger for Messenger music-sticker and picker captures. */
public final class MusicCaptureLogger {
    private static final String TAG = "MusicCapture";
    private static final Object LOCK = new Object();
    private static final SimpleDateFormat TIME =
            new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US);

    private MusicCaptureLogger() { }

    public static void logSticker(String xmaJson) {
        append("OUTGOING_MUSIC_STICKER_XMA", xmaJson);
    }

    public static void logSearch(String query, String product, int pageSize, String cursor) {
        append("MUSIC_PICKER_SEARCH", "query=" + safe(query)
                + "\tproduct=" + safe(product)
                + "\tpage_size=" + pageSize
                + "\tcursor=" + safe(cursor));
    }

    public static void logSongDetailsRequest(String source, String product, String songId) {
        append("MUSIC_SONG_DETAILS_REQUEST", "source=" + safe(source)
                + "\tproduct=" + safe(product)
                + "\tsong_id=" + safe(songId));
    }

    /** Captures the public parsed fields used by picker and details results. */
    public static void logMusicData(Object data) {
        if (data == null) {
            append("MUSIC_DATA", "null");
            return;
        }

        StringBuilder payload = new StringBuilder();
        String[] names = {
                "A00", "A01", "A02", "A03", "A04",
                "A05", "A06", "A07", "A08", "A09",
                "A0A", "A0B", "A0C", "A0D",
                "A0E", "A0F", "A0G"
        };

        for (String name : names) {
            try {
                Field field = data.getClass().getField(name);
                Object value = field.get(data);
                if (payload.length() > 0) payload.append('\t');
                payload.append(name).append('=').append(safe(String.valueOf(value)));
            } catch (Throwable failure) {
                if (payload.length() > 0) payload.append('\t');
                payload.append(name).append("=<unavailable>");
            }
        }
        append("MUSIC_DATA", payload.toString());
    }

    /** Captures sender configuration, deliberately excluding R3O.A01 (ThreadKey). */
    public static void logSender(Object senderConfig, String extra) {
        if (senderConfig == null) {
            append("MUSIC_STICKER_SENDER", "config=null\textra=" + safe(extra));
            return;
        }

        StringBuilder payload = new StringBuilder();
        String[] names = {"A00", "A02", "A03", "A04", "A05", "A06", "A07"};
        for (String name : names) {
            try {
                Field field = senderConfig.getClass().getField(name);
                Object value = field.get(senderConfig);
                if (payload.length() > 0) payload.append('\t');
                payload.append(name).append('=').append(safe(String.valueOf(value)));
            } catch (Throwable failure) {
                if (payload.length() > 0) payload.append('\t');
                payload.append(name).append("=<unavailable>");
            }
        }
        payload.append("\textra=").append(safe(extra));
        append("MUSIC_STICKER_SENDER", payload.toString());
    }


    /** Captures callback inputs immediately before native Mailbox dispatch. */
    public static void logMailboxDispatch(Object callback) {
        if (callback == null) {
            append("MAILBOX_MUSIC_DISPATCH", "callback=null");
            return;
        }

        StringBuilder payload = new StringBuilder("selector=0x10");
        String[] names = {
            "A00", "A01", "A02", "A03", "A04", "A05",
            "A06", "A07", "A08", "A09", "A0A", "A0B",
            "A0C", "A0D", "A0E", "A0F", "A0G", "A0H",
            "A0I", "A0J", "A0K", "A0L", "A0M", "A0N", "A0O"
        };

        for (String name : names) {
            try {
                Field field = callback.getClass().getField(name);
                Object value = field.get(callback);
                payload.append('\t').append(name).append('=')
                        .append(safe(String.valueOf(value)));
            } catch (Throwable failure) {
                payload.append('\t').append(name).append("=<unavailable>");
            }
        }
        append("MAILBOX_MUSIC_DISPATCH", payload.toString());
    }

    private static String safe(String value) {
        if (value == null) return "null";
        return value.replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }

    private static void append(String event, String payload) {
        synchronized (LOCK) {
            try {
                File downloads = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS);
                File directory = new File(downloads, "MessengerMusicCaptures");
                if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory()) {
                    throw new IllegalStateException("Cannot create " + directory);
                }
                File log = new File(directory, "music-captures.log");
                String line = TIME.format(new Date()) + "\t" + event + "\t"
                        + safe(payload) + "\n";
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

    public static void logMailboxDispatchBoundary(
            Object mailbox,
            Object notificationScope,
            int selector
    ) {
        String payload =
            "selector=0x" + Integer.toHexString(selector)
            + "\tmailbox=" + safe(String.valueOf(mailbox))
            + "\tnotificationScope=" + safe(String.valueOf(notificationScope));

        append("MAILBOX_MUSIC_DISPATCH_BOUNDARY", payload);
    }

}
