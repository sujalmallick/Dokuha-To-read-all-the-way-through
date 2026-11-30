package core.platform

import java.util.Calendar

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
