package com.manara.studyorganizer;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Vibrator;

public class AlarmActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(MainActivity.ALARM_NOTIF_ID);
        }
        Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) {
            v.cancel();
        }
        Intent stopBroadcast = new Intent(MainActivity.ACTION_STOP_ALARM);
        stopBroadcast.setPackage(context.getPackageName());
        context.sendBroadcast(stopBroadcast);
    }
}
