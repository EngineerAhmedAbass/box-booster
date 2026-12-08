package com.boxbooster.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/** لو Projectivy اتمسح وواجهة جوجل كانت مقفولة، نرجّعها فورًا عشان الجهاز ميفضلش من غير واجهة. */
public class LauncherGuardReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Uri data = intent.getData();
        if (data == null || !Optimizer.PROJECTIVY.equals(data.getSchemeSpecificPart())) return;
        Context app = context.getApplicationContext();
        if (new Store(app).launcherDisabled().isEmpty()) return;

        PendingResult pending = goAsync();
        new Thread(() -> {
            try {
                Optimizer.restoreLauncher(app, null);
            } catch (Exception ignored) {
            } finally {
                pending.finish();
            }
        }).start();
    }
}
