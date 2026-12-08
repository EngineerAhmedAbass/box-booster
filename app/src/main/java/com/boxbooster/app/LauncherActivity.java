package com.boxbooster.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

/** "الواجهة": يخلّي Projectivy الواجهة الأساسية بدل Google TV، ويرجّعها في أي وقت. */
public class LauncherActivity extends BaseActivity {

    private LinearLayout box;
    private TextView log;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.page(this, "الواجهة (Projectivy)",
                "واجهة خفيفة من غير اقتراحات وإعلانات، بتوفّر رامات كتير مقارنة بواجهة Google TV.");
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box);
        log = Ui.logBox(this);
        root.addView(log);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        box.removeAllViews();
        boolean installed = Optimizer.isInstalled(this, Optimizer.PROJECTIVY);
        boolean active = Optimizer.projectivyIsHome(this);

        if (!installed) {
            box.addView(Ui.text(this, "Projectivy مش متسطّب لسه.", 18, R.color.text));
            LinearLayout b = Ui.button(this, "نزّل Projectivy من Play Store",
                    "نزّله وارجع هنا", v -> openStore());
            box.addView(b);
            if (active) {
                box.addView(restoreButton());
            }
            b.requestFocus();
            return;
        }

        if (active) {
            TextView t = Ui.text(this, "✓ Projectivy هو الواجهة الأساسية دلوقتي.", 18, R.color.ok);
            box.addView(t);
            LinearLayout r = restoreButton();
            box.addView(r);
            r.requestFocus();
        } else {
            box.addView(Ui.text(this, "Projectivy متسطّب ✓. خليه الواجهة الأساسية:", 18, R.color.text));
            LinearLayout b = Ui.button(this, "خلّي Projectivy الواجهة الأساسية",
                    "واجهة Google TV هتتقفل (مش هتتمسح) وتقدر ترجّعها في أي وقت من هنا",
                    v -> {
                        log.setText("");
                        withAdb(log, () -> Optimizer.makeProjectivyHome(this, line -> Ui.append(this, log, line)), this::render);
                    });
            box.addView(b);
            b.requestFocus();
        }
        box.addView(Ui.text(this,
                "أمان: لو مسحت Projectivy بعدين، البرنامج هيرجّع واجهة جوجل لوحده. "
                        + "والأفضل ترجّعها من هنا الأول قبل ما تمسحه.",
                14, R.color.muted));
    }

    private LinearLayout restoreButton() {
        return Ui.button(this, "رجّع واجهة Google TV", null, v -> {
            log.setText("");
            withAdb(log, () -> Optimizer.restoreLauncher(this, line -> Ui.append(this, log, line)), this::render);
        });
    }

    private void openStore() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + Optimizer.PROJECTIVY)));
        } catch (Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + Optimizer.PROJECTIVY)));
        }
    }
}
