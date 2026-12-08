package com.boxbooster.app;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** كل الشغل الحقيقي: بناء الخطة، تنفيذها، والرجوع لكل حاجة زي ما كانت. */
public final class Optimizer {

    public interface Log {
        void line(String text);
    }

    public static final String PROJECTIVY = "com.spocky.projengmenu";

    static final String[] ANIM_KEYS = {
            "window_animation_scale", "transition_animation_scale", "animator_duration_scale"
    };

    /** عنصر واحد في الخطة (تطبيق هيتعطّل). */
    public static final class Item {
        public final String pkg;
        public final String name;
        public final String note;
        public boolean checked = true;

        Item(String pkg, String name, String note) {
            this.pkg = pkg;
            this.name = name;
            this.note = note;
        }
    }

    /** الخطة كاملة قبل التنفيذ: المستخدم يقدر يشيل أي حاجة منها. */
    public static final class Plan {
        public final Catalog.Level level;
        public final List<Item> items = new ArrayList<>();
        public boolean animations = true;
        public boolean killBackground = true;
        public boolean compileApps;

        Plan(Catalog.Level level) {
            this.level = level;
            this.compileApps = level == Catalog.Level.STRONG;
        }

        public String animationValue() {
            return level == Catalog.Level.STRONG ? "0" : "0.5";
        }
    }

    private Optimizer() {
    }

    // ---------------- التطبيقات ----------------

    /** التطبيقات اللي ليها أيقونة (اللي بتفتحها من الواجهة). */
    public static List<ResolveInfo> launchableApps(Context c) {
        PackageManager pm = c.getPackageManager();
        Map<String, ResolveInfo> byPkg = new LinkedHashMap<>();
        for (String cat : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo ri : pm.queryIntentActivities(i, 0)) {
                String p = ri.activityInfo.packageName;
                if (!byPkg.containsKey(p)) byPkg.put(p, ri);
            }
        }
        byPkg.remove(c.getPackageName());
        List<ResolveInfo> list = new ArrayList<>(byPkg.values());
        Collections.sort(list, (a, b) -> String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
        return list;
    }

    public static boolean isSystem(ApplicationInfo ai) {
        return (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
    }

    static ApplicationInfo appInfo(Context c, String pkg) {
        try {
            return c.getPackageManager().getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public static String label(Context c, String pkg) {
        ApplicationInfo ai = appInfo(c, pkg);
        return ai == null ? pkg : String.valueOf(c.getPackageManager().getApplicationLabel(ai));
    }

    /** أول مرة: نعتبر كل التطبيقات اللي إنت منزّلها بنفسك محمية + Play Store. */
    public static void ensureProtectedDefaults(Context c) {
        Store store = new Store(c);
        if (store.protectedInitialized()) return;
        Set<String> s = new HashSet<>();
        for (ResolveInfo ri : launchableApps(c)) {
            if (!isSystem(ri.activityInfo.applicationInfo)) s.add(ri.activityInfo.packageName);
        }
        s.add("com.android.vending");
        store.setProtectedApps(s);
    }

    static Set<String> homePackages(Context c) {
        Set<String> s = new HashSet<>();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : c.getPackageManager().queryIntentActivities(home, PackageManager.MATCH_DISABLED_COMPONENTS)) {
            s.add(ri.activityInfo.packageName);
        }
        return s;
    }

    // ---------------- الخطة ----------------

    public static Plan buildPlan(Context c, Catalog.Level level) {
        ensureProtectedDefaults(c);
        Store store = new Store(c);
        Set<String> protectedApps = store.protectedApps();
        Set<String> ours = store.disabledByUs();
        Set<String> homes = homePackages(c);
        Plan plan = new Plan(level);
        Set<String> added = new HashSet<>();

        for (Catalog.Entry e : Catalog.ENTRIES) {
            if (level == Catalog.Level.SAFE && e.level == Catalog.Level.STRONG) continue;
            if (!eligible(c, e.pkg, protectedApps, ours, homes)) continue;
            plan.items.add(new Item(e.pkg, e.name, e.note));
            added.add(e.pkg);
        }

        if (level == Catalog.Level.STRONG) {
            // التطبيقات اللي جت مع الجهاز ومش في "تطبيقاتي"
            Set<String> candidates = new HashSet<>();
            for (ResolveInfo ri : launchableApps(c)) {
                if (isSystem(ri.activityInfo.applicationInfo)) candidates.add(ri.activityInfo.packageName);
            }
            // واللي عطّلناها قبل كده بالمستوى القوي (مبقتش ليها أيقونة لأنها متعطّلة)
            for (String p : ours) {
                ApplicationInfo ai = appInfo(c, p);
                if (ai != null && isSystem(ai)) candidates.add(p);
            }
            List<String> sorted = new ArrayList<>(candidates);
            Collections.sort(sorted);
            for (String p : sorted) {
                if (added.contains(p)) continue;
                if (!eligible(c, p, protectedApps, ours, homes)) continue;
                plan.items.add(new Item(p, label(c, p), "تطبيق جه مع الجهاز ومش في \"تطبيقاتي\""));
                added.add(p);
            }
        }
        return plan;
    }

    private static boolean eligible(Context c, String pkg, Set<String> protectedApps, Set<String> ours, Set<String> homes) {
        if (Catalog.NEVER.contains(pkg) || protectedApps.contains(pkg) || homes.contains(pkg)) return false;
        if (pkg.equals(c.getPackageName())) return false;
        ApplicationInfo ai = appInfo(c, pkg);
        if (ai == null) return false;
        // لو متعطّل من قبل كده بإيد حد تاني منلمسهوش
        return ai.enabled || ours.contains(pkg);
    }

    // ---------------- التنفيذ ----------------

    public static void apply(Context c, Plan plan, Log log) throws IOException {
        Store store = new Store(c);

        if (plan.animations) {
            log.line("• تقليل الأنيميشن إلى " + plan.animationValue() + "x…");
            for (String k : ANIM_KEYS) {
                if (!store.hasOriginalSetting(k)) {
                    store.setOriginalSetting(k, Adb.run(c, "settings get global " + k));
                }
                Adb.run(c, "settings put global " + k + " " + plan.animationValue());
            }
            log.line("  ✓ تم");
        }

        Set<String> target = new HashSet<>();
        for (Item i : plan.items) if (i.checked) target.add(i.pkg);
        Set<String> ours = store.disabledByUs();

        // اللي عطّلناه قبل كده ومبقاش في الخطة: يرجع يشتغل
        for (String p : new ArrayList<>(ours)) {
            if (target.contains(p)) continue;
            String out = Adb.run(c, "pm enable " + p);
            if (out.contains("new state") || appInfo(c, p) == null) {
                ours.remove(p);
                store.setDisabledByUs(ours);
                log.line("↺ رجع يشتغل: " + label(c, p));
            } else {
                log.line("✗ مقدرتش أرجّع " + label(c, p) + ": " + out);
            }
        }

        int done = 0;
        for (Item i : plan.items) {
            if (!i.checked) continue;
            if (ours.contains(i.pkg)) {
                done++;
                continue; // متعطّل من قبل كده
            }
            String out = Adb.run(c, "pm disable-user --user 0 " + i.pkg);
            if (out.contains("new state")) {
                ours.add(i.pkg);
                store.setDisabledByUs(ours);
                done++;
                log.line("✓ اتعطّل: " + i.name);
            } else {
                log.line("✗ النظام رفض تعطيل " + i.name);
            }
        }
        log.line("• عدد الحاجات المعطّلة دلوقتي: " + done);

        if (plan.killBackground) {
            log.line("• قفل التطبيقات اللي شغالة في الخلفية…");
            Adb.run(c, "am kill-all");
            log.line("  ✓ تم");
        }

        if (plan.compileApps) {
            log.line("• تسريع فتح التطبيقات (تجميع)… ده ممكن ياخد من 5 لـ 15 دقيقة، سيب الجهاز.");
            String out = Adb.run(c, "cmd package bg-dexopt-job", 30 * 60_000);
            log.line(out.isEmpty() || out.toLowerCase().contains("success") ? "  ✓ تم" : "  " + out);
        }
        store.setLastLevel(plan.level.name());
    }

    /** يرجّع الجهاز زي ما كان بالظبط. */
    public static void restoreAll(Context c, Log log) throws IOException {
        Store store = new Store(c);

        restoreLauncher(c, log);

        Set<String> ours = store.disabledByUs();
        for (String p : new ArrayList<>(ours)) {
            String out = Adb.run(c, "pm enable " + p);
            if (out.contains("new state") || appInfo(c, p) == null) {
                ours.remove(p);
                store.setDisabledByUs(ours);
                log.line("↺ رجع يشتغل: " + label(c, p));
            } else {
                log.line("✗ مقدرتش أرجّع " + label(c, p) + ": " + out);
            }
        }

        for (String k : ANIM_KEYS) {
            if (!store.hasOriginalSetting(k)) continue;
            String v = store.originalSetting(k);
            if (v == null || v.isEmpty() || v.equals("null")) {
                Adb.run(c, "settings delete global " + k);
            } else {
                Adb.run(c, "settings put global " + k + " " + v);
            }
            store.clearOriginalSetting(k);
        }
        log.line("↺ الأنيميشن رجع زي ما كان");
        store.setLastLevel(null);
        log.line("✓ الجهاز رجع زي ما كان.");
    }

    // ---------------- الواجهة (Projectivy) ----------------

    public static boolean isInstalled(Context c, String pkg) {
        return appInfo(c, pkg) != null;
    }

    static ComponentName homeActivityOf(Context c, String pkg) {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(pkg);
        List<ResolveInfo> list = c.getPackageManager().queryIntentActivities(home, PackageManager.MATCH_DISABLED_COMPONENTS);
        if (list.isEmpty()) return null;
        return new ComponentName(pkg, list.get(0).activityInfo.name);
    }

    /** الواجهات الأصلية (غير Projectivy والإعدادات وبرنامجنا). */
    static List<ComponentName> stockHomes(Context c) {
        List<ComponentName> out = new ArrayList<>();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : c.getPackageManager().queryIntentActivities(home, 0)) {
            String p = ri.activityInfo.packageName;
            if (p.equals(PROJECTIVY) || p.equals(c.getPackageName())) continue;
            if (p.equals("com.android.tv.settings") || p.equals("com.android.settings")) continue;
            if (p.equals("com.google.android.tungsten.setupwraith")) continue;
            out.add(new ComponentName(p, ri.activityInfo.name));
        }
        return out;
    }

    public static boolean projectivyIsHome(Context c) {
        return !new Store(c).launcherDisabled().isEmpty();
    }

    public static void makeProjectivyHome(Context c, Log log) throws IOException {
        ComponentName proj = homeActivityOf(c, PROJECTIVY);
        if (proj == null) throw new IOException("Projectivy مش متسطّب");
        Store store = new Store(c);

        List<ComponentName> stock = stockHomes(c);
        if (!stock.isEmpty() && store.stockHome() == null) {
            store.setStockHome(stock.get(0).flattenToString());
        }

        log.line("• تعيين Projectivy كواجهة أساسية…");
        Adb.run(c, "cmd package set-home-activity --user 0 " + proj.flattenToString());

        Set<String> disabled = store.launcherDisabled();
        for (ComponentName cn : stock) {
            String p = cn.getPackageName();
            String out = Adb.run(c, "pm disable-user --user 0 " + p);
            if (out.contains("new state")) {
                disabled.add(p);
                store.setLauncherDisabled(disabled);
                log.line("✓ واجهة جوجل اتقفلت: " + label(c, p));
            } else {
                log.line("✗ مقدرتش أقفل " + label(c, p) + ": " + out);
            }
        }
        log.line("✓ دوس زرار Home في الريموت عشان تشوف الواجهة الجديدة.");
    }

    public static void restoreLauncher(Context c, Log log) throws IOException {
        Store store = new Store(c);
        Set<String> disabled = store.launcherDisabled();
        if (disabled.isEmpty()) return;
        for (String p : new ArrayList<>(disabled)) {
            String out = Adb.run(c, "pm enable " + p);
            if (out.contains("new state") || appInfo(c, p) == null) {
                disabled.remove(p);
                store.setLauncherDisabled(disabled);
            } else if (log != null) {
                log.line("✗ مقدرتش أرجّع " + p + ": " + out);
            }
        }
        String stock = store.stockHome();
        if (stock != null) {
            Adb.run(c, "cmd package set-home-activity --user 0 " + stock);
        }
        if (log != null) log.line("↺ واجهة جوجل رجعت");
    }

    // ---------------- الرامات ----------------

    public static long availableRamMb(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.availMem / (1024 * 1024);
    }

    public static long totalRamMb(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.totalMem / (1024 * 1024);
    }
}
