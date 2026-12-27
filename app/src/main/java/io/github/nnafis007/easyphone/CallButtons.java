package io.github.nnafis007.easyphone;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Recognises WhatsApp's buttons by id or label. No Android code, so it can be unit tested. */
final class CallButtons {
    static final int NONE = 0, VOICE = 1, VIDEO = 2, EITHER = 3;  // EITHER: one Call button that opens a menu

    private static final List<String> VOICE_WORDS = clean("voice call", "audio call", "ভয়েস কল", "অডিও কল");
    private static final List<String> VIDEO_WORDS = clean("video call", "ভিডিও কল");
    private static final List<String> EITHER_WORDS = clean("call", "calls", "কল", "কল করুন");
    private static final List<String> CONFIRM_WORDS = clean("call", "start call", "start", "voice call", "video call",
            "কল", "কল করুন", "কল দিন", "কল শুরু করুন", "শুরু করুন", "ভয়েস কল", "ভিডিও কল");
    private static final List<String> IN_CALL_IDS = Arrays.asList(
            "end_call_button", "footer_end_call_btn", "call_screen", "call_grid");

    private CallButtons() {}

    /** @param id full resource name such as "com.whatsapp:id/voice_call", or null */
    static int kind(String id, CharSequence label) {
        String i = name(id);
        if (i.contains("video_call") || i.contains("videocall")) return VIDEO;
        if (i.contains("voice_call") || i.contains("voicecall") || i.contains("audio_call")) return VOICE;
        String l = clean(label);
        for (String w : VIDEO_WORDS) if (l.contains(w)) return VIDEO;
        for (String w : VOICE_WORDS) if (l.contains(w)) return VOICE;
        if (i.equals("menuitem_call") || i.equals("call_button") || i.equals("call_btn") || EITHER_WORDS.contains(l)) return EITHER;
        return NONE;
    }

    /** For menus: the whole label must match, so a message mentioning a call never counts. */
    static boolean isMenuItem(int wanted, CharSequence label) {
        return (wanted == VIDEO ? VIDEO_WORDS : VOICE_WORDS).contains(clean(label));
    }

    static boolean isConfirm(CharSequence label) { return CONFIRM_WORDS.contains(clean(label)); }

    static boolean isCallScreen(String id) { return IN_CALL_IDS.contains(name(id)); }

    static String name(String id) {
        return id == null ? "" : id.substring(id.indexOf('/') + 1).toLowerCase(Locale.ROOT);
    }

    // Bangla letters such as "য়" can be stored in two ways; normalising makes them equal.
    private static String clean(CharSequence s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFC).trim().toLowerCase(Locale.ROOT);
    }

    private static List<String> clean(String... words) {
        String[] out = new String[words.length];
        for (int i = 0; i < words.length; i++) out[i] = clean((CharSequence) words[i]);
        return Arrays.asList(out);
    }
}
