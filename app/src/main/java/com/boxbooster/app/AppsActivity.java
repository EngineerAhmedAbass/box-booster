package com.boxbooster.app;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** "تطبيقاتي": البرنامج بيقرا كل التطبيقات وإنت بتعلّم على اللي بتستخدمها. */
public class AppsActivity extends BaseActivity {

    private Set<String> protectedApps;
    private Store store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.page(this, "تطبيقاتي",
                "علّم ✓ على كل تطبيق بتستخدمه. التطبيقات المعلّمة مش هتتلمس أبدًا، مهما كان المستوى.");

        Optimizer.ensureProtectedDefaults(this);
        store = new Store(this);
        protectedApps = store.protectedApps();
        PackageManager pm = getPackageManager();

        List<ResolveInfo> apps = Optimizer.launchableApps(this);
        Set<String> shown = new HashSet<>();
        View first = null;
        for (ResolveInfo ri : apps) {
            String pkg = ri.activityInfo.packageName;
            if (Catalog.NEVER.contains(pkg)) continue;
            shown.add(pkg);
            Drawable icon = ri.activityInfo.loadBanner(pm);
            if (icon == null) icon = ri.loadIcon(pm);
            String note = Optimizer.isSystem(ri.activityInfo.applicationInfo) ? "جه مع الجهاز" : "إنت اللي منزّله";
            View row = row(icon, String.valueOf(ri.loadLabel(pm)), note, pkg);
            root.addView(row);
            if (first == null) first = row;
        }

        // تطبيقات البرنامج عطّلها قبل كده (مش ظاهرة فوق لأنها متعطّلة)
        boolean header = false;
        for (String pkg : store.disabledByUs()) {
            if (shown.contains(pkg) || Catalog.find(pkg) != null) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS);
                if (!header) {
                    root.addView(Ui.section(this, "متعطّلة دلوقتي بالبرنامج"));
                    header = true;
                }
                root.addView(row(pm.getApplicationIcon(ai), String.valueOf(pm.getApplicationLabel(ai)),
                        "علّم عليها لو عايزها ترجع في التحسين الجاي", pkg));
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        if (first != null) first.requestFocus();
    }

    private View row(Drawable icon, String label, String note, String pkg) {
        return Ui.checkRow(this, icon, label, note, protectedApps.contains(pkg), checked -> {
            if (checked) protectedApps.add(pkg);
            else protectedApps.remove(pkg);
            store.setProtectedApps(protectedApps);
        });
    }
}
