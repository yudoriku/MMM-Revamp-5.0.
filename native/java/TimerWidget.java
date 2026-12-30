package com.mmm.moneymanager;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;

public class TimerWidget extends AppWidgetProvider {
  static final String START = "com.mmm.moneymanager.TIMER_START", STOP = "com.mmm.moneymanager.TIMER_STOP", DONE = "com.mmm.moneymanager.TIMER_DONE";

  static long end(Context c) {
    long e = c.getSharedPreferences("MMMWidgetPrefs", Context.MODE_PRIVATE).getLong("timerEnd", 0);
    return e > System.currentTimeMillis() ? e : 0;
  }

  private static PendingIntent send(Context c, int code, String action, int mins) {
    Intent i = new Intent(c, TimerWidget.class).setAction(action).putExtra("mins", mins);
    return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }

  static void set(Context c, long end) {
    c.getSharedPreferences("MMMWidgetPrefs", Context.MODE_PRIVATE).edit().putLong("timerEnd", end).apply();
    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent done = send(c, 40, DONE, 0);
    am.cancel(done);
    if (end > System.currentTimeMillis()) {
      if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, done);
      else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, done);
    }
    refresh(c);
  }

  static void refresh(Context c) {
    AppWidgetManager m = AppWidgetManager.getInstance(c);
    new TimerWidget().onUpdate(c, m, m.getAppWidgetIds(new ComponentName(c, TimerWidget.class)));
  }

  @Override
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    long end = end(c);
    for (int id : ids) {
      RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_timer);
      long base = SystemClock.elapsedRealtime() + (end == 0 ? 0 : end - System.currentTimeMillis());
      if (Build.VERSION.SDK_INT >= 24) v.setChronometerCountDown(R.id.timer_clock, true);
      v.setChronometer(R.id.timer_clock, base, null, end != 0);
      v.setOnClickPendingIntent(R.id.timer_5, send(c, 41, START, 5));
      v.setOnClickPendingIntent(R.id.timer_10, send(c, 42, START, 10));
      v.setOnClickPendingIntent(R.id.timer_25, send(c, 43, START, 25));
      v.setOnClickPendingIntent(R.id.timer_stop, send(c, 44, STOP, 0));
      m.updateAppWidget(id, v);
    }
  }

  @Override
  public void onReceive(Context c, Intent i) {
    String a = i.getAction();
    if (START.equals(a)) set(c, System.currentTimeMillis() + i.getIntExtra("mins", 5) * 60000L);
    else if (STOP.equals(a)) set(c, 0);
    else if (DONE.equals(a)) { notifyDone(c); refresh(c); }
    else super.onReceive(c, i);
  }

  private void notifyDone(Context c) {
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) {
      nm.createNotificationChannel(new NotificationChannel("mmm_timer", "Timer", NotificationManager.IMPORTANCE_HIGH));
      b = new Notification.Builder(c, "mmm_timer");
    } else b = new Notification.Builder(c).setDefaults(Notification.DEFAULT_ALL);
    PendingIntent open = PendingIntent.getActivity(c, 45, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    nm.notify(4001, b.setSmallIcon(R.drawable.ic_stat_mmm).setContentTitle("Time's up!").setContentText("Your MMM timer finished.").setContentIntent(open).setAutoCancel(true).build());
  }
}
