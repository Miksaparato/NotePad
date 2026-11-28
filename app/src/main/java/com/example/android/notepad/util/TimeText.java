package com.example.android.notepad.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * 时间戳展示工具：列表里用简短格式，编辑器里用完整格式。
 */
public final class TimeText {

    private TimeText() {
    }

    public static String shortTime(long timestamp) {
        if (timestamp <= 0) {
            return "";
        }
        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestamp);

        boolean sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR);
        boolean sameDay = sameYear
                && now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR);

        if (sameDay) {
            return "今天 " + format(timestamp, "HH:mm");
        }

        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameYear && yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)) {
            return "昨天 " + format(timestamp, "HH:mm");
        }

        if (sameYear) {
            return format(timestamp, "MM月dd日 HH:mm");
        }
        return format(timestamp, "yyyy年MM月dd日");
    }

    public static String fullTime(long timestamp) {
        if (timestamp <= 0) {
            return "";
        }
        return format(timestamp, "yyyy/MM/dd HH:mm");
    }

    private static String format(long timestamp, String pattern) {
        return new SimpleDateFormat(pattern, Locale.CHINA).format(new Date(timestamp));
    }
}
