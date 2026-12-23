package com.example.data.alarm

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerName
import com.example.data.preferences.PrayerPrefs
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class IndonesianCity(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

data class PrayerScheduleItem(
    val prayer: PrayerName,
    val timeMillis: Long,
    val formattedTime: String,
    val mode: PrayerAlertMode,
    val adjustmentMinutes: Int,
    val isNext: Boolean = false
)

object PrayerTimeCalculator {
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    val indonesianCities = listOf(
        IndonesianCity("Jakarta", -6.2088, 106.8456),
        IndonesianCity("Bandung", -6.9175, 107.6191),
        IndonesianCity("Surabaya", -7.2575, 112.7521),
        IndonesianCity("Yogyakarta", -7.7956, 110.3695),
        IndonesianCity("Semarang", -6.9667, 110.4167),
        IndonesianCity("Medan", 3.5952, 98.6722),
        IndonesianCity("Palembang", -2.9761, 104.7754),
        IndonesianCity("Makassar", -5.1477, 119.4327),
        IndonesianCity("Denpasar", -8.6500, 115.2167),
        IndonesianCity("Balikpapan", -1.2379, 116.8529),
        IndonesianCity("Banjarmasin", -3.3186, 114.5944),
        IndonesianCity("Pontianak", -0.0263, 109.3425),
        IndonesianCity("Padang", -0.9471, 100.4172),
        IndonesianCity("Pekanbaru", 0.5071, 101.4478),
        IndonesianCity("Malang", -7.9666, 112.6326),
        IndonesianCity("Solo (Surakarta)", -7.5755, 110.8243),
        IndonesianCity("Bogor", -6.5971, 106.8060),
        IndonesianCity("Bekasi", -6.2383, 106.9756),
        IndonesianCity("Tangerang", -6.1783, 106.6319),
        IndonesianCity("Depok", -6.4025, 106.7942),
        IndonesianCity("Manado", 1.4748, 124.8421),
        IndonesianCity("Mataram", -8.5833, 116.1167),
        IndonesianCity("Banda Aceh", 5.5483, 95.3238),
        IndonesianCity("Ambon", -3.6954, 128.1814),
        IndonesianCity("Jayapura", -2.5916, 140.6690)
    )

    fun calculateScheduleForDate(
        prefs: PrayerPrefs,
        date: Date = Date(),
        markNextAfterMillis: Long? = System.currentTimeMillis()
    ): List<PrayerScheduleItem> {
        val coordinates = Coordinates(prefs.latitude, prefs.longitude)
        val dateComponents = DateComponents.from(date)
        val params = CalculationMethod.SINGAPORE.parameters.apply {
            // Standar Kemenag RI: Subuh 20°, Isya 18°, Mazhab Syafi'i
            fajrAngle = 20.0
            ishaAngle = 18.0
            madhab = Madhab.SHAFI
            adjustments.fajr = prefs.adjustmentFor(PrayerName.SUBUH)
            adjustments.dhuhr = prefs.adjustmentFor(PrayerName.DZUHUR)
            adjustments.asr = prefs.adjustmentFor(PrayerName.ASHAR)
            adjustments.maghrib = prefs.adjustmentFor(PrayerName.MAGHRIB)
            adjustments.isha = prefs.adjustmentFor(PrayerName.ISYA)
        }

        val prayerTimes = PrayerTimes(coordinates, dateComponents, params)
        val rawList = listOf(
            PrayerName.SUBUH to prayerTimes.fajr,
            PrayerName.DZUHUR to prayerTimes.dhuhr,
            PrayerName.ASHAR to prayerTimes.asr,
            PrayerName.MAGHRIB to prayerTimes.maghrib,
            PrayerName.ISYA to prayerTimes.isha
        )

        var nextFound = false
        return rawList.map { (prayer, timeDate) ->
            val millis = timeDate.time
            val isNext = if (!nextFound && markNextAfterMillis != null && millis > markNextAfterMillis) {
                nextFound = true
                true
            } else {
                false
            }
            PrayerScheduleItem(
                prayer = prayer,
                timeMillis = millis,
                formattedTime = timeFormat.format(timeDate),
                mode = prefs.modeFor(prayer),
                adjustmentMinutes = prefs.adjustmentFor(prayer),
                isNext = isNext
            )
        }
    }

    fun getNextUpcomingPrayer(
        prefs: PrayerPrefs,
        nowMillis: Long = System.currentTimeMillis()
    ): PrayerScheduleItem {
        val today = calculateScheduleForDate(prefs, Date(nowMillis), markNextAfterMillis = nowMillis)
        today.firstOrNull { it.isNext }?.let { return it }

        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrow = calculateScheduleForDate(prefs, tomorrowCal.time, markNextAfterMillis = nowMillis)
        return tomorrow.first().copy(isNext = true)
    }

    fun findNextTimeForPrayer(
        prefs: PrayerPrefs,
        prayer: PrayerName,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val todayItem = calculateScheduleForDate(prefs, Date(nowMillis), markNextAfterMillis = null)
            .firstOrNull { it.prayer == prayer }
        if (todayItem != null && todayItem.timeMillis > nowMillis + 15_000L) {
            return todayItem.timeMillis
        }
        val tomorrowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return calculateScheduleForDate(prefs, tomorrowCal.time, markNextAfterMillis = null)
            .first { it.prayer == prayer }.timeMillis
    }

    fun findNearestCityName(lat: Double, lng: Double): String {
        val nearest = indonesianCities.minByOrNull { city ->
            val dLat = city.latitude - lat
            val dLng = city.longitude - lng
            dLat * dLat + dLng * dLng
        }
        return if (nearest != null) {
            val dLat = nearest.latitude - lat
            val dLng = nearest.longitude - lng
            val distSq = dLat * dLat + dLng * dLng
            if (distSq < 0.25) nearest.name else "Lokasi GPS (${String.format(Locale.US, "%.2f, %.2f", lat, lng)})"
        } else {
            "Lokasi GPS"
        }
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMinutes = ((targetMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
        val hours = diffMinutes / 60L
        val minutes = diffMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "$hours jam $minutes mnt lagi"
            hours > 0 -> "$hours jam lagi"
            minutes > 0 -> "$minutes menit lagi"
            else -> "Sebentar lagi"
        }
    }
}
