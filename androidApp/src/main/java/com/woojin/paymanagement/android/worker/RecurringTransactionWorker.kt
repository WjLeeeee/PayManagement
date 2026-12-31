package com.woojin.paymanagement.android.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.woojin.paymanagement.android.util.RecurringTransactionNotificationHelper
import com.woojin.paymanagement.data.RecurringTransaction
import com.woojin.paymanagement.data.Transaction
import com.woojin.paymanagement.domain.usecase.CheckTodayRecurringTransactionsUseCase
import com.woojin.paymanagement.domain.usecase.MarkRecurringTransactionExecutedUseCase
import com.woojin.paymanagement.domain.usecase.SaveTransactionUseCase
import com.woojin.paymanagement.koinInstance
import com.woojin.paymanagement.utils.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.random.Random

/**
 * 매일 오전 9시에 실행되어 오늘 실행할 반복 거래를 확인하는 Worker.
 * - 자동 실행 ON: 반복 거래를 실제로 저장 후 "자동 등록 완료" 알림
 * - 자동 실행 OFF: 기존처럼 "기록해볼까요?" 리마인더 알림
 */
class RecurringTransactionWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            if (koinInstance == null) {
                return Result.failure()
            }

            val preferencesManager = PreferencesManager(applicationContext)
            val checkTodayRecurringTransactionsUseCase: CheckTodayRecurringTransactionsUseCase =
                koinInstance!!.get()
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

            if (preferencesManager.isRecurringAutoExecuteEnabled()) {
                // 자동 실행 모드: 거래를 실제로 저장 (폰 꺼짐 등으로 Worker가 못 돈 날짜도 그 날짜로 저장)
                val saveTransactionUseCase: SaveTransactionUseCase = koinInstance!!.get()
                val markExecutedUseCase: MarkRecurringTransactionExecutedUseCase = koinInstance!!.get()
                val lastCheckDate = preferencesManager.getRecurringLastCheckDate()?.let { LocalDate.parse(it) }

                val due = checkTodayRecurringTransactionsUseCase.dueSince(lastCheckDate)
                due.forEach { (recurringTransaction, dates) ->
                    dates.forEach { date -> saveTransactionUseCase(recurringTransaction.toTransaction(date)) }
                    markExecutedUseCase(recurringTransaction.id)
                }

                if (due.isNotEmpty()) {
                    RecurringTransactionNotificationHelper.sendAutoExecutedNotification(
                        context = applicationContext,
                        transactions = due.map { it.first }
                    )
                }
            } else {
                // 리마인더 모드: 오늘 것만 알림 발송
                val todayTransactions = checkTodayRecurringTransactionsUseCase().first()
                if (todayTransactions.isNotEmpty()) {
                    RecurringTransactionNotificationHelper.sendRecurringTransactionNotification(
                        context = applicationContext,
                        transactions = todayTransactions
                    )
                }
            }

            // 리마인더 모드에서도 기록 → 나중에 자동 실행을 켜도 그 전 날짜가 한꺼번에 생기지 않음
            preferencesManager.setRecurringLastCheckDate(today.toString())
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    private fun RecurringTransaction.toTransaction(today: kotlinx.datetime.LocalDate): Transaction {
        val timestamp = Clock.System.now().toEpochMilliseconds()
        val random = Random.nextInt(1000, 9999)
        return Transaction(
            id = "${timestamp}_${random}",
            amount = amount,
            type = type,
            category = category,
            merchant = merchant,
            memo = memo,
            date = today,
            incomeType = null,
            paymentMethod = paymentMethod,
            balanceCardId = balanceCardId,
            cardName = cardName,
            settlementAmount = null,
            isSettlement = false
        )
    }
}
