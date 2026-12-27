package io.github.nnafis007.easyphone;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Everything the family enters. It stays in the app's private storage on the phone. */
final class Store {
    static final class Person {
        long id;
        String name = "", phone = "", whatsapp = "", messenger = "";
    }

    static final class Video {
        long id;
        String title = "", url = "";
    }

    private final SharedPreferences prefs;
    private final File dir;

    Store(Context c) {
        prefs = c.getSharedPreferences("easyphone", Context.MODE_PRIVATE);
        dir = c.getFilesDir();
    }

    File picture(long id) { return new File(dir, "pic_" + id + ".jpg"); }

    List<Person> people() {
        List<Person> out = new ArrayList<>();
        JSONArray a = array("people");
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Person p = new Person();
            p.id = o.optLong("id");
            p.name = o.optString("name");
            p.phone = o.optString("phone");
            p.whatsapp = o.optString("whatsapp");
            p.messenger = o.optString("messenger");
            out.add(p);
        }
        return out;
    }

    Person person(long id) {
        for (Person p : people()) if (p.id == id) return p;
        return null;
    }

    void save(Person p) {
        List<Person> all = people();
        int at = -1;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id == p.id) at = i;
        if (at >= 0) all.set(at, p); else all.add(p);
        writePeople(all);
    }

    void deletePerson(long id) {
        List<Person> all = people();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).id == id) all.remove(i);
        writePeople(all);
        picture(id).delete();
        if (helpId() == id) setHelpId(0);
    }

    void movePersonUp(long id) {
        List<Person> all = people();
        for (int i = 1; i < all.size(); i++) if (all.get(i).id == id) {
            all.add(i - 1, all.remove(i));
            break;
        }
        writePeople(all);
    }

    private void writePeople(List<Person> all) {
        JSONArray a = new JSONArray();
        try {
            for (Person p : all) {
                a.put(new JSONObject().put("id", p.id).put("name", p.name).put("phone", p.phone)
                        .put("whatsapp", p.whatsapp).put("messenger", p.messenger));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        prefs.edit().putString("people", a.toString()).apply();
    }

    List<Video> videos() {
        List<Video> out = new ArrayList<>();
        JSONArray a = array("videos");
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Video v = new Video();
            v.id = o.optLong("id");
            v.title = o.optString("title");
            v.url = o.optString("url");
            out.add(v);
        }
        return out;
    }

    Video video(long id) {
        for (Video v : videos()) if (v.id == id) return v;
        return null;
    }

    void save(Video v) {
        List<Video> all = videos();
        int at = -1;
        for (int i = 0; i < all.size(); i++) if (all.get(i).id == v.id) at = i;
        if (at >= 0) all.set(at, v); else all.add(v);
        writeVideos(all);
    }

    void deleteVideo(long id) {
        List<Video> all = videos();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).id == id) all.remove(i);
        writeVideos(all);
        picture(id).delete();
    }

    void moveVideoUp(long id) {
        List<Video> all = videos();
        for (int i = 1; i < all.size(); i++) if (all.get(i).id == id) {
            all.add(i - 1, all.remove(i));
            break;
        }
        writeVideos(all);
    }

    private void writeVideos(List<Video> all) {
        JSONArray a = new JSONArray();
        try {
            for (Video v : all) a.put(new JSONObject().put("id", v.id).put("title", v.title).put("url", v.url));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        prefs.edit().putString("videos", a.toString()).apply();
    }

    private JSONArray array(String key) {
        try {
            return new JSONArray(prefs.getString(key, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    long helpId() { return prefs.getLong("help", 0); }
    void setHelpId(long id) { prefs.edit().putLong("help", id).apply(); }

    /** What sits in the two lower squares of the call page: one of BUILT_IN or an app's component name. */
    String slot(int n) { return prefs.getString("slot" + n, usual(n)); }
    static String usual(int n) { return n == 0 ? "messenger" : "contacts"; }
    static final String[] BUILT_IN = {"messenger", "contacts", "camera", "settings"};
    void setSlot(int n, String what) { prefs.edit().putString("slot" + n, what).apply(); }

    boolean messengerShown() { return slot(0).equals("messenger") || slot(1).equals("messenger"); }

    /** What happened at the last WhatsApp call, for finding out why one failed. */
    String callReport() { return prefs.getString("callReport", ""); }
    void setCallReport(String s) { prefs.edit().putString("callReport", s).apply(); }

    String pin() { return prefs.getString("pin", ""); }
    void setPin(String pin) { prefs.edit().putString("pin", pin).apply(); }

    /** "" follows the phone, otherwise "en" or "bn". */
    String language() { return prefs.getString("lang", ""); }
    void setLanguage(String l) { prefs.edit().putString("lang", l).commit(); }
}
