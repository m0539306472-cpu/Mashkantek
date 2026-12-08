package com.mashkantek.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Map;

public final class Reminders {
    private static final String PREFS = "reminders";
    private static final String SEP = "\u0001";

    private Reminders() {}

    static void schedule(Context ctx, String id, long when, String title, String body) {
        prefs(ctx).edit().putString(id, when + SEP + title + SEP + body).apply();
        set(ctx, id, when, title, body);
    }

    static void cancel(Context ctx, String id) {
        prefs(ctx).edit().remove(id).apply();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(ctx, id, "", ""));
    }

    static void remove(Context ctx, String id) {
        prefs(ctx).edit().remove(id).apply();
    }

    static void restoreAll(Context ctx) {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, ?> e : prefs(ctx).getAll().entrySet()) {
            String[] p = String.valueOf(e.getValue()).split(SEP, -1);
            if (p.length < 3) continue;
            try {
                long when = Long.parseLong(p[0]);
                set(ctx, e.getKey(), Math.max(when, now + 5000), p[1], p[2]);
            } catch (NumberFormatException ignored) {}
        }
    }

    private static void set(Context ctx, String id, long when, String title, String body) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending(ctx, id, title, body));
    }

    private static PendingIntent pending(Context ctx, String id, String title, String body) {
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.setAction("com.mashkantek.app.REMINDER." + id);
        i.putExtra("id", id).putExtra("title", title).putExtra("body", body);
        return PendingIntent.getBroadcast(ctx, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
