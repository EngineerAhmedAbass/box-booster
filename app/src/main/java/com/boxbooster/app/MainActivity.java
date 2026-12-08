package com.boxbooster.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

/** الشاشة الرئيسية. */
public class MainActivity extends BaseActivity {

    private TextView ram;
    private TextView status;
    private TextView log;
    private LinearLayout setupButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.page(this, "مُسرّع البوكس ⚡", "يخفّف الجهاز عشان التطبيقات تفتح أسرع");

        ram = Ui.text(this, "", 18, R.color.text);
        root.addView(ram);
        status = Ui.text(this, "", 16, R.color.muted);
        status.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 16));
        root.addView(status);

        setupButton = Ui.button(this, "الإعداد (مرة واحدة)",
                "تفعيل USB debugging والموافقة على رسالة الاتصال",
                v -> startActivity(new Intent(this, SetupActivity.class)));
        root.addView(setupButton);
        root.addView(Ui.button(this, "تطبيقاتي",
                "علّم على التطبيقات اللي بتستخدمها عشان متتلمسش أبدًا",
                v -> startActivity(new Intent(this, AppsActivity.class))));
        root.addView(Ui.button(this, "حسّن الجهاز",
                "اختار آمن أو قوي، شوف اللي هيتعمل، ونفّذ",
                v -> startActivity(new Intent(this, OptimizeActivity.class))));
        root.addView(Ui.button(this, "الواجهة (Projectivy)",
                "واجهة خفيفة بدل واجهة Google TV",
                v -> startActivity(new Intent(this, LauncherActivity.class))));
        root.addView(Ui.button(this, "رجّع كل حاجة",
                "يرجّع الجهاز زي ما كان قبل البرنامج بالظبط",
                v -> confirmRestore()));

        log = Ui.logBox(this);
        root.addView(log);

        setupButton.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        long avail = Optimizer.availableRamMb(this);
        long total = Optimizer.totalRamMb(this);
        ram.setText("الرامات الفاضية دلوقتي: " + avail + " ميجا من " + total + " ميجا");
        refreshStatus();
        // لو الجهاز وافق قبل كده، نتصل في الخلفية من غير ما نزعجك
        if (!Adb.isConnected() && approvedOnce(this)) {
            BG.execute(() -> {
                try {
                    Adb.connect(this, null);
                } catch (Exception ignored) {
                }
                ui(this::refreshStatus);
            });
        }
    }

    private void refreshStatus() {
        if (Adb.isConnected()) {
            status.setText("✓ متصل بالجهاز وجاهز");
            status.setTextColor(Ui.color(this, R.color.ok));
        } else if (approvedOnce(this)) {
            status.setText("… جاري الاتصال (لو فضل كده، ادخل على الإعداد)");
            status.setTextColor(Ui.color(this, R.color.muted));
        } else {
            status.setText("ابدأ من \"الإعداد\" الأول");
            status.setTextColor(Ui.color(this, R.color.warn));
        }
    }

    private void confirmRestore() {
        new AlertDialog.Builder(this)
                .setTitle("رجّع كل حاجة؟")
                .setMessage("كل التطبيقات اللي اتعطّلت هترجع تشتغل، والأنيميشن والواجهة هيرجعوا زي ما كانوا.")
                .setPositiveButton("أيوه، رجّع", (d, w) -> {
                    log.setText("");
                    withAdb(log, () -> Optimizer.restoreAll(this, line -> Ui.append(this, log, line)), this::refreshStatus);
                })
                .setNegativeButton("لأ", null)
                .show();
    }
}
