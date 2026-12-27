package io.github.nnafis007.easyphone;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Text handling with no Android code, so it can be unit tested. */
final class Links {
    static final int NONE = 0, VIDEO = 1, PLAYLIST = 2, OTHER = 3;

    private static final Pattern YT_HOST = Pattern.compile(
            "^(?:https?://)?(?:(?:www|m|music)\\.)?(youtube\\.com|youtu\\.be|youtube-nocookie\\.com)/(.*)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final Pattern LIST = Pattern.compile("[A-Za-z0-9_-]{10,}");

    private Links() {}

    static final class Yt {
        final int kind;
        final String id;
        Yt(int kind, String id) { this.kind = kind; this.id = id; }
    }

    static Yt youtube(String text) {
        String url = firstUrl(text);
        Matcher m = YT_HOST.matcher(url);
        if (!m.matches()) return new Yt(NONE, "");
        String rest = m.group(2);
        if (m.group(1).equalsIgnoreCase("youtu.be")) {
            String id = segment(rest, 0);
            return ID.matcher(id).matches() ? new Yt(VIDEO, id) : new Yt(NONE, "");
        }
        String first = segment(rest, 0);
        if (first.equals("watch") || first.equals("playlist")) {
            String v = param(rest, "v");
            if (ID.matcher(v).matches()) return new Yt(VIDEO, v);
            String list = param(rest, "list");
            if (LIST.matcher(list).matches()) return new Yt(PLAYLIST, list);
            return new Yt(NONE, "");
        }
        if (first.equals("shorts") || first.equals("live") || first.equals("embed")) {
            String id = segment(rest, 1);
            if (ID.matcher(id).matches()) return new Yt(VIDEO, id);
        }
        return new Yt(first.isEmpty() ? NONE : OTHER, "");
    }

    /** The link itself, with https:// in front. */
    static String cleanUrl(String text) {
        String u = firstUrl(text);
        return u.regionMatches(true, 0, "http", 0, 4) ? u : "https://" + u;
    }

    private static String firstUrl(String text) {
        if (text == null) return "";
        String t = text.trim();
        Matcher m = Pattern.compile("https?://\\S+", Pattern.CASE_INSENSITIVE).matcher(t);
        return m.find() ? m.group() : t;
    }

    private static String segment(String rest, int n) {
        String path = rest.split("[?#]", 2)[0];
        String[] parts = path.split("/");
        return n < parts.length ? parts[n] : "";
    }

    private static String param(String rest, String key) {
        int q = rest.indexOf('?');
        if (q < 0) return "";
        for (String pair : rest.substring(q + 1).split("#", 2)[0].split("&")) {
            if (pair.startsWith(key + "=")) return pair.substring(key.length() + 1);
        }
        return "";
    }

    /** Digits only, Bangla digits converted. */
    static String digits(String s) {
        StringBuilder b = new StringBuilder();
        if (s != null) for (int i = 0; i < s.length(); i++) {
            int d = Character.digit(s.charAt(i), 10);
            if (d >= 0) b.append((char) ('0' + d));
        }
        return b.toString();
    }

    /** International number without "+". Numbers written locally are taken as Bangladeshi. */
    static String international(String number) {
        String d = digits(number);
        if (number != null && number.trim().startsWith("+")) return d;
        if (d.startsWith("00")) return d.substring(2);
        if (d.startsWith("0")) return "88" + d;
        if (d.length() == 10 && d.startsWith("1")) return "880" + d;
        return d;
    }

    static boolean sameNumber(String a, String b) {
        String x = international(a), y = international(b);
        return x.length() >= 7 && x.equals(y);
    }

    /** Username or numeric id from whatever was pasted; empty if not recognised. */
    static String messenger(String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) return "";
        Matcher m = Pattern.compile("(?:https?://)?(?:[a-z-]+\\.)*(m\\.me|messenger\\.com|facebook\\.com|fb\\.com)/(.+)",
                Pattern.CASE_INSENSITIVE).matcher(t);
        if (m.find()) {
            String rest = m.group(2);
            if (rest.startsWith("profile.php")) return digits(param(rest, "id"));
            int i = 0;
            if (segment(rest, i).equals("e2ee")) i++;
            if (segment(rest, i).equals("t")) i++;
            t = segment(rest, i);
            if (t.equals("share") || t.equals("people") || t.equals("groups")) return "";
        } else if (t.startsWith("@")) {
            t = t.substring(1);
        }
        return t.matches("[A-Za-z0-9.]{3,}") ? t : "";
    }
}
