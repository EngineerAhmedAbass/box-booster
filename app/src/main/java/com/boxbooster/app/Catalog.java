package com.boxbooster.app;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * القايمة الآمنة: تطبيقات وخدمات معروفة على Google TV ممكن تتعطّل من غير ما الجهاز يبوظ.
 * أي حاجة مش متسطبة على البوكس بتتجاهل لوحدها.
 */
public final class Catalog {

    public enum Level { SAFE, STRONG }

    public static final class Entry {
        public final String pkg;
        public final String name;
        public final String note;
        public final Level level;

        Entry(String pkg, String name, String note, Level level) {
            this.pkg = pkg;
            this.name = name;
            this.note = note;
            this.level = level;
        }
    }

    public static final List<Entry> ENTRIES = Arrays.asList(
            // ---- آمن ----
            new Entry("com.google.android.tvrecommendations", "اقتراحات جوجل",
                    "المحتوى المقترح اللي بيتحمّل طول الوقت في الخلفية", Level.SAFE),
            new Entry("com.google.android.leanbacklauncher.recommendations", "اقتراحات الواجهة",
                    "خدمة اقتراحات قديمة", Level.SAFE),
            new Entry("com.google.android.apps.tv.dreamx", "شاشة التوقف (Ambient)",
                    "الصور اللي بتظهر لما الجهاز يقعد من غير استخدام", Level.SAFE),
            new Entry("com.google.android.backdrop", "شاشة التوقف القديمة",
                    "خدمة صور شاشة التوقف", Level.SAFE),
            new Entry("com.google.android.videos", "Google TV (أفلام جوجل)",
                    "متجر أفلام جوجل", Level.SAFE),
            new Entry("com.google.android.youtube.tvmusic", "YouTube Music",
                    "تطبيق الموسيقى (مش يوتيوب العادي)", Level.SAFE),
            new Entry("com.google.android.play.games", "Google Play Games",
                    "خدمة ألعاب جوجل", Level.SAFE),
            new Entry("com.google.android.feedback", "إرسال الملاحظات لجوجل",
                    "مش محتاجها", Level.SAFE),
            new Entry("com.google.android.tv.bugreportsender", "إرسال تقارير الأعطال",
                    "مش محتاجها", Level.SAFE),
            new Entry("com.android.printspooler", "خدمة الطباعة",
                    "مفيش طباعة على التلفزيون", Level.SAFE),
            new Entry("com.android.bips", "خدمة الطباعة الافتراضية",
                    "مفيش طباعة على التلفزيون", Level.SAFE),

            // ---- قوي ----
            new Entry("com.google.android.katniss", "مساعد جوجل والبحث الصوتي",
                    "⚠ المايك والبحث بالصوت هيقفوا", Level.STRONG),
            new Entry("com.google.android.speech.pumpkin", "التعرّف على الصوت",
                    "⚠ جزء من البحث الصوتي", Level.STRONG),
            new Entry("com.google.android.apps.mediashell", "Chromecast built-in",
                    "⚠ البث من الموبايل للتلفزيون هيقف", Level.STRONG),
            new Entry("com.google.android.tv", "القنوات المباشرة (Live Channels)",
                    "تطبيق قنوات جوجل", Level.STRONG),
            new Entry("com.google.android.marvin.talkback", "قارئ الشاشة TalkBack",
                    "خاص بضعاف البصر", Level.STRONG),
            new Entry("com.google.android.tts", "تحويل النص لكلام",
                    "خاص بقارئ الشاشة", Level.STRONG)
    );

    /** حاجات ممنوع البرنامج يلمسها أبدًا. */
    public static final Set<String> NEVER = new HashSet<>(Arrays.asList(
            "android",
            "com.android.vending",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.tv.settings",
            "com.android.settings",
            "com.android.systemui",
            "com.google.android.tungsten.setupwraith",
            "com.google.android.apps.tv.launcherx",
            "com.google.android.tvlauncher",
            "com.google.android.leanbacklauncher",
            "com.google.android.leanback.ime",
            "com.google.android.inputmethod.latin",
            "com.google.android.tv.remote.service",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.google.android.permissioncontroller",
            "com.android.bluetooth",
            "com.spocky.projengmenu",
            BuildConfigHolder.PACKAGE
    ));

    public static Entry find(String pkg) {
        for (Entry e : ENTRIES) if (e.pkg.equals(pkg)) return e;
        return null;
    }

    private Catalog() {
    }

    /** اسم الباكدج بتاعنا من غير ما نعتمد على BuildConfig. */
    static final class BuildConfigHolder {
        static final String PACKAGE = "com.boxbooster.app";
    }
}
