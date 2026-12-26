package com.casipong.worshiphim.music.feature.recap

import android.content.Context
import android.content.SharedPreferences
import com.casipong.worshiphim.music.AppContainer
import com.casipong.worshiphim.music.core.audio.currentDayKey
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackDeviceBackup
import com.casipong.worshiphim.music.core.data.local.DailyPlaybackEntity
import com.casipong.worshiphim.music.core.data.local.WorshipRecapDeviceBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed interface StartupRecapResult {
    data class Daily(val model: YesterdayRecapUiModel) : StartupRecapResult
    data class Weekly(val model: WeeklyRecapUiModel) : StartupRecapResult
    data class Monthly(val model: MonthlyRecapUiModel) : StartupRecapResult
    data class Yearly(val model: YearlyRecapUiModel) : StartupRecapResult
}

internal object StartupRecapLoader {
    private const val PREFS_NAME = "worshiphim_preferences"
    private const val KEY_INSTALL_EPOCH_MS = "worship_stats_install_epoch_ms"
    private const val KEY_LAST_MILESTONE_DAY = "worship_last_milestone_recap_day_key"
    private const val VALID_MIN_EPOCH_MS = 1_577_836_800_000L // 2020-01-01T00:00:00Z

    suspend fun load(context: Context, container: AppContainer): StartupRecapResult? =
        withContext(Dispatchers.IO) {
            val settings = runCatching { container.settingsRepository.settingsFlow.first() }.getOrNull()
                ?: return@withContext null

            val dailyDao = container.database.dailyPlaybackDao()
            var allDaily = runCatching { dailyDao.getAll() }.getOrDefault(emptyList())
            if (allDaily.isEmpty()) {
                runCatching {
                    DailyPlaybackDeviceBackup.restoreIfEmpty(context, dailyDao, settings.downloadDirectoryUri)
                    WorshipRecapDeviceBackup.restoreIfEmpty(
                        context,
                        container.database.playbackHistoryDao(),
                        settings.downloadDirectoryUri
                    )
                }
                allDaily = runCatching { dailyDao.getAll() }.getOrDefault(emptyList())
            }

            val today = Calendar.getInstance()
            val todayKey = currentDayKey(today)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadyShowedMilestoneToday = prefs.getString(KEY_LAST_MILESTONE_DAY, "") == todayKey

            val isJanuary = today.get(Calendar.MONTH) == Calendar.JANUARY
            val currentYear = today.get(Calendar.YEAR)
            val previousYear = currentYear - 1
            val previousMonth = (today.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }
            val previousMonthMilestone =
                previousMonth.get(Calendar.YEAR) * 100 + (previousMonth.get(Calendar.MONTH) + 1)

            // 1. January (Jan 1 or first open on any day in January) -> Yearly Recap instead of Monthly Recap.
            if (isJanuary) {
                if (!alreadyShowedMilestoneToday && settings.lastYearlyRecapYear < previousYear) {
                    val yearly = YearlyRecapLoader.buildYearlyModel(container, previousYear, currentYear)
                    if (yearly != null) {
                        container.settingsRepository.setLastYearlyRecapYear(previousYear)
                        container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
                        container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                        prefs.edit().putString(KEY_LAST_MILESTONE_DAY, todayKey).apply()
                        return@withContext StartupRecapResult.Yearly(yearly)
                    }
                    if (allDaily.isNotEmpty()) {
                        container.settingsRepository.setLastYearlyRecapYear(previousYear)
                        container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
                    }
                } else if (allDaily.isNotEmpty() && settings.lastMonthlyRecapMilestone < previousMonthMilestone) {
                    container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
                }
            } else {
                if (allDaily.isNotEmpty() && settings.lastYearlyRecapYear < previousYear) {
                    container.settingsRepository.setLastYearlyRecapYear(previousYear)
                }
                // 2. Feb–Dec (1st day of the month or whenever the user first opens in that month) -> Monthly Recap.
                if (!alreadyShowedMilestoneToday && settings.lastMonthlyRecapMilestone < previousMonthMilestone) {
                    val monthly = MonthlyRecapLoader.buildMonthlyModel(container, previousMonth)
                    if (monthly != null) {
                        container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
                        container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                        prefs.edit().putString(KEY_LAST_MILESTONE_DAY, todayKey).apply()
                        return@withContext StartupRecapResult.Monthly(monthly)
                    }
                    if (allDaily.isNotEmpty()) {
                        container.settingsRepository.setLastMonthlyRecapMilestone(previousMonthMilestone)
                    }
                }
            }

            // 3. Every 7 days from the user's earliest listening/install day -> Weekly Recap.
            val anchorCal = resolveStartAnchor(context, container, prefs, allDaily, today)
            val daysSinceStart = calendarDaysBetween(anchorCal, today)
            val milestoneWeek = daysSinceStart / 7
            if (!alreadyShowedMilestoneToday && milestoneWeek >= 1 && milestoneWeek > settings.lastWeeklyRecapMilestone) {
                val weekly = WeeklyRecapLoader.buildWeeklyModel(container, milestoneWeek, allDaily)
                if (weekly != null) {
                    container.settingsRepository.setLastWeeklyRecapMilestone(milestoneWeek)
                    container.settingsRepository.setLastDailyRecapDayKey(todayKey)
                    prefs.edit().putString(KEY_LAST_MILESTONE_DAY, todayKey).apply()
                    return@withContext StartupRecapResult.Weekly(weekly)
                }
            }

            // 4. Otherwise -> Daily (Yesterday) Recap once per day.
            if (alreadyShowedMilestoneToday) return@withContext null
            YesterdayRecapLoader.loadIfReady(container)?.let { StartupRecapResult.Daily(it) }
        }

    private suspend fun resolveStartAnchor(
        context: Context,
        container: AppContainer,
        prefs: SharedPreferences,
        allDaily: List<DailyPlaybackEntity>,
        today: Calendar
    ): Calendar {
        val storedEpoch = prefs.getLong(KEY_INSTALL_EPOCH_MS, 0L).takeIf { it > VALID_MIN_EPOCH_MS }
        val packageInstallEpoch = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        }.getOrNull()?.takeIf { it > VALID_MIN_EPOCH_MS }

        val earliestDayKeyEpoch = allDaily.minOfOrNull { it.dayKey }?.let { key ->
            runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(key)?.time
            }.getOrNull()
        }?.takeIf { it > VALID_MIN_EPOCH_MS }

        val earliestDailyPlayedEpoch = allDaily
            .mapNotNull { it.lastPlayedAt.takeIf { ts -> ts > VALID_MIN_EPOCH_MS } }
            .minOrNull()

        val earliestHistoryEpoch = runCatching {
            container.database.playbackHistoryDao().getAllHistory()
        }.getOrDefault(emptyList())
            .mapNotNull { it.lastPlayedAt.takeIf { ts -> ts > VALID_MIN_EPOCH_MS } }
            .minOrNull()

        val resolvedEpoch = listOfNotNull(
            storedEpoch,
            packageInstallEpoch,
            earliestDayKeyEpoch,
            earliestDailyPlayedEpoch,
            earliestHistoryEpoch
        ).minOrNull() ?: today.timeInMillis

        if (storedEpoch == null || resolvedEpoch < storedEpoch) {
            prefs.edit().putLong(KEY_INSTALL_EPOCH_MS, resolvedEpoch).apply()
        }
        return Calendar.getInstance().apply { timeInMillis = resolvedEpoch }
    }

    private fun calendarDaysBetween(start: Calendar, end: Calendar): Int {
        val utc = TimeZone.getTimeZone("UTC")
        val startUtc = Calendar.getInstance(utc).apply {
            clear()
            set(start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH))
        }
        val endUtc = Calendar.getInstance(utc).apply {
            clear()
            set(end.get(Calendar.YEAR), end.get(Calendar.MONTH), end.get(Calendar.DAY_OF_MONTH))
        }
        return TimeUnit.MILLISECONDS.toDays(endUtc.timeInMillis - startUtc.timeInMillis)
            .toInt()
            .coerceAtLeast(0)
    }
}
