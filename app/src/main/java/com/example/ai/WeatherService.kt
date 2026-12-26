package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

data class WeatherSnapshot(
    val city: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val conditionLabel: String,
    val weatherCode: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Retrieves real-time weather using Open-Meteo (free, zero API key required).
 */
class WeatherService {

    suspend fun fetchWeatherForCity(cityQuery: String): Result<WeatherSnapshot> =
        withContext(Dispatchers.IO) {
            try {
                val query = cityQuery.trim().ifEmpty { "San Francisco" }
                val encoded = URLEncoder.encode(query, "UTF-8")
                val geoReq = Request.Builder()
                    .url("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                    .get()
                    .build()

                var lat = 0.0
                var lon = 0.0
                var resolvedName = query

                JarvisHttp.quickClient.newCall(geoReq).execute().use { res ->
                    if (!res.isSuccessful) throw IOException("Weather location lookup failed (${res.code}).")
                    val json = JSONObject(res.body?.string().orEmpty())
                    val first = json.optJSONArray("results")?.optJSONObject(0)
                        ?: throw IOException("City '$query' not found.")
                    lat = first.getDouble("latitude")
                    lon = first.getDouble("longitude")
                    val name = first.optString("name", query)
                    val country = first.optString("country_code", "")
                    resolvedName = if (country.isNotBlank()) "$name, $country" else name
                }

                val forecastUrl =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
                val wxReq = Request.Builder().url(forecastUrl).get().build()

                JarvisHttp.quickClient.newCall(wxReq).execute().use { res ->
                    if (!res.isSuccessful) throw IOException("Weather forecast failed (${res.code}).")
                    val current = JSONObject(res.body?.string().orEmpty()).getJSONObject("current")
                    val code = current.optInt("weather_code", 0)
                    Result.success(
                        WeatherSnapshot(
                            city = resolvedName,
                            temperatureC = current.optDouble("temperature_2m", 0.0),
                            feelsLikeC = current.optDouble("apparent_temperature", 0.0),
                            humidityPercent = current.optInt("relative_humidity_2m", 0),
                            windKmh = current.optDouble("wind_speed_10m", 0.0),
                            conditionLabel = mapWmoCode(code),
                            weatherCode = code
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }
}
