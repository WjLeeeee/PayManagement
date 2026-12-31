package com.woojin.paymanagement.presentation.datedetail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.woojin.paymanagement.data.PaymentMethod
import com.woojin.paymanagement.data.RecurringPattern
import com.woojin.paymanagement.data.RecurringTransaction
import com.woojin.paymanagement.data.Transaction
import com.woojin.paymanagement.data.TransactionType
import com.woojin.paymanagement.data.WeekendHandling
import com.woojin.paymanagement.domain.repository.SharedModeManager
import com.woojin.paymanagement.domain.repository.SharedRoomRepository
import com.woojin.paymanagement.domain.repository.keepDateCached
import com.woojin.paymanagement.domain.usecase.CalculateDailySummaryUseCase
import com.woojin.paymanagement.domain.usecase.DeleteTransactionUseCase
import com.woojin.paymanagement.domain.usecase.GetCategoriesUseCase
import com.woojin.paymanagement.domain.usecase.GetCustomPaymentMethodsUseCase
import com.woojin.paymanagement.domain.usecase.GetTransactionsByDateUseCase
import com.woojin.paymanagement.domain.usecase.SaveRecurringTransactionUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

class DateDetailViewModel(
    private val getTransactionsByDateUseCase: GetTransactionsByDateUseCase,
    private val calculateDailySummaryUseCase: CalculateDailySummaryUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val saveRecurringTransactionUseCase: SaveRecurringTransactionUseCase,
    private val getCustomPaymentMethodsUseCase: GetCustomPaymentMethodsUseCase,
    private val coroutineScope: CoroutineScope,
    private val sharedRoomRepository: SharedRoomRepository? = null
) {
    var uiState by mutableStateOf(DateDetailUiState())
        private set

    init {
        // 카테고리 목록과 커스텀 결제수단을 로드하여 UiState에 반영
        coroutineScope.launch {
            combine(
                getCategoriesUseCase(TransactionType.INCOME),
                getCategoriesUseCase(TransactionType.EXPENSE),
                getCategoriesUseCase(TransactionType.SAVING),
                getCategoriesUseCase(TransactionType.INVESTMENT),
                getCustomPaymentMethodsUseCase()
            ) { income, expense, saving, investment, customPaymentMethods ->
                Pair(income + expense + saving + investment, customPaymentMethods)
            }.collect { (categories, customPaymentMethods) ->
                uiState = uiState.copy(
                    availableCategories = categories,
                    customPaymentMethods = customPaymentMethods
                )
            }
        }
    }

    fun initializeDate(date: LocalDate?) {
        uiState = uiState.copy(selectedDate = date)
    }

    /** 공유 모드: 달력이 보던 기간 밖의 날짜(검색에서 진입)도 표시되도록 해당 날짜 거래를 캐시에 유지 */
    suspend fun keepSharedDateCached(date: LocalDate) {
        if (SharedModeManager.isSharedMode) sharedRoomRepository?.keepDateCached(date)
    }

    fun getTransactionsFlow(date: LocalDate): Flow<List<Transaction>> {
        if (SharedModeManager.isSharedMode) {
            val sharedForDate = SharedModeManager.cachedSharedTransactions
                .filter { it.transaction.date == date }
                .map { it.transaction }
            val summary = calculateDailySummaryUseCase(sharedForDate)
            uiState = uiState.copy(transactions = sharedForDate, dailySummary = summary)
            return flowOf(sharedForDate)
        }
        return getTransactionsByDateUseCase(date).map { transactions ->
            val summary = calculateDailySummaryUseCase(transactions)
            uiState = uiState.copy(
                transactions = transactions,
                dailySummary = summary
            )
            transactions
        }
    }

    suspend fun deleteTransaction(transaction: Transaction): Boolean {
        try {
            uiState = uiState.copy(isLoading = true, error = null)

            // 1. 삭제 가능 여부 먼저 검증
            val validationResult = deleteTransactionUseCase.validateDeletion(transaction.id)

            if (!validationResult.canDelete) {
                // 삭제 불가능 - 에러 메시지만 표시하고 삭제 안 함
                uiState = uiState.copy(
                    isLoading = false,
                    error = validationResult.errorMessage ?: "거래를 삭제할 수 없습니다."
                )
                return false
            }

            // 2. 검증 통과 - 실제 삭제 실행
            deleteTransactionUseCase(transaction.id)
            // 공유 모드일 때 Firestore에서도 삭제
            val roomId = SharedModeManager.sharedRoomId
            if (SharedModeManager.isSharedMode && roomId != null && sharedRoomRepository != null) {
                runCatching { sharedRoomRepository?.deleteTransaction(roomId, transaction.id) }
            }
            uiState = uiState.copy(isLoading = false)
            return true // 삭제 성공
        } catch (e: Exception) {
            uiState = uiState.copy(
                isLoading = false,
                error = e.message ?: "거래 삭제 중 오류가 발생했습니다."
            )
            return false // 삭제 실패
        }
    }

    fun clearError() {
        uiState = uiState.copy(error = null)
    }

    fun showDeleteConfirmation(transaction: Transaction) {
        uiState = uiState.copy(transactionToDelete = transaction)
    }

    fun dismissDeleteConfirmation() {
        uiState = uiState.copy(transactionToDelete = null)
    }

    fun toggleTransactionExpansion(transactionId: String) {
        uiState = uiState.copy(
            expandedTransactionId = if (uiState.expandedTransactionId == transactionId) null else transactionId
        )
    }

    fun showRecurringTransactionDialog(transaction: Transaction) {
        val recurring = transaction.toRecurringTransaction()
        uiState = uiState.copy(
            showRecurringDialog = true,
            recurringTransactionBase = recurring
        )
    }

    fun hideRecurringTransactionDialog() {
        uiState = uiState.copy(
            showRecurringDialog = false,
            recurringTransactionBase = null
        )
    }

    fun saveRecurringTransaction(transaction: RecurringTransaction) {
        coroutineScope.launch {
            saveRecurringTransactionUseCase(transaction, isUpdate = false)
            hideRecurringTransactionDialog()
        }
    }

    private fun Transaction.toRecurringTransaction(): RecurringTransaction {
        return RecurringTransaction(
            id = kotlin.random.Random.nextLong().toString(),
            type = this.type,
            category = this.category,
            amount = this.amount,
            merchant = this.merchant ?: "",
            memo = this.memo,
            paymentMethod = this.paymentMethod ?: PaymentMethod.CASH,
            balanceCardId = this.balanceCardId,
            cardName = this.cardName,
            pattern = RecurringPattern.MONTHLY,
            dayOfMonth = this.date.dayOfMonth,
            dayOfWeek = null,
            weekendHandling = WeekendHandling.AS_IS,
            isActive = true,
            createdAt = Clock.System.now().toEpochMilliseconds(),
            lastExecutedDate = null
        )
    }
}