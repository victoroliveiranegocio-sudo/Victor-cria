package com.victor.victorcria;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/* loaded from: classes.dex */
public class BreakReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "pausas";
    public static final String EXTRA_BOARD_NAME = "break_board_name";
    public static final String EXTRA_KIND = "break_kind";
    public static final String EXTRA_SUGGESTION = "break_suggestion";
    public static final String KIND_PAUSE_DONE = "pause_done";
    public static final String KIND_REMINDER = "reminder";
    public static final int NOTIFICATION_PAUSE_DONE = 1602;
    public static final int NOTIFICATION_REMINDER = 1601;
    private static final int REQUEST_PAUSE_DONE = 1602;
    private static final int REQUEST_REMINDER = 1601;

    public static void cancel(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService("alarm");
        if (alarmManager == null) {
            return;
        }
        try {
            alarmManager.cancel(pendingIntent(context, KIND_REMINDER, "", ""));
        } catch (Exception unused) {
        }
        try {
            alarmManager.cancel(pendingIntent(context, KIND_PAUSE_DONE, "", ""));
        } catch (Exception unused2) {
        }
    }

    private static PendingIntent pendingIntent(Context context, String str, String str2, String str3) {
        Intent intent = new Intent(context, (Class<?>) BreakReminderReceiver.class);
        intent.putExtra(EXTRA_KIND, str);
        if (str2 == null) {
            str2 = "";
        }
        intent.putExtra(EXTRA_BOARD_NAME, str2);
        if (str3 == null) {
            str3 = "";
        }
        intent.putExtra(EXTRA_SUGGESTION, str3);
        return PendingIntent.getBroadcast(context, KIND_PAUSE_DONE.equals(str) ? 1602 : 1601, intent, 201326592);
    }

    public static void schedule(Context context, long j, String str, String str2, String str3) {
        AlarmManager alarmManager;
        if (j > System.currentTimeMillis() && (alarmManager = (AlarmManager) context.getSystemService("alarm")) != null) {
            try {
                alarmManager.setAndAllowWhileIdle(0, j, pendingIntent(context, str, str2, str3));
            } catch (Exception unused) {
            }
        }
    }

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        String str = KIND_REMINDER;
        String stringExtra = intent == null ? KIND_REMINDER : intent.getStringExtra(EXTRA_KIND);
        String stringExtra2 = intent == null ? "" : intent.getStringExtra(EXTRA_BOARD_NAME);
        String stringExtra3 = intent != null ? intent.getStringExtra(EXTRA_SUGGESTION) : "";
        boolean equals = KIND_PAUSE_DONE.equals(stringExtra);
        NotificationManager notificationManager = (NotificationManager) context.getSystemService("notification");
        if (notificationManager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0) {
            NotificationChannel notificationChannel = new NotificationChannel(CHANNEL_ID, "Pausas do mascote", 3);
            notificationChannel.setDescription("Lembretes de pausa durante o estudo no VICTOR CRIA");
            notificationManager.createNotificationChannel(notificationChannel);
            Intent intent2 = new Intent(context, (Class<?>) MainActivity.class);
            intent2.setFlags(872415232);
            if (equals) {
                str = KIND_PAUSE_DONE;
            }
            intent2.putExtra(EXTRA_KIND, str);
            PendingIntent activity = PendingIntent.getActivity(context, equals ? 1602 : 1601, intent2, 201326592);
            String str2 = equals ? "Pausa feita, safado! Bora voltar? 🎨" : "Hora da pausa, safado 🕐";
            if (equals) {
                stringExtra3 = "Seus 5 min de pausa acabaram. Toque para voltar ao estudo.";
            } else if (stringExtra3 == null || stringExtra3.isEmpty()) {
                stringExtra3 = "O mascote sugere uma pausa para beber água, relaxar e andar um pouco.";
            }
            if (stringExtra2 != null && !stringExtra2.isEmpty() && !equals) {
                stringExtra3 = "Estudando \"" + stringExtra2 + "\". " + stringExtra3;
            }
            try {
                notificationManager.notify(equals ? 1602 : 1601, new Notification.Builder(context, CHANNEL_ID).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(str2).setContentText(stringExtra3).setStyle(new Notification.BigTextStyle().bigText(stringExtra3)).setContentIntent(activity).setAutoCancel(true).build());
            } catch (Exception unused) {
            }
        }
    }
}
