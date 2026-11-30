package core.platform

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSDate

private const val SECONDS_FROM_1970_TO_2001 = 978_307_200.0

actual fun currentTimeMillis(): Long =
    ((NSDate().timeIntervalSinceReferenceDate + SECONDS_FROM_1970_TO_2001) * 1000.0).toLong()

actual fun currentHourOfDay(): Int =
    NSCalendar.currentCalendar.component(NSCalendarUnitHour, fromDate = NSDate()).toInt()
