package com.boxbooster.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** أساس كل الشاشات: شغل في الخلفية + اتصال بـ ADB قبل أي أمر. */
public abstract class BaseActivity extends Activity {

    static final ExecutorService BG = Executors.newSingleThreadExecutor();

    public interface AdbTask {
        void run() throws Exception;
    }

    protected void ui(Runnable r) {
        runOnUiThread(r);
    }

    static SharedPreferences flags(Context c) {
        return c.getApplicationContext().getSharedPreferences("flags", MODE_PRIVATE);
    }

    /** الجهاز وافق قبل كده على مفتاحنا؟ (يعني نقدر نتصل من غير رسالة) */
    static boolean approvedOnce(Context c) {
        return flags(c).getBoolean("approved", false);
    }

    static void markApproved(Context c) {
        flags(c).edit().putBoolean("approved", true).apply();
    }

    /** يتصل لو محتاج، وبعدين ينفّذ المهمة، وكل حاجة بتتكتب في الـ log. */
    protected void withAdb(TextView log, AdbTask task, Runnable after) {
        BG.execute(() -> {
            try {
                if (!Adb.isConnected()) {
                    Ui.append(this, log, "• جاري الاتصال بالجهاز…");
                    Adb.connect(this, () -> Ui.append(this, log,
                            "👀 بص على الشاشة: هتلاقي رسالة \"Allow USB debugging?\". "
                                    + "علّم على \"Always allow\" ودوس OK."));
                    markApproved(this);
                    Ui.append(this, log, "✓ متصل");
                }
                task.run();
            } catch (Exception e) {
                Ui.append(this, log, "✗ " + Adb.explain(e));
            } finally {
                if (after != null) ui(after);
            }
        });
    }
}
