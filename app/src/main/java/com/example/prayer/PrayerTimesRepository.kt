package com.example.prayer

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class PrayerTimesRepository(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
    val adhanPlayer = AdhanPlayer(context)

    private val scope = CoroutineScope(Dispatchers.IO)

    private val _selectedCityFlow = MutableStateFlow(loadSelectedCity())
    val selectedCityFlow: StateFlow<CityPreset> = _selectedCityFlow.asStateFlow()

    private val _selectedMethodFlow = MutableStateFlow(loadMethod())
    val selectedMethodFlow: StateFlow<CalculationMethod> = _selectedMethodFlow.asStateFlow()

    private val _selectedMuezzinFlow = MutableStateFlow(loadMuezzin())
    val selectedMuezzinFlow: StateFlow<AdhanMuezzin> = _selectedMuezzinFlow.asStateFlow()

    private val _customMuezzinFlow = MutableStateFlow(loadCustomMuezzin())
    val customMuezzinFlow: StateFlow<CustomMuezzin> = _customMuezzinFlow.asStateFlow()

    val adhanSettingsFlow: StateFlow<AdhanAdvancedSettings> = AdhanSettingsStore.observe(context)

    private val _scheduleFlow = MutableStateFlow(buildScheduleNow())
    val scheduleFlow: StateFlow<PrayerSchedule> = _scheduleFlow.asStateFlow()

    init {
        // Live ticker updating countdown every 1 second
        scope.launch {
            while (isActive) {
                _scheduleFlow.value = buildScheduleNow()
                delay(1000L)
            }
        }

        // Schedule alarms & prefetch default Muezzin offline cache on launch
        scope.launch {
            PrayerAlarmScheduler.rescheduleAll(context)
            PrayerBarBootAndKeepAliveReceiver.scheduleKeepAlive(context)
            AdhanAudioCacheManager.prefetchDefaultsIfNeeded(context)
        }
    }

    private fun loadSelectedCity(): CityPreset {
        val name = prefs.getString("city_name", PresetCities.defaultCity.nameArabic) ?: PresetCities.defaultCity.nameArabic
        val country = prefs.getString("city_country", PresetCities.defaultCity.countryArabic) ?: PresetCities.defaultCity.countryArabic
        val lat = prefs.getFloat("city_lat", PresetCities.defaultCity.latitude.toFloat()).toDouble()
        val lng = prefs.getFloat("city_lng", PresetCities.defaultCity.longitude.toFloat()).toDouble()
        val methodName = prefs.getString("calc_method", PresetCities.defaultCity.defaultMethod.name) ?: PresetCities.defaultCity.defaultMethod.name
        val method = try { CalculationMethod.valueOf(methodName) } catch (_: Exception) { PresetCities.defaultCity.defaultMethod }
        val timeZoneId = prefs.getString("city_tz", PresetCities.defaultCity.timeZoneId) ?: PresetCities.defaultCity.timeZoneId
        val isAutoGps = prefs.getBoolean("city_is_auto_gps", false)

        return CityPreset(name, country, lat, lng, method, timeZoneId, isAutoGps)
    }

    private fun loadMethod(): CalculationMethod {
        val methodName = prefs.getString("calc_method", CalculationMethod.EGYPTIAN.name) ?: CalculationMethod.EGYPTIAN.name
        return try { CalculationMethod.valueOf(methodName) } catch (_: Exception) { CalculationMethod.EGYPTIAN }
    }

    private fun loadMuezzin(): AdhanMuezzin {
        val muezzinId = prefs.getString("selected_muezzin", AdhanMuezzin.NASSER_AL_QATAMI.name)
            ?: AdhanMuezzin.NASSER_AL_QATAMI.name
        return try { AdhanMuezzin.valueOf(muezzinId) } catch (_: Exception) { AdhanMuezzin.NASSER_AL_QATAMI }
    }

    private fun loadCustomMuezzin(): CustomMuezzin {
        val enabled = prefs.getBoolean("custom_muezzin_active", false)
        val path = prefs.getString("custom_muezzin_path", "") ?: ""
        val name = prefs.getString("custom_muezzin_name", "أذان مخصص من الهاتف") ?: "أذان مخصص من الهاتف"
        return CustomMuezzin(isEnabled = enabled && path.isNotEmpty(), name = name, filePath = path)
    }

    fun setCity(city: CityPreset) {
        _selectedCityFlow.value = city
        _selectedMethodFlow.value = city.defaultMethod
        prefs.edit()
            .putString("city_name", city.nameArabic)
            .putString("city_country", city.countryArabic)
            .putFloat("city_lat", city.latitude.toFloat())
            .putFloat("city_lng", city.longitude.toFloat())
            .putString("calc_method", city.defaultMethod.name)
            .putString("city_tz", city.timeZoneId)
            .putBoolean("city_is_auto_gps", city.isAutoGps)
            .apply()

        refreshAfterSettingChange()
    }

    fun setCoordinates(cityName: String, countryName: String, latitude: Double, longitude: Double) {
        val customCity = CityPreset(
            nameArabic = cityName,
            countryArabic = countryName,
            latitude = latitude,
            longitude = longitude,
            defaultMethod = _selectedMethodFlow.value,
            timeZoneId = TimeZone.getDefault().id,
            isAutoGps = false
        )
        setCity(customCity)
    }

    fun setAutoGpsLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        countryName: String,
        timeZoneId: String,
        calculationMethod: CalculationMethod? = null
    ) {
        val method = calculationMethod ?: _selectedMethodFlow.value
        val autoCity = CityPreset(
            nameArabic = cityName,
            countryArabic = countryName,
            latitude = latitude,
            longitude = longitude,
            defaultMethod = method,
            timeZoneId = timeZoneId,
            isAutoGps = true
        )
        setCity(autoCity)
    }

    fun setCalculationMethod(method: CalculationMethod) {
        _selectedMethodFlow.value = method
        prefs.edit().putString("calc_method", method.name).apply()
        refreshAfterSettingChange()
    }

    fun setSelectedMuezzin(muezzin: AdhanMuezzin) {
        _selectedMuezzinFlow.value = muezzin
        prefs.edit()
            .putString("selected_muezzin", muezzin.name)
            .putBoolean("custom_muezzin_active", false)
            .apply()
        _customMuezzinFlow.value = _customMuezzinFlow.value.copy(isEnabled = false)
        AdhanAudioCacheManager.prefetchAsync(context, muezzin)
    }

    fun setCustomMuezzinFromUri(uri: android.net.Uri, displayName: String): Boolean {
        try {
            val destination = java.io.File(context.filesDir, "custom_user_adhan.mp3")
            context.contentResolver.openInputStream(uri)?.use { input ->
                java.io.FileOutputStream(destination).use { output ->
                    input.copyTo(output)
                }
            }
            if (destination.exists() && destination.length() > 0) {
                prefs.edit()
                    .putBoolean("custom_muezzin_active", true)
                    .putString("custom_muezzin_path", destination.absolutePath)
                    .putString("custom_muezzin_name", displayName)
                    .apply()
                _customMuezzinFlow.value = CustomMuezzin(
                    isEnabled = true,
                    name = displayName,
                    filePath = destination.absolutePath
                )
                return true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    fun useCustomMuezzin(active: Boolean) {
        val current = _customMuezzinFlow.value
        if (current.filePath.isNotEmpty()) {
            prefs.edit().putBoolean("custom_muezzin_active", active).apply()
            _customMuezzinFlow.value = current.copy(isEnabled = active)
        }
    }

    fun clearCustomMuezzin() {
        prefs.edit()
            .putBoolean("custom_muezzin_active", false)
            .remove("custom_muezzin_path")
            .remove("custom_muezzin_name")
            .apply()
        _customMuezzinFlow.value = CustomMuezzin(isEnabled = false, name = "أذان مخصص من الهاتف", filePath = "")
    }

    fun getAlertMode(prayer: PrayerType): AdhanAlertMode {
        return AdhanSettingsStore.getCurrent(context).configFor(prayer).alertMode
    }

    fun cycleAlertMode(prayer: PrayerType): AdhanAlertMode {
        val current = getAlertMode(prayer)
        val allModes = AdhanAlertMode.values()
        val next = allModes[(allModes.indexOf(current) + 1) % allModes.size]
        setPrayerAlertMode(prayer, next)
        return next
    }

    fun setPrayerAlertEnabled(prayer: PrayerType, enabled: Boolean) {
        val nextMode = if (enabled) {
            if (prayer.hasAdhan) AdhanAlertMode.FULL_ADHAN else AdhanAlertMode.NOTIFICATION_ONLY
        } else {
            AdhanAlertMode.MUTED
        }
        setPrayerAlertMode(prayer, nextMode)
    }

    fun setPrayerAlertMode(prayer: PrayerType, mode: AdhanAlertMode) {
        AdhanSettingsStore.update(context) { current ->
            val updatedMap = current.perPrayer.toMutableMap()
            val prevCfg = current.configFor(prayer)
            updatedMap[prayer] = prevCfg.copy(alertMode = mode)
            current.copy(perPrayer = updatedMap)
        }
        refreshAfterSettingChange()
    }

    fun setPrayerManualOffset(prayer: PrayerType, offsetMinutes: Int) {
        val clamped = offsetMinutes.coerceIn(-60, 60)
        AdhanSettingsStore.update(context) { current ->
            val updatedMap = current.perPrayer.toMutableMap()
            val prevCfg = current.configFor(prayer)
            updatedMap[prayer] = prevCfg.copy(manualOffsetMinutes = clamped)
            current.copy(perPrayer = updatedMap)
        }
        refreshAfterSettingChange()
    }

    fun setPrayerPreAdhanMinutes(prayer: PrayerType, minutes: Int) {
        val clamped = minutes.coerceIn(0, 60)
        AdhanSettingsStore.update(context) { current ->
            val updatedMap = current.perPrayer.toMutableMap()
            val prevCfg = current.configFor(prayer)
            updatedMap[prayer] = prevCfg.copy(preAdhanMinutes = clamped)
            current.copy(perPrayer = updatedMap)
        }
        refreshAfterSettingChange()
    }

    fun applyPreAdhanToAllPrayers(minutes: Int) {
        val clamped = minutes.coerceIn(0, 60)
        AdhanSettingsStore.update(context) { current ->
            val updatedMap = current.perPrayer.toMutableMap()
            AdhanSettingsStore.configurablePrayers.forEach { p ->
                updatedMap[p] = current.configFor(p).copy(preAdhanMinutes = clamped)
            }
            current.copy(perPrayer = updatedMap)
        }
        refreshAfterSettingChange()
    }

    fun updateAdhanSettings(transform: (AdhanAdvancedSettings) -> AdhanAdvancedSettings) {
        AdhanSettingsStore.update(context, transform)
        refreshAfterSettingChange()
    }

    private fun refreshAfterSettingChange() {
        _scheduleFlow.value = buildScheduleNow()
        PrayerAlarmScheduler.rescheduleAll(context)
        try { com.example.widget.PrayerTimesWidgetProvider.updateAllWidgets(context) } catch (_: Exception) {}
    }

    fun buildScheduleNow(): PrayerSchedule {
        return computeSchedule(
            context = context,
            city = _selectedCityFlow.value,
            method = _selectedMethodFlow.value,
            settings = AdhanSettingsStore.getCurrent(context)
        )
    }

    companion object {
        private data class BaselineKey(
            val year: Int,
            val dayOfYear: Int,
            val latitude: Double,
            val longitude: Double,
            val method: CalculationMethod,
            val timeZoneId: String,
            val imsakOffsetMinutes: Int,
            val perPrayerSignature: String
        )

        private data class CachedDayBaseline(
            val key: BaselineKey,
            val dateGregorianFormatted: String,
            val dateHijriFormatted: String,
            val todayRaw: Map<PrayerType, PrayerRawTime>,
            val tomorrowRaw: Map<PrayerType, PrayerRawTime>,
            val todayItemsBase: List<PrayerTimeItem>,
            val timeline: List<Pair<PrayerType, Long>>,
            val imsakRaw: PrayerRawTime?
        )

        @Volatile
        private var cachedBaseline: CachedDayBaseline? = null
        private val cacheLock = Any()

        fun buildScheduleStandalone(context: Context): PrayerSchedule {
            val prefs = context.getSharedPreferences("prayer_prefs", Context.MODE_PRIVATE)
            val name = prefs.getString("city_name", PresetCities.defaultCity.nameArabic) ?: PresetCities.defaultCity.nameArabic
            val country = prefs.getString("city_country", PresetCities.defaultCity.countryArabic) ?: PresetCities.defaultCity.countryArabic
            val lat = prefs.getFloat("city_lat", PresetCities.defaultCity.latitude.toFloat()).toDouble()
            val lng = prefs.getFloat("city_lng", PresetCities.defaultCity.longitude.toFloat()).toDouble()
            val methodName = prefs.getString("calc_method", PresetCities.defaultCity.defaultMethod.name) ?: PresetCities.defaultCity.defaultMethod.name
            val method = try { CalculationMethod.valueOf(methodName) } catch (_: Exception) { PresetCities.defaultCity.defaultMethod }
            val tzId = prefs.getString("city_tz", PresetCities.defaultCity.timeZoneId) ?: PresetCities.defaultCity.timeZoneId
            val isAutoGps = prefs.getBoolean("city_is_auto_gps", false)
            val city = CityPreset(name, country, lat, lng, method, tzId, isAutoGps)
            val settings = AdhanSettingsStore.load(context)
            return computeSchedule(context, city, method, settings)
        }

        private fun computeSchedule(
            context: Context,
            city: CityPreset,
            method: CalculationMethod,
            settings: AdhanAdvancedSettings
        ): PrayerSchedule {
            val tz = try {
                TimeZone.getTimeZone(city.timeZoneId)
            } catch (_: Exception) {
                TimeZone.getDefault()
            }
            val nowCal = Calendar.getInstance(tz)
            val nowMillis = System.currentTimeMillis()
            val imsakOffset = settings.imsakOffsetMinutes.coerceIn(5, 45)
            val perPrayerSig = AdhanSettingsStore.configurablePrayers.joinToString("|") { p ->
                val cfg = settings.configFor(p)
                "${p.name}:${cfg.manualOffsetMinutes}:${cfg.alertMode.name}"
            }

            val key = BaselineKey(
                year = nowCal.get(Calendar.YEAR),
                dayOfYear = nowCal.get(Calendar.DAY_OF_YEAR),
                latitude = city.latitude,
                longitude = city.longitude,
                method = method,
                timeZoneId = tz.id,
                imsakOffsetMinutes = imsakOffset,
                perPrayerSignature = perPrayerSig
            )

            val baseline = synchronized(cacheLock) {
                val existing = cachedBaseline
                if (existing != null && existing.key == key) {
                    existing
                } else {
                    fun adjustDay(rawMap: Map<PrayerType, PrayerRawTime>): Map<PrayerType, PrayerRawTime> {
                        return rawMap.mapValues { (type, raw) ->
                            val offsetType = if (type == PrayerType.SUNSET) PrayerType.MAGHRIB else type
                            val offsetMin = settings.configFor(offsetType).manualOffsetMinutes
                            PrayerTimesCalculator.applyManualOffset(raw, offsetMin, tz)
                        }
                    }

                    val todayRaw = adjustDay(PrayerTimesCalculator.calculate(city.latitude, city.longitude, nowCal, method))
                    val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                    val tomorrowRaw = adjustDay(PrayerTimesCalculator.calculate(city.latitude, city.longitude, tomorrowCal, method))
                    val yesterdayCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                    val yesterdayRaw = adjustDay(PrayerTimesCalculator.calculate(city.latitude, city.longitude, yesterdayCal, method))

                    val orderedTypes = listOf(
                        PrayerType.FAJR,
                        PrayerType.SUNRISE,
                        PrayerType.DHUHR,
                        PrayerType.ASR,
                        PrayerType.SUNSET,
                        PrayerType.MAGHRIB,
                        PrayerType.ISHA
                    )

                    val todayItemsBase = orderedTypes.map { type ->
                        val raw = todayRaw[type] ?: PrayerRawTime(0, 0, "--:--", "--:--", "", "--:--", 0L)
                        PrayerTimeItem(
                            type = type,
                            timeFormatted12h = raw.formatted12h,
                            timeFormattedLong = raw.formatted12hLong,
                            periodArabic = raw.periodArabic,
                            time24h = raw.formatted24h,
                            timestampMillis = raw.timestampMillis,
                            alertMode = settings.configFor(type).alertMode
                        )
                    }

                    val countdownTypes = listOf(
                        PrayerType.FAJR,
                        PrayerType.SUNRISE,
                        PrayerType.DHUHR,
                        PrayerType.ASR,
                        PrayerType.MAGHRIB,
                        PrayerType.ISHA
                    )

                    val timeline = mutableListOf<Pair<PrayerType, Long>>()
                    countdownTypes.forEach { t -> yesterdayRaw[t]?.let { timeline.add(Pair(t, it.timestampMillis)) } }
                    countdownTypes.forEach { t -> todayRaw[t]?.let { timeline.add(Pair(t, it.timestampMillis)) } }
                    countdownTypes.forEach { t -> tomorrowRaw[t]?.let { timeline.add(Pair(t, it.timestampMillis)) } }
                    timeline.sortBy { it.second }

                    val todayFajr = todayRaw[PrayerType.FAJR]
                    val imsakRaw = todayFajr?.let {
                        PrayerTimesCalculator.applyManualOffset(it, -imsakOffset, tz)
                    }

                    CachedDayBaseline(
                        key = key,
                        dateGregorianFormatted = PrayerTimesCalculator.formatGregorianDateArabic(nowCal),
                        dateHijriFormatted = PrayerTimesCalculator.formatHijriDateArabic(nowCal),
                        todayRaw = todayRaw,
                        tomorrowRaw = tomorrowRaw,
                        todayItemsBase = todayItemsBase,
                        timeline = timeline,
                        imsakRaw = imsakRaw
                    ).also { cachedBaseline = it }
                }
            }

            val countdownPrayerTypes = listOf(
                PrayerType.FAJR,
                PrayerType.SUNRISE,
                PrayerType.DHUHR,
                PrayerType.ASR,
                PrayerType.MAGHRIB,
                PrayerType.ISHA
            )

            var prevPrayerTimestamp = nowMillis - 3600000L
            var nextPrayerItem: PrayerTimeItem? = null
            var nextPrayerTimestamp = nowMillis + 3600000L

            val timeline = baseline.timeline
            for (i in timeline.indices) {
                val (type, time) = timeline[i]
                if (time > nowMillis) {
                    nextPrayerTimestamp = time
                    if (i > 0) {
                        prevPrayerTimestamp = timeline[i - 1].second
                    }
                    val rawForNext = if (time == baseline.todayRaw[type]?.timestampMillis) {
                        baseline.todayRaw[type]
                    } else {
                        baseline.tomorrowRaw[type]
                    }
                    nextPrayerItem = PrayerTimeItem(
                        type = type,
                        timeFormatted12h = rawForNext?.formatted12h ?: "",
                        timeFormattedLong = rawForNext?.formatted12hLong ?: "",
                        periodArabic = rawForNext?.periodArabic ?: "",
                        time24h = rawForNext?.formatted24h ?: "",
                        timestampMillis = time,
                        alertMode = settings.configFor(type).alertMode,
                        isNext = true
                    )
                    break
                }
            }

            val markedTodayItems = baseline.todayItemsBase.map { item ->
                val isNext = item.type == nextPrayerItem?.type && item.timestampMillis == nextPrayerItem?.timestampMillis
                val isCurrent = if (nextPrayerItem != null) {
                    val indexInOrdered = countdownPrayerTypes.indexOf(nextPrayerItem.type)
                    val prevType = if (indexInOrdered > 0) countdownPrayerTypes[indexInOrdered - 1] else countdownPrayerTypes.last()
                    item.type == prevType
                } else false

                item.copy(isNext = isNext, isCurrent = isCurrent)
            }

            val remainingMillis = (nextPrayerTimestamp - nowMillis).coerceAtLeast(0L)
            val remainingSeconds = remainingMillis / 1000L

            val hours = remainingSeconds / 3600L
            val minutes = (remainingSeconds % 3600L) / 60L
            val seconds = remainingSeconds % 60L

            val countdownFormatted = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

            val totalInterval = (nextPrayerTimestamp - prevPrayerTimestamp).coerceAtLeast(1L)
            val elapsed = (nowMillis - prevPrayerTimestamp).coerceAtLeast(0L)
            val progressFraction = (elapsed.toFloat() / totalInterval.toFloat()).coerceIn(0f, 1f)

            return PrayerSchedule(
                dateGregorianFormatted = baseline.dateGregorianFormatted,
                dateHijriFormatted = baseline.dateHijriFormatted,
                cityName = "${city.nameArabic}، ${city.countryArabic}",
                items = markedTodayItems,
                nextPrayer = nextPrayerItem,
                remainingSeconds = remainingSeconds,
                countdownFormatted = countdownFormatted,
                progressFraction = progressFraction,
                imsakTimeFormatted12h = baseline.imsakRaw?.formatted12h ?: "--:--",
                imsakTimeFormattedLong = baseline.imsakRaw?.formatted12hLong ?: "--:--",
                imsakTimestampMillis = baseline.imsakRaw?.timestampMillis ?: 0L,
                imsakOffsetMinutes = imsakOffset,
                imsakMode = settings.imsakMode
            )
        }
    }
}
