package br.renan.hy320home;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

/**
 * Atalhos do sistema com fallback seguro: cada Intent so e disparado
 * se resolver para alguma tela existente; qualquer falha retorna
 * false para a interface mostrar um aviso, nunca quebra a Home.
 */
final class ShortcutActions {

    private static final String PLAY_STORE_PACKAGE = "com.android.vending";

    private ShortcutActions() {
    }

    static boolean openSettings(Context context) {
        return openFirst(context, new Intent(Settings.ACTION_SETTINGS));
    }

    static boolean openWifi(Context context) {
        return openFirst(context,
                new Intent(Settings.ACTION_WIFI_SETTINGS),
                new Intent(Settings.ACTION_WIRELESS_SETTINGS),
                new Intent(Settings.ACTION_SETTINGS));
    }

    static boolean openBluetooth(Context context) {
        return openFirst(context,
                new Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                new Intent(Settings.ACTION_WIRELESS_SETTINGS),
                new Intent(Settings.ACTION_SETTINGS));
    }

    static boolean openInputs(Context context) {
        return openFirst(context,
                new Intent("android.settings.TV_INPUT_SETTINGS"),
                new Intent("android.media.tv.action.SETUP_INPUTS"),
                new Intent(Settings.ACTION_SETTINGS));
    }

    static boolean hasPlayStore(Context context) {
        try {
            return context.getPackageManager()
                    .getApplicationInfo(PLAY_STORE_PACKAGE, 0).enabled;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean openPlayStore(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent leanback = pm.getLeanbackLaunchIntentForPackage(PLAY_STORE_PACKAGE);
        if (leanback != null && openFirst(context, leanback)) {
            return true;
        }
        Intent normal = pm.getLaunchIntentForPackage(PLAY_STORE_PACKAGE);
        if (normal != null && openFirst(context, normal)) {
            return true;
        }
        Intent market = new Intent(Intent.ACTION_VIEW,
                Uri.parse("market://details?id=" + context.getPackageName()));
        market.setPackage(PLAY_STORE_PACKAGE);
        return openFirst(context, market);
    }

    static boolean openProjection(Context context) {
        // Caminho normal do menu do fabricante: abrir direto a
        // ProjectionActivity faz o zoom fechar (SecurityException).
        Intent home = new Intent();
        home.setComponent(new android.content.ComponentName(
                "com.htc.htcsettings", "com.htc.activity.HomeActivity"));
        if (openFirst(context, home)) {
            return true;
        }
        Intent launch = context.getPackageManager()
                .getLaunchIntentForPackage("com.htc.htcsettings");
        if (launch != null && openFirst(context, launch)) {
            return true;
        }
        return openSettings(context);
    }

    static boolean openSound(Context context) {
        return openFirst(context,
                new Intent(Settings.ACTION_SOUND_SETTINGS),
                new Intent(Settings.ACTION_SETTINGS));
    }

    static boolean openPackage(Context context, String pkg) {
        PackageManager pm = context.getPackageManager();
        Intent leanback = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (leanback != null && openFirst(context, leanback)) {
            return true;
        }
        Intent normal = pm.getLaunchIntentForPackage(pkg);
        return normal != null && openFirst(context, normal);
    }

    static android.graphics.drawable.Drawable iconFor(Context context, String pkg) {
        try {
            return context.getPackageManager().getApplicationIcon(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean openFirst(Context context, Intent... intents) {
        PackageManager pm = context.getPackageManager();
        for (Intent intent : intents) {
            if (intent == null) {
                continue;
            }
            try {
                if (pm.resolveActivity(intent, 0) == null) {
                    continue;
                }
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return true;
            } catch (Exception e) {
                // Tenta o proximo fallback.
            }
        }
        return false;
    }
}
