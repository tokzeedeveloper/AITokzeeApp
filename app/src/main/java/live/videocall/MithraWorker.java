package live.videocall;


import android.content.Context;
import androidx.annotation.NonNull;

import live.videocall.AvailabilityManager;
import live.videocall.PersistentAlarmManagerListener;

import java.util.Random;

public class MithraWorker extends PersistentAlarmManagerListener {

    public static void schedule(Context context) {
        new MithraWorker().onReceive(context, getScheduleIntent());
    }

    @Override
    protected boolean shouldScheduleExact() {
        return true;
    }

    @Override
    protected long onAlarm(Context context, long scheduledTime) {
        checkForHostStatus();
        getNextTimeToFetch result = getGetNextTimeToFetch();
        return result.baseTime + result.jitter;
    }

    @Override
    protected long getNextScheduledExecutionTime(Context context) {
        getNextTimeToFetch result = getGetNextTimeToFetch();
        return result.baseTime + result.jitter;
    }

    private void checkForHostStatus() {
        AvailabilityManager.INSTANCE.checkAvailability();
    }

    @NonNull
    private static getNextTimeToFetch getGetNextTimeToFetch() {
        Random random = new Random();
        int jitter = random.nextInt(5 * 60 * 1000); // Jitter up to 5 minutes in milliseconds
        long baseTime = System.currentTimeMillis() + 30 * 60 * 1000; // 30 minutes in milliseconds
        return new getNextTimeToFetch(jitter, baseTime);
    }

    private static class getNextTimeToFetch {
        public final int jitter;
        public final long baseTime;

        public getNextTimeToFetch(int jitter, long baseTime) {
            this.jitter = jitter;
            this.baseTime = baseTime;
        }
    }
}
