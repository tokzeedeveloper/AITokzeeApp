package live.videocall;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;

import live.videocall.PendingIntentFlags;

import timber.log.Timber;

public abstract class PersistentAlarmManagerListener extends BroadcastReceiver {

    private static final String TAG = "PersistentAlarmManager";
    private static final String ACTION_SCHEDULE = "bestiecall.ACTION_SCHEDULE";

    protected static @NonNull Intent getScheduleIntent() {
        Intent scheduleIntent = new Intent();
        scheduleIntent.setAction(ACTION_SCHEDULE);
        return scheduleIntent;
    }

    protected abstract long getNextScheduledExecutionTime(Context context);

    protected abstract long onAlarm(Context context, long scheduledTime);

    @Override
    public void onReceive(Context context, Intent intent) {
        Timber.tag(TAG).i("onReceive(%s)", intent.getAction());

        long scheduledTime = getNextScheduledExecutionTime(context);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent alarmIntent = new Intent(context, getClass());
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 0, alarmIntent, PendingIntentFlags.immutable());

        scheduledTime = onAlarm(context, scheduledTime);

        if (pendingIntent == null) {
            Timber.tag(TAG).i("PendingIntent somehow null, skipping");
            return;
        }

        alarmManager.cancel(pendingIntent);

        if (shouldScheduleExact()) {
            scheduleExact(alarmManager, scheduledTime, pendingIntent);
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, scheduledTime, pendingIntent);
        }
    }

    private void scheduleExact(AlarmManager alarmManager, long scheduledTime, PendingIntent pendingIntent) {
        boolean hasManagerPermission = Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms();
        if (hasManagerPermission) {
            try {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, scheduledTime, pendingIntent);
                return;
            } catch (Exception e) {
                Timber.tag(TAG).e(e);
            }
        }
        alarmManager.set(AlarmManager.RTC_WAKEUP, scheduledTime, pendingIntent);
    }

    protected boolean shouldScheduleExact() {
        return false;
    }
}