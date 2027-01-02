package com.tessera.launcher.data.bridge

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Cliente IPC reativo para conectar o Tessera Launcher ao Tessera Core.
 * Fornece snapshot em tempo real via ContentObserver e ações headless em baixa latência (< 15ms).
 */
object TesseraCoreBridgeClient {
    private const val TAG = "TesseraCoreBridgeClient"

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var appContext: Context? = null
    private var contentObserver: ContentObserver? = null
    @Volatile
    private var isObserverRegistered: Boolean = false

    private val _snapshot = MutableStateFlow<TesseraEcosystemSnapshot?>(null)
    val snapshot: StateFlow<TesseraEcosystemSnapshot?> = _snapshot.asStateFlow()

    private val _isLocalFinanceMasked = MutableStateFlow<Boolean?>(null)
    val isLocalFinanceMasked: StateFlow<Boolean?> = _isLocalFinanceMasked.asStateFlow()

    @Volatile
    var isInitialized: Boolean = false
        private set

    fun init(context: Context) {
        if (isInitialized) {
            ensureObserverRegistered(context.applicationContext)
            return
        }
        val app = context.applicationContext
        appContext = app
        isInitialized = true

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                refreshSnapshot()
            }
        }
        contentObserver = observer
        ensureObserverRegistered(app)
        refreshSnapshot()
    }

    private fun ensureObserverRegistered(ctx: Context) {
        if (isObserverRegistered) return
        val observer = contentObserver ?: return
        try {
            ctx.contentResolver.registerContentObserver(
                TesseraBridgeContract.SNAPSHOT_URI,
                true,
                observer
            )
            ctx.contentResolver.registerContentObserver(
                TesseraBridgeContract.FINANCE_PULSE_URI,
                true,
                observer
            )
            isObserverRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Não foi possível registrar ContentObserver (Core pode não estar instalado): ${e.message}")
        }
    }

    fun isCoreInstalled(): Boolean {
        val ctx = appContext ?: return false
        return try {
            val pm = ctx.packageManager
            pm.getPackageInfo(TesseraBridgeContract.CORE_PACKAGE, 0)
            true
        } catch (e: Exception) {
            try {
                val launchIntent = ctx.packageManager.getLaunchIntentForPackage(TesseraBridgeContract.CORE_PACKAGE)
                launchIntent != null
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun parseDoubleFlexible(raw: String?): Double? {
        val cleaned = raw?.trim()
            ?.replace("R$", "")
            ?.replace("\\s+".toRegex(), "")
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        val normalized = when {
            cleaned.contains(",") && cleaned.contains(".") -> {
                if (cleaned.lastIndexOf(",") > cleaned.lastIndexOf(".")) {
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    cleaned.replace(",", "")
                }
            }
            cleaned.contains(",") -> cleaned.replace(",", ".")
            else -> cleaned
        }
        return normalized.toDoubleOrNull()
    }

    private fun android.database.Cursor.readStringColumn(col: String): String? = runCatching {
        val idx = getColumnIndex(col)
        if (idx >= 0 && !isNull(idx)) getString(idx) else null
    }.getOrNull()

    private fun android.database.Cursor.readIntColumn(col: String, default: Int = 0): Int = runCatching {
        val idx = getColumnIndex(col)
        if (idx < 0 || isNull(idx)) return@runCatching default
        when (getType(idx)) {
            android.database.Cursor.FIELD_TYPE_INTEGER -> getInt(idx)
            android.database.Cursor.FIELD_TYPE_FLOAT -> getDouble(idx).toInt()
            android.database.Cursor.FIELD_TYPE_STRING -> getString(idx)?.trim()?.toIntOrNull()
                ?: parseDoubleFlexible(getString(idx))?.toInt()
                ?: default
            else -> default
        }
    }.getOrDefault(default)

    private fun android.database.Cursor.readDoubleColumn(col: String): Double? = runCatching {
        val idx = getColumnIndex(col)
        if (idx < 0 || isNull(idx)) return@runCatching null
        when (getType(idx)) {
            android.database.Cursor.FIELD_TYPE_FLOAT -> getDouble(idx)
            android.database.Cursor.FIELD_TYPE_INTEGER -> getLong(idx).toDouble()
            android.database.Cursor.FIELD_TYPE_STRING -> parseDoubleFlexible(getString(idx))
            else -> null
        }
    }.getOrNull()

    private fun android.database.Cursor.readBooleanColumn(col: String): Boolean? = runCatching {
        val idx = getColumnIndex(col)
        if (idx < 0 || isNull(idx)) return@runCatching null
        when (getType(idx)) {
            android.database.Cursor.FIELD_TYPE_INTEGER -> getInt(idx) != 0
            android.database.Cursor.FIELD_TYPE_STRING -> {
                val value = getString(idx)?.trim()?.lowercase()
                when (value) {
                    "1", "true", "yes", "sim" -> true
                    "0", "false", "no", "nao", "não" -> false
                    else -> null
                }
            }
            else -> null
        }
    }.getOrNull()

    private fun android.database.Cursor.hasAnyColumn(vararg names: String): Boolean =
        names.any { getColumnIndex(it) >= 0 }

    private fun queryFinanceFallback(ctx: Context): Triple<Double?, Double?, Boolean?> {
        return try {
            ctx.contentResolver.query(
                TesseraBridgeContract.FINANCE_PULSE_URI,
                null,
                null,
                null,
                null
            )?.use { c ->
                if (!c.moveToFirst()) return@use Triple(null, null, null)
                val bal = c.readDoubleColumn("finance_balance") ?: c.readDoubleColumn("balance")
                val vr = c.readDoubleColumn("finance_vr_balance") ?: c.readDoubleColumn("vr_balance")
                val masked = c.readBooleanColumn("is_finance_masked") ?: c.readBooleanColumn("is_masked")
                Triple(bal, vr, masked)
            } ?: Triple(null, null, null)
        } catch (e: Exception) {
            Log.w(TAG, "Fallback FINANCE_PULSE_URI falhou: ${e.message}")
            Triple(null, null, null)
        }
    }

    fun setLocalFinanceMasked(masked: Boolean) {
        _isLocalFinanceMasked.value = masked
        _snapshot.value?.let { current ->
            _snapshot.value = current.copy(isFinanceMasked = masked)
        }
    }

    fun refreshSnapshot() {
        val ctx = appContext ?: return
        scope.launch {
            if (!isCoreInstalled()) {
                _snapshot.value = null
                return@launch
            }

            ensureObserverRegistered(ctx)

            val previous = _snapshot.value
            val baseSnapshot = previous ?: TesseraEcosystemSnapshot(
                isInstalled = true,
                hasSyncedData = false,
                hasFinanceData = false,
                syncStatus = EcosystemSyncStatus.SYNCING,
                dailyVerseText = "O Senhor é o meu pastor; de nada terei falta.",
                dailyVerseRef = "Salmos 23:1 • Tessera",
                verseStreakDays = 1,
                timeClockStatus = "Aguardando sincronização",
                timeClockWorkedMinutes = 0,
                timeClockTargetMinutes = 480,
                financeBalance = 0.0,
                financeVrBalance = 0.0,
                isFinanceMasked = _isLocalFinanceMasked.value ?: false,
                marketPendingCount = 0
            )
            if (previous == null) {
                _snapshot.value = baseSnapshot
            } else if (!previous.hasSyncedData && previous.syncStatus != EcosystemSyncStatus.SYNCING) {
                _snapshot.value = previous.copy(syncStatus = EcosystemSyncStatus.SYNCING, syncError = null)
            }

            // Diagnóstico rápido do ContentProvider antes de consultar
            val providerInfo = runCatching {
                ctx.packageManager.resolveContentProvider(TesseraBridgeContract.AUTHORITY, 0)
            }.getOrNull()
            if (providerInfo == null) {
                _snapshot.value = baseSnapshot.copy(
                    isInstalled = true,
                    syncStatus = EcosystemSyncStatus.UNAVAILABLE,
                    syncError = "Ponte '${TesseraBridgeContract.AUTHORITY}' não encontrada no Core"
                )
                return@launch
            }
            if (!providerInfo.exported) {
                _snapshot.value = baseSnapshot.copy(
                    isInstalled = true,
                    syncStatus = EcosystemSyncStatus.PERMISSION_DENIED,
                    syncError = "Provider do Core não está exportado"
                )
                return@launch
            }
            val sigCheck = runCatching {
                ctx.packageManager.checkSignatures(ctx.packageName, TesseraBridgeContract.CORE_PACKAGE)
            }.getOrDefault(android.content.pm.PackageManager.SIGNATURE_MATCH)
            if (sigCheck != android.content.pm.PackageManager.SIGNATURE_MATCH) {
                _snapshot.value = baseSnapshot.copy(
                    isInstalled = true,
                    syncStatus = EcosystemSyncStatus.PERMISSION_DENIED,
                    syncError = "Assinatura diferente entre Launcher e Tessera Core"
                )
                return@launch
            }

            val completed = java.util.concurrent.atomic.AtomicBoolean(false)
            val watchdogJob = scope.launch {
                kotlinx.coroutines.delay(4_500L)
                if (!completed.get() && _snapshot.value?.syncStatus == EcosystemSyncStatus.SYNCING) {
                    _snapshot.value = baseSnapshot.copy(
                        isInstalled = true,
                        syncStatus = EcosystemSyncStatus.ERROR,
                        syncError = "Tempo esgotado aguardando o Tessera Core"
                    )
                }
            }

            try {
                val cursor = ctx.contentResolver.query(
                    TesseraBridgeContract.SNAPSHOT_URI,
                    null,
                    null,
                    null,
                    null
                )
                completed.set(true)
                watchdogJob.cancel()

                if (cursor == null) {
                    val (fbBal, fbVr, fbMasked) = queryFinanceFallback(ctx)
                    if (fbBal != null || fbVr != null) {
                        val effectiveMasked = _isLocalFinanceMasked.value ?: fbMasked ?: baseSnapshot.isFinanceMasked
                        _snapshot.value = baseSnapshot.copy(
                            isInstalled = true,
                            hasSyncedData = true,
                            hasFinanceData = true,
                            syncStatus = EcosystemSyncStatus.SYNCED,
                            syncError = null,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            financeBalance = fbBal ?: baseSnapshot.financeBalance,
                            financeVrBalance = fbVr ?: baseSnapshot.financeVrBalance,
                            isFinanceMasked = effectiveMasked
                        )
                    } else {
                        Log.w(TAG, "ContentResolver retornou cursor nulo para ${TesseraBridgeContract.SNAPSHOT_URI}. " +
                            "Verifique se o ContentProvider está ativo e com android:exported=\"true\" no Tessera Core.")
                        _snapshot.value = baseSnapshot.copy(
                            isInstalled = true,
                            syncStatus = EcosystemSyncStatus.UNAVAILABLE,
                            syncError = "Ponte do Tessera Core indisponível"
                        )
                    }
                    return@launch
                }

                cursor.use { c ->
                    if (c.moveToFirst()) {
                        val topItemsRaw = c.readStringColumn("market_top_items") ?: ""
                        val topItemsList = if (topItemsRaw.isNotBlank()) {
                            topItemsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        } else emptyList()

                        val hasFinanceCols = c.hasAnyColumn(
                            "finance_balance",
                            "finance_vr_balance",
                            "balance",
                            "vr_balance"
                        )
                        var snapBal = c.readDoubleColumn("finance_balance") ?: c.readDoubleColumn("balance")
                        var snapVr = c.readDoubleColumn("finance_vr_balance") ?: c.readDoubleColumn("vr_balance")
                        var snapMasked = c.readBooleanColumn("is_finance_masked") ?: c.readBooleanColumn("is_masked")

                        if (!hasFinanceCols || (snapBal == null && snapVr == null)) {
                            val (fbBal, fbVr, fbMasked) = queryFinanceFallback(ctx)
                            if (fbBal != null) snapBal = fbBal
                            if (fbVr != null) snapVr = fbVr
                            if (snapMasked == null && fbMasked != null) snapMasked = fbMasked
                        }

                        val hasFinance = snapBal != null || snapVr != null || hasFinanceCols
                        val effectiveMasked = _isLocalFinanceMasked.value ?: snapMasked ?: baseSnapshot.isFinanceMasked

                        val newSnapshot = TesseraEcosystemSnapshot(
                            isInstalled = true,
                            hasSyncedData = true,
                            hasFinanceData = hasFinance,
                            syncStatus = EcosystemSyncStatus.SYNCED,
                            syncError = null,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            dailyVerseText = c.readStringColumn("daily_verse_text") ?: baseSnapshot.dailyVerseText,
                            dailyVerseRef = c.readStringColumn("daily_verse_ref") ?: baseSnapshot.dailyVerseRef,
                            verseStreakDays = c.readIntColumn("verse_streak_days", baseSnapshot.verseStreakDays),
                            marketPendingCount = c.readIntColumn("market_pending_count", 0),
                            marketEstimatedTotal = c.readDoubleColumn("market_estimated_total") ?: 0.0,
                            marketTopItems = topItemsList,
                            timeClockStatus = c.readStringColumn("time_clock_status") ?: "Conectado",
                            timeClockWorkedMinutes = c.readIntColumn("time_clock_worked_minutes", 0),
                            timeClockTargetMinutes = c.readIntColumn("time_clock_target_minutes", 480),
                            timeClockNextPunchHint = c.readStringColumn("time_clock_next_punch_hint"),
                            financeBalance = snapBal ?: baseSnapshot.financeBalance,
                            financeVrBalance = snapVr ?: baseSnapshot.financeVrBalance,
                            isFinanceMasked = effectiveMasked,
                            nextMedicationName = c.readStringColumn("next_medication_name"),
                            nextMedicationTime = c.readStringColumn("next_medication_time"),
                            waterIntakeMl = c.readIntColumn("water_intake_ml", 0),
                            waterTargetMl = c.readIntColumn("water_target_ml", 2000),
                            weightKg = c.readDoubleColumn("weight_kg"),
                            transitAnomalyAlert = c.readStringColumn("transit_anomaly_alert"),
                            activeFocusName = c.readStringColumn("active_focus_name"),
                            focusRemainingSeconds = c.readIntColumn("focus_remaining_seconds", 0),
                            themeMode = c.readStringColumn("theme_mode")
                        )
                        _snapshot.value = newSnapshot
                        Log.d(TAG, "Snapshot do Tessera Core sincronizado com sucesso!")
                    } else {
                        val (fbBal, fbVr, fbMasked) = queryFinanceFallback(ctx)
                        if (fbBal != null || fbVr != null) {
                            val effectiveMasked = _isLocalFinanceMasked.value ?: fbMasked ?: baseSnapshot.isFinanceMasked
                            _snapshot.value = baseSnapshot.copy(
                                isInstalled = true,
                                hasSyncedData = true,
                                hasFinanceData = true,
                                syncStatus = EcosystemSyncStatus.SYNCED,
                                syncError = null,
                                lastSyncedAtMs = System.currentTimeMillis(),
                                financeBalance = fbBal ?: baseSnapshot.financeBalance,
                                financeVrBalance = fbVr ?: baseSnapshot.financeVrBalance,
                                isFinanceMasked = effectiveMasked
                            )
                        } else {
                            Log.w(TAG, "Cursor do ContentProvider do Tessera Core retornou sem linhas.")
                            _snapshot.value = baseSnapshot.copy(
                                isInstalled = true,
                                syncStatus = EcosystemSyncStatus.EMPTY,
                                syncError = "Abra o Tessera Core para sincronizar dados"
                            )
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.e(TAG, "Sem permissão para consultar ContentProvider do Tessera Core: ${e.message}", e)
                _snapshot.value = baseSnapshot.copy(
                    isInstalled = true,
                    syncStatus = EcosystemSyncStatus.PERMISSION_DENIED,
                    syncError = "Permissão negada (verifique assinatura do Core)"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao atualizar snapshot do Tessera Core: ${e.message}", e)
                _snapshot.value = baseSnapshot.copy(
                    isInstalled = true,
                    syncStatus = EcosystemSyncStatus.ERROR,
                    syncError = e.message?.takeIf { it.isNotBlank() } ?: "Falha ao sincronizar com o Core"
                )
            } finally {
                completed.set(true)
                watchdogJob.cancel()
            }
        }
    }

    suspend fun quickTransaction(
        amount: Double,
        type: String,
        description: String,
        category: String = "",
        account: String = "",
        dryRun: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext Result.failure(IllegalStateException("Bridge não inicializado"))
        try {
            val extras = Bundle().apply {
                putDouble(TesseraBridgeContract.EXTRA_AMOUNT, amount)
                putString(TesseraBridgeContract.EXTRA_TYPE, type)
                putString(TesseraBridgeContract.EXTRA_DESCRIPTION, description)
                putString(TesseraBridgeContract.EXTRA_CATEGORY, category)
                putString(TesseraBridgeContract.EXTRA_ACCOUNT, account)
                putBoolean(TesseraBridgeContract.EXTRA_DRY_RUN, dryRun)
            }
            val res = ctx.contentResolver.call(
                TesseraBridgeContract.BASE_CONTENT_URI,
                TesseraBridgeContract.METHOD_QUICK_TRANSACTION,
                null,
                extras
            )
            val success = res?.getBoolean(TesseraBridgeContract.EXTRA_SUCCESS, false) ?: false
            val message = res?.getString(TesseraBridgeContract.EXTRA_MESSAGE) ?: if (success) "Lançamento efetuado!" else "Falha ao registrar"
            if (success) {
                if (!dryRun) refreshSnapshot()
                Result.success(message)
            } else {
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addMarketItems(itemsRaw: String): Result<String> = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext Result.failure(IllegalStateException("Bridge não inicializado"))
        try {
            val extras = Bundle().apply {
                putString(TesseraBridgeContract.EXTRA_RAW_ITEMS, itemsRaw)
            }
            val res = ctx.contentResolver.call(
                TesseraBridgeContract.BASE_CONTENT_URI,
                TesseraBridgeContract.METHOD_ADD_MARKET_ITEMS,
                null,
                extras
            )
            val success = res?.getBoolean(TesseraBridgeContract.EXTRA_SUCCESS, false) ?: false
            val message = res?.getString(TesseraBridgeContract.EXTRA_MESSAGE) ?: if (success) "Itens adicionados!" else "Falha ao adicionar itens"
            if (success) {
                refreshSnapshot()
                Result.success(message)
            } else {
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun punchTimeClock(action: String = "TOGGLE"): Result<String> = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext Result.failure(IllegalStateException("Bridge não inicializado"))
        try {
            val extras = Bundle().apply {
                putString(TesseraBridgeContract.EXTRA_PUNCH_ACTION, action)
            }
            val res = ctx.contentResolver.call(
                TesseraBridgeContract.BASE_CONTENT_URI,
                TesseraBridgeContract.METHOD_PUNCH_TIME_CLOCK,
                null,
                extras
            )
            val success = res?.getBoolean(TesseraBridgeContract.EXTRA_SUCCESS, false) ?: false
            val message = res?.getString(TesseraBridgeContract.EXTRA_MESSAGE) ?: if (success) "Ponto batido com sucesso!" else "Falha ao bater ponto"
            if (success) {
                refreshSnapshot()
                Result.success(message)
            } else {
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logHealth(waterMl: Int? = null, weightKg: Double? = null, markMedication: Boolean = false): Result<String> = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext Result.failure(IllegalStateException("Bridge não inicializado"))
        try {
            val extras = Bundle().apply {
                waterMl?.let { putInt(TesseraBridgeContract.EXTRA_WATER_ML, it) }
                weightKg?.let { putDouble(TesseraBridgeContract.EXTRA_WEIGHT_KG, it) }
                putBoolean(TesseraBridgeContract.EXTRA_MARK_MEDICATION, markMedication)
            }
            val res = ctx.contentResolver.call(
                TesseraBridgeContract.BASE_CONTENT_URI,
                TesseraBridgeContract.METHOD_LOG_HEALTH,
                null,
                extras
            )
            val success = res?.getBoolean(TesseraBridgeContract.EXTRA_SUCCESS, false) ?: false
            val message = res?.getString(TesseraBridgeContract.EXTRA_MESSAGE) ?: if (success) "Registro de saúde atualizado" else "Falha ao registrar saúde"
            if (success) {
                refreshSnapshot()
                Result.success(message)
            } else {
                Result.failure(Exception(message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFinanceMask(): Result<Boolean> = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext Result.failure(IllegalStateException("Bridge não inicializado"))
        try {
            val res = ctx.contentResolver.call(
                TesseraBridgeContract.BASE_CONTENT_URI,
                TesseraBridgeContract.METHOD_TOGGLE_FINANCE_MASK,
                null,
                null
            )
            val success = res?.getBoolean(TesseraBridgeContract.EXTRA_SUCCESS, false) ?: false
            val isMasked = res?.getBoolean("is_finance_masked", false) ?: false
            if (success) {
                _isLocalFinanceMasked.value = isMasked
                val current = _snapshot.value
                if (current != null) {
                    _snapshot.value = current.copy(isFinanceMasked = isMasked)
                }
                Result.success(isMasked)
            } else {
                Result.failure(Exception("Não foi possível alternar visibilidade financeira"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun notifyLauncherZenChanged(isActive: Boolean, durationMinutes: Int = 25) {
        val ctx = appContext ?: return
        try {
            val intent = Intent(TesseraBridgeContract.ACTION_LAUNCHER_ZEN_CHANGED).apply {
                setPackage(TesseraBridgeContract.CORE_PACKAGE)
                putExtra(TesseraBridgeContract.EXTRA_FOCUS_START, isActive)
                putExtra(TesseraBridgeContract.EXTRA_FOCUS_MINUTES, durationMinutes)
                putExtra(TesseraBridgeContract.EXTRA_FOCUS_NAME, "Modo Foco Zen (Launcher)")
            }
            ctx.sendBroadcast(intent, TesseraBridgeContract.PERMISSION)
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao emitir ACTION_LAUNCHER_ZEN_CHANGED: ${e.message}")
        }
    }
}
