// Based on iamshen/Lift Reminder.kt (MIT), with daily goal and permission checks.
package app.tide

import android.app.*
import android.content.*
import java.time.LocalDate
import java.time.ZonedDateTime

fun Context.storage() = getSharedPreferences("lift", Context.MODE_PRIVATE)
fun Context.day(date:LocalDate = LocalDate.now()) = Day.parse(storage().getString("d:$date",null))
fun Context.plan() = Plan.parse(storage().getString("plan",null))
fun Context.notificationsOn():Boolean {
    val nm = getSystemService(NotificationManager::class.java)
    return nm.areNotificationsEnabled() && nm.getNotificationChannel("daily")?.importance != NotificationManager.IMPORTANCE_NONE
}

fun Context.schedule(minutes: Int) {
    val alarms = getSystemService(AlarmManager::class.java)
    val event = PendingIntent.getBroadcast(this, 0, Intent(this, Reminder::class.java)
        .setAction("app.tide.DAILY"), PendingIntent.FLAG_IMMUTABLE)
    alarms.cancel(event)
    if (minutes < 0) return
    val now = ZonedDateTime.now()
    val target = now.withHour(minutes / 60).withMinute(minutes % 60).withSecond(0).withNano(0)
    val next = if (target > now) target else target.plusDays(1)
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), event)
}

class Reminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val time = context.storage().getInt("time", -1)
        if (time < 0) return
        context.schedule(time)
        val nm = context.getSystemService(NotificationManager::class.java)
        if (intent.action != "app.tide.DAILY" || !context.notificationsOn() ||
            context.plan()==null || context.day()?.done==true) return
        nm.createNotificationChannel(NotificationChannel("daily","每日提醒",NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
        nm.notify(1, Notification.Builder(context,"daily").setSmallIcon(R.drawable.mark)
            .setContentTitle("潮息").setContentText("留一点时间给自己").setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build())
    }
}
