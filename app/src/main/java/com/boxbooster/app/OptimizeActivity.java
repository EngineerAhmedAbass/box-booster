package com.boxbooster.app;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** "حسّن الجهاز": اختار المستوى، راجع الخطة، ونفّذ. */
public class OptimizeActivity extends BaseActivity {

    private LinearLayout planBox;
    private TextView log;
    private View runButton;
    private View safeButton;
    private Optimizer.Plan plan;
    private boolean running;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.page(this, "حسّن الجهاز",
                "اختار المستوى. هتشوف كل حاجة هتتعمل قبل التنفيذ، وتقدر تشيل أي حاجة منها.");

        safeButton = Ui.button(this, "🛡 آمن",
                "اقتراحات جوجل والحاجات اللي جت مع الجهاز ومحدش بيستخدمها + أنيميشن 0.5x",
                v -> load(Catalog.Level.SAFE));
        root.addView(safeButton);
        root.addView(Ui.button(this, "🚀 قوي",
                "كل اللي في الآمن + مساعد جوجل والبحث الصوتي والبث + التطبيقات اللي جت مع الجهاز ومش في \"تطبيقاتي\" + قفل الأنيميشن",
                v -> load(Catalog.Level.STRONG)));

        planBox = new LinearLayout(this);
        planBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(planBox);

        log = Ui.logBox(this);
        root.addView(log);

        String last = new Store(this).lastLevel();
        load("STRONG".equals(last) ? Catalog.Level.STRONG : Catalog.Level.SAFE);
        safeButton.requestFocus();
    }

    private void load(Catalog.Level level) {
        if (running) return;
        plan = Optimizer.buildPlan(this, level);
        planBox.removeAllViews();
        log.setText("");
        log.setVisibility(View.GONE);

        boolean strong = level == Catalog.Level.STRONG;
        planBox.addView(Ui.section(this, "الخطة: " + (strong ? "قوي 🚀" : "آمن 🛡")));
        if (strong) {
            TextView w = Ui.text(this, "⚠ في المستوى القوي المايك والبحث الصوتي والبث من الموبايل هيقفوا لو سبتهم متعلّمين.",
                    15, R.color.warn);
            w.setPadding(0, 0, 0, Ui.dp(this, 8));
            planBox.addView(w);
        }

        planBox.addView(Ui.checkRow(this, null,
                strong ? "قفل الأنيميشن خالص" : "تقليل الأنيميشن إلى 0.5x",
                "التطبيقات والقوايم تحس إنها بتفتح أسرع", plan.animations, c -> plan.animations = c));
        planBox.addView(Ui.checkRow(this, null, "قفل التطبيقات اللي شغالة في الخلفية",
                "يفضّي رامات قبل ما تفتح التطبيق", plan.killBackground, c -> plan.killBackground = c));
        planBox.addView(Ui.checkRow(this, null, "تسريع فتح التطبيقات (تجميع)",
                "زي اللي أندرويد بيعمله بالليل، بس دلوقتي. بياخد من 5 لـ 15 دقيقة", plan.compileApps, c -> plan.compileApps = c));

        planBox.addView(Ui.section(this, plan.items.isEmpty()
                ? "مفيش تطبيقات تتعطّل (كله محمي أو متعطّل خلاص)"
                : "هيتعطّل (" + plan.items.size() + "): شيل العلامة من أي حاجة عايزها"));
        for (Optimizer.Item item : plan.items) {
            planBox.addView(Ui.checkRow(this, iconOf(item.pkg), item.name, item.note, item.checked, c -> item.checked = c));
        }
        if (!new Store(this).disabledByUs().isEmpty()) {
            planBox.addView(Ui.text(this,
                    "أي حاجة البرنامج عطّلها قبل كده ومش موجودة في الخطة دي هترجع تشتغل.",
                    14, R.color.muted));
        }

        runButton = Ui.button(this, "✅ نفّذ", null, v -> run());
        planBox.addView(runButton);
    }

    private android.graphics.drawable.Drawable iconOf(String pkg) {
        try {
            return getPackageManager().getApplicationIcon(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    private void run() {
        if (running) return;
        running = true;
        log.setText("");
        long before = Optimizer.availableRamMb(this);
        Ui.append(this, log, "الرامات الفاضية قبل: " + before + " ميجا");
        withAdb(log, () -> {
            Optimizer.apply(this, plan, line -> Ui.append(this, log, line));
            Thread.sleep(2500);
            long after = Optimizer.availableRamMb(this);
            Ui.append(this, log, "الرامات الفاضية بعد: " + after + " ميجا (" + (after >= before ? "+" : "") + (after - before) + ")");
            Ui.append(this, log, "✓ خلصنا! جرّب تفتح تطبيقاتك دلوقتي.");
        }, () -> {
            running = false;
            log.requestFocus();
        });
        log.setFocusable(true);
    }
}
