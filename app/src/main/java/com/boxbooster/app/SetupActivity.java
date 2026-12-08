package com.boxbooster.app;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;

/** خطوات الإعداد لمرة واحدة. */
public class SetupActivity extends BaseActivity {

    private TextView log;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = Ui.page(this, "الإعداد (مرة واحدة)",
                "البرنامج محتاج صلاحية ADB عشان يقدر يغيّر الإعدادات ويعطّل التطبيقات.");

        root.addView(Ui.section(this, "١. فعّل Developer options"));
        root.addView(Ui.text(this,
                "Settings ← System ← About ← انزل لـ \"Android TV OS build\" "
                        + "ودوس عليه OK سبع مرات لحد ما يقولك \"You are now a developer\".",
                16, R.color.muted));

        root.addView(Ui.section(this, "٢. شغّل USB debugging"));
        root.addView(Ui.text(this,
                "Settings ← System ← Developer options ← شغّل \"USB debugging\".\n"
                        + "لو لقيت \"Network debugging\" أو \"ADB over network\" شغّله هو كمان.",
                16, R.color.muted));
        root.addView(Ui.button(this, "افتح الإعدادات", "يفتحلك Developer options (أو الإعدادات لو مش متفعّلة)", v -> openDevSettings()));

        root.addView(Ui.section(this, "٣. اتصل ووافق"));
        root.addView(Ui.text(this,
                "دوس \"اتصل\". هتظهر رسالة \"Allow USB debugging?\": علّم على \"Always allow from this computer\" ودوس OK.",
                16, R.color.muted));
        LinearLayout connect = Ui.button(this, "اتصل", null, v -> connect());
        root.addView(connect);

        log = Ui.logBox(this);
        root.addView(log);

        root.addView(Ui.section(this, "حل لو الاتصال مش راضي"));
        root.addView(Ui.text(this,
                "بعض الأجهزة مش بتفتح ADB على الشبكة لوحدها. اعمل ده مرة واحدة من موبايلك الأندرويد:\n"
                        + "١) الموبايل والبوكس لازم يكونوا على نفس الواي فاي.\n"
                        + "٢) نزّل على الموبايل تطبيق \"Bugjaeger Mobile ADB\" من Play Store.\n"
                        + "٣) على البوكس: Developer options ← Wireless debugging ← شغّله، وادخل على \"Pair device with pairing code\".\n"
                        + "٤) في Bugjaeger: اعمل Pair بالـ IP والبورت والكود اللي ظاهرين على التلفزيون، وبعدين اتصل.\n"
                        + "٥) شغّل أمر adb tcpip 5555 (في Bugjaeger هتلاقيه في أوامر الاتصال، "
                        + "أو من كمبيوتر: adb tcpip 5555).\n"
                        + "٦) ارجع هنا ودوس \"اتصل\".\n"
                        + "ملحوظة: بعد ما الجهاز يعمل ريستارت ممكن تحتاج تعيد الخطوة ٥ بس (التحسينات نفسها بتفضل محفوظة).",
                15, R.color.muted));

        connect.requestFocus();
    }

    private void openDevSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void connect() {
        log.setText("");
        Adb.disconnect();
        withAdb(log, () -> {
            String model = Adb.run(this, "getprop ro.product.model");
            String android = Adb.run(this, "getprop ro.build.version.release");
            Ui.append(this, log, "✓ تمام! الجهاز: " + model + " (أندرويد " + android + ")");
            Ui.append(this, log, "ارجع للصفحة الرئيسية وكمّل من \"تطبيقاتي\".");
        }, null);
    }
}
