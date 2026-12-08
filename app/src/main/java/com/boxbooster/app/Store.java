package com.boxbooster.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** كل اللي البرنامج بيفتكره: تطبيقاتك المحمية، اللي عطّلناه، وقيم الأنيميشن الأصلية. */
public final class Store {

    private static final String PREFS = "booster";
    private static final String K_PROTECTED = "protected";
    private static final String K_PROTECTED_INIT = "protected_init";
    private static final String K_DISABLED = "disabled_by_us";
    private static final String K_LAUNCHER_DISABLED = "launcher_disabled";
    private static final String K_STOCK_HOME = "stock_home";
    private static final String K_LAST_LEVEL = "last_level";

    private final SharedPreferences p;

    public Store(Context c) {
        p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // تطبيقاتي (المحمية)
    public boolean protectedInitialized() {
        return p.getBoolean(K_PROTECTED_INIT, false);
    }

    public Set<String> protectedApps() {
        return new HashSet<>(p.getStringSet(K_PROTECTED, new HashSet<>()));
    }

    public void setProtectedApps(Set<String> s) {
        p.edit().putStringSet(K_PROTECTED, new HashSet<>(s)).putBoolean(K_PROTECTED_INIT, true).apply();
    }

    // التطبيقات اللي البرنامج عطّلها
    public Set<String> disabledByUs() {
        return new HashSet<>(p.getStringSet(K_DISABLED, new HashSet<>()));
    }

    public void setDisabledByUs(Set<String> s) {
        p.edit().putStringSet(K_DISABLED, new HashSet<>(s)).commit();
    }

    // الواجهة
    public Set<String> launcherDisabled() {
        return new HashSet<>(p.getStringSet(K_LAUNCHER_DISABLED, new HashSet<>()));
    }

    public void setLauncherDisabled(Set<String> s) {
        p.edit().putStringSet(K_LAUNCHER_DISABLED, new HashSet<>(s)).commit();
    }

    public String stockHome() {
        return p.getString(K_STOCK_HOME, null);
    }

    public void setStockHome(String component) {
        p.edit().putString(K_STOCK_HOME, component).commit();
    }

    // الأنيميشن الأصلي (بيتحفظ مرة واحدة قبل أول تعديل)
    public String originalSetting(String key) {
        return p.getString("orig_" + key, null);
    }

    public boolean hasOriginalSetting(String key) {
        return p.contains("orig_" + key);
    }

    public void setOriginalSetting(String key, String value) {
        p.edit().putString("orig_" + key, value).commit();
    }

    public void clearOriginalSetting(String key) {
        p.edit().remove("orig_" + key).commit();
    }

    public String lastLevel() {
        return p.getString(K_LAST_LEVEL, null);
    }

    public void setLastLevel(String level) {
        p.edit().putString(K_LAST_LEVEL, level).apply();
    }
}
