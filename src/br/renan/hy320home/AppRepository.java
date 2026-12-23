package br.renan.hy320home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Consulta os aplicativos instalados e habilitados.
 *
 * Padrao: apenas apps de TV (LEANBACK_LAUNCHER). No modo "todos",
 * acrescenta tambem apps comuns (LAUNCHER) que ainda nao estejam
 * na lista. Sem rede, sem cache em disco, sem servico.
 */
final class AppRepository {

    private AppRepository() {
    }

    static List<AppEntry> load(Context context, boolean includeAllApps) {
        PackageManager pm = context.getPackageManager();
        Map<String, AppEntry> byPackage = new LinkedHashMap<String, AppEntry>();

        addFromCategory(context, pm, Intent.CATEGORY_LEANBACK_LAUNCHER, byPackage);
        if (includeAllApps) {
            addFromCategory(context, pm, Intent.CATEGORY_LAUNCHER, byPackage);
        }

        List<AppEntry> apps = new ArrayList<AppEntry>(byPackage.values());
        final Collator collator = Collator.getInstance(new Locale("pt", "BR"));
        Collections.sort(apps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return collator.compare(a.label, b.label);
            }
        });
        return apps;
    }

    private static void addFromCategory(Context context, PackageManager pm,
                                        String category,
                                        Map<String, AppEntry> byPackage) {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(category);

        List<ResolveInfo> resolved;
        if (Build.VERSION.SDK_INT >= 33) {
            resolved = pm.queryIntentActivities(intent,
                    PackageManager.ResolveInfoFlags.of(0));
        } else {
            resolved = pm.queryIntentActivities(intent, 0);
        }
        if (resolved == null) {
            return;
        }

        String selfPackage = context.getPackageName();
        for (ResolveInfo info : resolved) {
            if (info == null || info.activityInfo == null) {
                continue;
            }
            String pkg = info.activityInfo.packageName;
            if (pkg == null || pkg.equals(selfPackage) || byPackage.containsKey(pkg)) {
                continue;
            }
            if (!info.activityInfo.enabled
                    || (info.activityInfo.applicationInfo != null
                    && !info.activityInfo.applicationInfo.enabled)) {
                continue;
            }
            CharSequence labelSeq = info.loadLabel(pm);
            String label = labelSeq != null ? labelSeq.toString().trim() : pkg;
            if (label.length() == 0) {
                label = pkg;
            }
            ComponentName component =
                    new ComponentName(pkg, info.activityInfo.name);
            byPackage.put(pkg, new AppEntry(label, pkg, component, info.loadIcon(pm)));
        }
    }

    /** Assinatura barata para evitar remontar a grade sem mudanca real. */
    static String signature(List<AppEntry> apps) {
        StringBuilder sb = new StringBuilder(apps.size() * 24);
        for (AppEntry app : apps) {
            sb.append(app.packageName).append('/')
                    .append(app.component.getClassName()).append(':')
                    .append(app.label).append(';');
        }
        return sb.toString();
    }
}
