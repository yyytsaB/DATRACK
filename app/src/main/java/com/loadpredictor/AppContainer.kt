package com.loadpredictor

import android.content.Context
import com.loadpredictor.data.backup.AdvisoryService
import com.loadpredictor.data.backup.BackupService
import com.loadpredictor.data.backup.CarrierBalanceService
import com.loadpredictor.data.backup.DiaryService
import com.loadpredictor.data.diagnostics.LocalDiagnostics
import com.loadpredictor.data.local.AdvisoryPreferences
import com.loadpredictor.data.local.AlertPreferencesDataSource
import com.loadpredictor.data.local.AppDatabase
import com.loadpredictor.data.local.NotificationPreferencesDataSource
import com.loadpredictor.data.local.ThemePreferencesDataSource
import com.loadpredictor.data.notification.NotificationHelper
import com.loadpredictor.data.repository.PromoRepositoryImpl
import com.loadpredictor.data.repository.UsageRepositoryImpl
import com.loadpredictor.data.stats.MobileAppUsageSource
import com.loadpredictor.data.stats.NetworkStatsDataSource
import com.loadpredictor.data.stats.UsageAccessHelper
import com.loadpredictor.domain.repository.PromoRepository
import com.loadpredictor.domain.repository.UsageRepository
import com.loadpredictor.domain.time.DefaultTimeProvider
import com.loadpredictor.domain.time.TimeProvider
import com.loadpredictor.domain.usecase.CheckUsagePermissionUseCase
import com.loadpredictor.domain.usecase.GetActiveBurnForecastUseCase
import com.loadpredictor.domain.usecase.GetActivePromoUseCase
import com.loadpredictor.domain.usecase.GetDailyUsageBreakdownUseCase
import com.loadpredictor.domain.usecase.GetUsagePatternInsightUseCase
import com.loadpredictor.domain.usecase.SavePromoUseCase
import com.loadpredictor.presentation.widget.AndroidWidgetPinController
import com.loadpredictor.presentation.widget.WidgetPinController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Process-wide dependency container sharing database, repository, preference,
 * service, and use-case singletons without a DI framework.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val timeProvider: TimeProvider by lazy { DefaultTimeProvider() }
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val promoRepository: PromoRepository by lazy { PromoRepositoryImpl(database.promoDao()) }
    val usageAccessHelper: UsageAccessHelper by lazy { UsageAccessHelper(appContext) }
    val networkStatsDataSource: NetworkStatsDataSource by lazy { NetworkStatsDataSource(appContext) }
    val usageRepository: UsageRepository by lazy {
        UsageRepositoryImpl(usageAccessHelper, networkStatsDataSource)
    }
    val mobileAppUsageSource: MobileAppUsageSource by lazy { MobileAppUsageSource(appContext) }

    val alertPreferencesDataSource: AlertPreferencesDataSource by lazy {
        AlertPreferencesDataSource(appContext)
    }
    val notificationPreferencesDataSource: NotificationPreferencesDataSource by lazy {
        NotificationPreferencesDataSource(appContext)
    }
    val advisoryPreferences: AdvisoryPreferences by lazy { AdvisoryPreferences(appContext) }
    val themePreferencesDataSource: ThemePreferencesDataSource by lazy {
        ThemePreferencesDataSource(appContext)
    }
    val notificationHelper: NotificationHelper by lazy { NotificationHelper(appContext) }
    val localDiagnostics: LocalDiagnostics by lazy { LocalDiagnostics(appContext) }

    val backupService: BackupService by lazy {
        BackupService(
            context = appContext,
            db = database,
            alerts = alertPreferencesDataSource,
            notifications = notificationPreferencesDataSource
        )
    }
    val carrierBalanceService: CarrierBalanceService by lazy { CarrierBalanceService(appContext) }
    val advisoryService: AdvisoryService by lazy { AdvisoryService(appContext) }
    val diaryService: DiaryService by lazy { DiaryService(appContext) }
    val widgetPinController: WidgetPinController by lazy { AndroidWidgetPinController(appContext) }

    val checkUsagePermissionUseCase: CheckUsagePermissionUseCase by lazy {
        CheckUsagePermissionUseCase(usageRepository)
    }
    val getActivePromoUseCase: GetActivePromoUseCase by lazy {
        GetActivePromoUseCase(promoRepository)
    }
    val savePromoUseCase: SavePromoUseCase by lazy {
        SavePromoUseCase(promoRepository, timeProvider)
    }
    val getDailyUsageBreakdownUseCase: GetDailyUsageBreakdownUseCase by lazy {
        GetDailyUsageBreakdownUseCase(usageRepository, timeProvider)
    }
    val getActiveBurnForecastUseCase: GetActiveBurnForecastUseCase by lazy {
        GetActiveBurnForecastUseCase(
            promoRepository = promoRepository,
            usageRepository = usageRepository,
            timeProvider = timeProvider,
            getDailyUsageBreakdownUseCase = getDailyUsageBreakdownUseCase
        )
    }
    val getUsagePatternInsightUseCase: GetUsagePatternInsightUseCase by lazy {
        GetUsagePatternInsightUseCase(timeProvider)
    }
}

fun Context.appContainer(): AppContainer =
    (applicationContext as? DatrackApplication)?.container ?: AppContainer(applicationContext)
