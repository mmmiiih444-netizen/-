package com.example.sync

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.local.NotificationSettings
import com.example.data.local.PredictionsRepository
import com.example.data.local.SessionPreferences
import com.example.data.local.YallaKoraDatabase
import com.example.data.remote.FootballRepository
import com.example.data.remote.MatchDayOption
import com.example.domain.MatchStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LiveMatchSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null

    private lateinit var footballRepository: FootballRepository
    private lateinit var sessionPreferences: SessionPreferences
    private lateinit var predictionsRepository: PredictionsRepository
    private val eventDetector = LiveMatchEventDetector.shared

    override fun onCreate() {
        super.onCreate()
        footballRepository = FootballRepository()
        sessionPreferences = SessionPreferences(applicationContext)
        val db = YallaKoraDatabase.getInstance(applicationContext)
        predictionsRepository = PredictionsRepository(
            userDao = db.userDao(),
            predictionDao = db.predictionDao(),
            sessionPreferences = sessionPreferences
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = MatchNotificationHelper.buildSyncStatusNotification(this, 0)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            MatchNotificationHelper.FOREGROUND_STATUS_NOTIFICATION_ID,
            initialNotification,
            serviceType
        )

        startPollingLoop()
        return START_STICKY
    }

    private fun startPollingLoop() {
        if (pollingJob?.isActive == true) return
        pollingJob = serviceScope.launch {
            while (isActive) {
                try {
                    val settings: NotificationSettings = sessionPreferences.notificationSettingsFlow.first()
                    if (!settings.enabled) {
                        stopSelf()
                        break
                    }

                    footballRepository.fetchMatchesForDay(MatchDayOption.TODAY).onSuccess { groups ->
                        LiveMatchBus.publishTodayGroups(groups)

                        val allMatches = groups.flatMap { it.matches }
                        predictionsRepository.syncOutcomes(allMatches)

                        val liveCount = allMatches.count {
                            it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME
                        }
                        val updatedStatus = MatchNotificationHelper.buildSyncStatusNotification(
                            this@LiveMatchSyncService,
                            liveCount
                        )
                        if (MatchNotificationHelper.hasNotificationPermission(this@LiveMatchSyncService)) {
                            runCatching {
                                NotificationManagerCompat.from(this@LiveMatchSyncService)
                                    .notify(MatchNotificationHelper.FOREGROUND_STATUS_NOTIFICATION_ID, updatedStatus)
                            }
                        }

                        val alerts = eventDetector.processGroups(groups, settings)
                        alerts.forEach { alert ->
                            MatchNotificationHelper.postMatchEventNotification(this@LiveMatchSyncService, alert)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Transient network failure; keep polling on next interval
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    override fun onDestroy() {
        pollingJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val ACTION_STOP = "com.example.sync.ACTION_STOP"
        private const val POLL_INTERVAL_MS = 30_000L

        fun start(context: Context) {
            val intent = Intent(context, LiveMatchSyncService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LiveMatchSyncService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
