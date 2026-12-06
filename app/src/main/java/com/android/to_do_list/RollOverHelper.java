
package com.android.to_do_list;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import java.util.concurrent.TimeUnit;
import java.text.ParseException;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;
public class RollOverHelper {

    public static String getTodayString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
    }

    public static List<Task> findOverdueTasks(List<Task> allTasks) {
        List<Task> overdue = new ArrayList<>();
        String today = getTodayString();

        for (Task task : allTasks) {
            // Unfinished task scheduled strictly before today
            if (!task.isCompleted() && task.getScheduledDate().compareTo(today) < 0) {
                overdue.add(task);
            }
        }
        return overdue;
    }

    // <---  THIS METHOD IS FOR TIME-CAPSULE COUNTDOWN --->
    public static String getTimeCapsuleLabel(String scheduledDate) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        try {
            Date today = format.parse(getTodayString());
            Date target = format.parse(scheduledDate);
            if (today == null || target == null) return "";

            long diffInMillis = target.getTime() - today.getTime();
            long daysRemaining = TimeUnit.DAYS.convert(diffInMillis, TimeUnit.MILLISECONDS);

            if (daysRemaining == 1) {
                return "🔒 Unlocks tomorrow";
            } else if (daysRemaining > 1) {
                return "🔒 Unlocks in " + daysRemaining + " days";
            }
        } catch (ParseException e) {
            return "";
        }
        return "";
    }


    //-------Method for calculateCurrentStreak
    public static int calculateCurrentStreak(List<Task> allTasks) {
        Set<String> completedDates = new HashSet<>();
        for (Task task : allTasks) {
            if (task.isCompleted()) {
                completedDates.add(task.getScheduledDate());
            }
        }

        if (completedDates.isEmpty()) return 0;

        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        Calendar cal = Calendar.getInstance();
        String todayStr = format.format(cal.getTime());

        // If today has no completed task yet, start checking from yesterday so streak isn't broken mid-day
        if (!completedDates.contains(todayStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }

        int streak = 0;
        while (completedDates.contains(format.format(cal.getTime()))) {
            streak++;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

}
