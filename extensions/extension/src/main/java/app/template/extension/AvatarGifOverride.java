package app.template.extension;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;

import java.io.File;

public final class AvatarGifOverride {

    private static final String DIRECTORY = "MessengerAvatarEffects";

    private AvatarGifOverride() { }

    public static Uri override(Context context, Enum<?> effect, Uri original) {
        if (context == null || effect == null) return original;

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
                return original;
        }

        try {
            File downloads = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
            File gif = new File(new File(downloads, DIRECTORY), filename);

            if (!gif.isFile() || !gif.canRead() || gif.length() <= 0) {
                return original;
            }

            return Uri.fromFile(gif);
        } catch (RuntimeException failure) {
            return original;
        }
    }
}
