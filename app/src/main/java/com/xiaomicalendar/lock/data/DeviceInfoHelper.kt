package com.xiaomicalendar.lock.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class HourlyWeatherItem(
    val hourLabel: String,
    val tempC: Int,
    val code: Int
)

data class SunTimesInfo(
    val sunriseMin: Int,
    val sunsetMin: Int,
    val noonMin: Int,
    val goldenMin: Int
) {
    val sunriseStr: String get() = minsToHHMM(sunriseMin)
    val sunsetStr: String get() = minsToHHMM(sunsetMin)
    val noonStr: String get() = minsToHHMM(noonMin)
    val goldenStr: String get() = minsToHHMM(goldenMin)

    fun dayDurationText(): String {
        val total = (sunsetMin - sunriseMin).coerceAtLeast(1)
        return "${total / 60}g ${total % 60}p nắng"
    }

    private fun minsToHHMM(total: Int): String {
        val m = ((total % 1440) + 1440) % 1440
        return String.format("%02d:%02d", m / 60, m % 60)
    }
}

data class WeatherSnapshot(
    val tempC: Int = 29,
    val feelsLikeC: Int = 32,
    val highC: Int = 32,
    val lowC: Int = 24,
    val humidity: Int = 68,
    val windKmh: Int = 11,
    val uvIndex: Double = 7.4,
    val code: Int = 2,
    val isDay: Boolean = true,
    val label: String = "Nắng nhẹ",
    val locationName: String = "TP. Hồ Chí Minh",
    val isLive: Boolean = false,
    val hourly: List<HourlyWeatherItem> = emptyList(),
    val sunTimes: SunTimesInfo = SunTimesInfo(373, 1058, 715, 1018)
)

data class BatterySnapshot(
    val level: Int = 88,
    val isCharging: Boolean = false,
    val tempC: Double = 32.0,
    val voltageV: Double = 4.15
)

data class CityOption(
    val key: String,
    val label: String,
    val lat: Double,
    val lon: Double
)

object DeviceInfoHelper {

    val CITIES = listOf(
        CityOption("hcm", "TP.HCM", 10.8231, 106.6297),
        CityOption("hn", "Hà Nội", 21.0285, 105.8542),
        CityOption("dn", "Đà Nẵng", 16.0544, 108.2022)
    )

    fun cityForKey(key: String): CityOption =
        CITIES.firstOrNull { it.key == key } ?: CITIES.first()

    fun getBatterySnapshot(context: Context): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return batteryFromIntent(intent)
    }

    fun batteryFromIntent(intent: Intent?): BatterySnapshot {
        if (intent == null) return BatterySnapshot()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(1, 100) else 88
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320)
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4150)
        return BatterySnapshot(
            level = pct,
            isCharging = charging,
            tempC = (tempTenths / 10.0),
            voltageV = (voltageMv / 1000.0)
        )
    }

    fun getLastKnownCoordinates(context: Context, fallbackKey: String): Triple<Double, Double, String> {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm && fallbackKey == "gps") {
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (loc != null) {
                    return Triple(loc.latitude, loc.longitude, "Vị trí GPS")
                }
            } catch (_: SecurityException) {
                // Fall back to city
            }
        }
        val city = cityForKey(fallbackKey)
        return Triple(city.lat, city.lon, city.label)
    }

    fun computeNoaaSunTimes(
        lat: Double,
        lon: Double,
        date: LocalDate = LocalDate.now(),
        tzOffsetHours: Double = 7.0
    ): SunTimesInfo {
        val gamma = 2.0 * PI / 365.0 * (date.dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)
        val latRad = Math.toRadians(lat)
        val zenithRad = Math.toRadians(90.833)
        val cosHa = ((cos(zenithRad) / (cos(latRad) * cos(decl))) - tan(latRad) * tan(decl))
            .coerceIn(-1.0, 1.0)
        val haDeg = Math.toDegrees(acos(cosHa))
        val noonMin = (720.0 - 4.0 * lon - eqTime + tzOffsetHours * 60.0).roundToInt()
        val sunriseMin = (noonMin - haDeg * 4.0).roundToInt()
        val sunsetMin = (noonMin + haDeg * 4.0).roundToInt()
        return SunTimesInfo(
            sunriseMin = sunriseMin,
            sunsetMin = sunsetMin,
            noonMin = noonMin,
            goldenMin = sunsetMin - 40
        )
    }

    suspend fun fetchVietnamWeather(
        lat: Double = 10.8231,
        lon: Double = 106.6297,
        locationName: String = "TP.HCM"
    ): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val noaaSun = computeNoaaSunTimes(lat, lon)
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day" +
                    "&hourly=temperature_2m,weather_code" +
                    "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
                    "&timezone=Asia%2FHo_Chi_Minh&forecast_days=1"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val cur = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            val hourlyJson = json.optJSONObject("hourly")

            val temp = cur.getDouble("temperature_2m").roundToInt()
            val feels = cur.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
            val humidity = cur.optDouble("relative_humidity_2m", 68.0).roundToInt()
            val wind = cur.optDouble("wind_speed_10m", 10.0).roundToInt()
            val code = cur.getInt("weather_code")
            val isDay = cur.optInt("is_day", 1) == 1
            val high = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt()
            val low = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt()
            val uv = daily.optJSONArray("uv_index_max")?.optDouble(0, 6.0) ?: 6.0

            val srMin = parseIsoMins(daily.optJSONArray("sunrise")?.optString(0)) ?: noaaSun.sunriseMin
            val ssMin = parseIsoMins(daily.optJSONArray("sunset")?.optString(0)) ?: noaaSun.sunsetMin
            val sun = SunTimesInfo(
                sunriseMin = srMin,
                sunsetMin = ssMin,
                noonMin = (srMin + ssMin) / 2,
                goldenMin = ssMin - 40
            )

            val nowHour = LocalTime.now().hour
            val nextHours = mutableListOf<HourlyWeatherItem>()
            if (hourlyJson != null) {
                val times = hourlyJson.getJSONArray("time")
                val temps = hourlyJson.getJSONArray("temperature_2m")
                val codes = hourlyJson.getJSONArray("weather_code")
                for (i in 0 until times.length()) {
                    if (nextHours.size >= 6) break
                    val hh = times.getString(i).substringAfter("T").substringBefore(":").toIntOrNull() ?: continue
                    if (hh >= nowHour) {
                        nextHours.add(
                            HourlyWeatherItem(
                                hourLabel = String.format("%02d:00", hh),
                                tempC = temps.getDouble(i).roundToInt(),
                                code = codes.getInt(i)
                            )
                        )
                    }
                }
            }

            WeatherSnapshot(
                tempC = temp,
                feelsLikeC = feels,
                highC = high,
                lowC = low,
                humidity = humidity,
                windKmh = wind,
                uvIndex = uv,
                code = code,
                isDay = isDay,
                label = wmoCodeToVietnamese(code, isDay),
                locationName = locationName,
                isLive = true,
                hourly = nextHours,
                sunTimes = sun
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseIsoMins(iso: String?): Int? {
        if (iso.isNullOrBlank() || !iso.contains("T")) return null
        val hm = iso.substringAfter("T").split(":")
        val h = hm.getOrNull(0)?.toIntOrNull() ?: return null
        val m = hm.getOrNull(1)?.toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun wmoCodeToVietnamese(code: Int, isDay: Boolean = true): String = when (code) {
        0 -> if (isDay) "Trời quang" else "Đêm quang"
        1 -> if (isDay) "Nắng nhẹ" else "Ít mây"
        2 -> "Có mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Mưa rào"
        95, 96, 99 -> "Dông sét"
        else -> "Nắng nhẹ"
    }
}
