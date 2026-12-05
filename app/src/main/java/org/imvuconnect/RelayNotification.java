package org.imvuconnect;

import android.app.*;
import android.content.*;

public final class RelayNotification {

    public static final String CHANNEL = "relay_connection";
    public static final int ID = 3001;

    public static Notification create(
        Context context, String status) {

        NotificationManager manager =
            context.getSystemService(
                NotificationManager.class);

        NotificationChannel channel =
            new NotificationChannel(
                CHANNEL,
                "IMVU Relay Connection",
                NotificationManager.IMPORTANCE_LOW);

        manager.createNotificationChannel(channel);

        Intent open = new Intent(
            context, MainActivity.class);

        open.setFlags(
            Intent.FLAG_ACTIVITY_SINGLE_TOP |
            Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent launch =
            PendingIntent.getActivity(
                context, 1, open,
                PendingIntent.FLAG_IMMUTABLE |
                PendingIntent.FLAG_UPDATE_CURRENT);

        Intent stop = new Intent();
        stop.setClassName(context,
            "org.imvuconnect.RelayService");
        stop.setAction("STOP");

        PendingIntent disconnect =
            PendingIntent.getService(
                context, 2, stop,
                PendingIntent.FLAG_IMMUTABLE |
                PendingIntent.FLAG_UPDATE_CURRENT);

        return new Notification.Builder(
            context, CHANNEL)
            .setContentTitle("IMVU Connect")
            .setContentText(status)
            .setSmallIcon(
                android.R.drawable.stat_notify_sync)
            .setContentIntent(launch)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Disconnect", disconnect)
            .build();
    }
}
