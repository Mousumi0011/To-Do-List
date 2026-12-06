package com.android.to_do_list;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;

public class ComfortNotificationHelper {

    private static final String CHANNEL_ID = "calm_task_updates";
    private static final String CHANNEL_NAME = "Calm Task Reassurance";
    private static final int DAILY_SUMMARY_ID = 2001;

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Gentle confirmations and daily progress summaries");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void notifyTaskCreated(Context context, String taskTitle, String scheduledDate, boolean isToday) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        createNotificationChannel(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) System.currentTimeMillis(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String heading = isToday
                ? "Added to today’s plan 🌿"
                : "Safely tucked away for later 🔒";

        String body = isToday
                ? "“" + taskTitle + "” is safely on your list. Take it one step at a time."
                : "“" + taskTitle + "” is scheduled for " + scheduledDate + ". Relax—we’ll unlock it when the day arrives.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(heading)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat.from(context)
                .notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), builder.build());
    }

    public static void notifyTaskCompletedWithSummary(
            Context context,
            String completedTaskTitle,
            List<Task> todaysTasks
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        createNotificationChannel(context);

        int total = todaysTasks.size();
        int doneCount = 0;
        List<String> doneTitles = new ArrayList<>();
        List<String> pendingTitles = new ArrayList<>();

        for (Task t : todaysTasks) {
            if (t.isCompleted()) {
                doneCount++;
                doneTitles.add(t.getTitle());
            } else {
                pendingTitles.add(t.getTitle());
            }
        }

        int remainingCount = total - doneCount;
        boolean allDone = (remainingCount == 0 && total > 0);

        String heading = allDone
                ? "Congratulations! All " + total + " tasks completed 🎉"
                : "Great job! Completed “" + completedTaskTitle + "” ✨";

        String subSummary = allDone
                ? "You conquered every task on today’s list. Enjoy your peace!"
                : doneCount + " of " + total + " done • " + remainingCount + " still pending today";

        NotificationCompat.InboxStyle inboxStyle = new NotificationCompat.InboxStyle()
                .setBigContentTitle(heading)
                .setSummaryText(doneCount + "/" + total + " Completed");

        if (!doneTitles.isEmpty()) {
            inboxStyle.addLine("✅ Completed (" + doneTitles.size() + "): " + String.join(", ", doneTitles));
        }
        if (!pendingTitles.isEmpty()) {
            inboxStyle.addLine("⏳ Pending (" + pendingTitles.size() + "): " + String.join(", ", pendingTitles));
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                DAILY_SUMMARY_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(heading)
                .setContentText(subSummary)
                .setStyle(inboxStyle)
                .setOnlyAlertOnce(false)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat.from(context).notify(DAILY_SUMMARY_ID, builder.build());
    }
}
