package com.woojin.paymanagement.domain.usecase

import com.woojin.paymanagement.data.BalanceCard
import com.woojin.paymanagement.data.IncomeType
import com.woojin.paymanagement.data.PaymentMethod
import com.woojin.paymanagement.data.Transaction
import com.woojin.paymanagement.data.TransactionType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class GetAvailableBalanceCardsUseCaseTest {

    private val date = LocalDate(2025, 7, 1)

    // 예전에 충전해서 다 쓴 "스타벅스" 잔액권 거래
    private val usedUpOldCard = listOf(
        Transaction(
            id = "charge", amount = 10_000.0, type = TransactionType.INCOME, category = "기타", memo = "",
            date = date, incomeType = IncomeType.BALANCE_CARD, balanceCardId = "old", cardName = "스타벅스"
        ),
        Transaction(
            id = "use", amount = 10_000.0, type = TransactionType.EXPENSE, category = "카페", memo = "",
            date = date, paymentMethod = PaymentMethod.BALANCE_CARD, balanceCardId = "old", cardName = "스타벅스"
        )
    )

    @Test
    fun newDbCardWithSameNameAsUsedUpCardIsShown() {
        val newCard = BalanceCard("new", "스타벅스", 30_000.0, 30_000.0, date)

        val result = GetAvailableBalanceCardsUseCase()(usedUpOldCard, setOf("new"), listOf(newCard))

        assertEquals(listOf(newCard), result)
    }

    @Test
    fun oldCardWithBalanceKeepsPriorityOverSameNameDbCard() {
        val chargeOnly = usedUpOldCard.take(1)
        val newCard = BalanceCard("new", "스타벅스", 30_000.0, 30_000.0, date)

        val result = GetAvailableBalanceCardsUseCase()(chargeOnly, setOf("old", "new"), listOf(newCard))

        assertEquals(listOf("old"), result.map { it.id })
    }

    @Test
    fun cardAddedInManagementThenChargedStaysVisibleWhileDbBalanceRemains() {
        // 결제수단 관리에서 50,000원 등록(거래 없음) → 거래추가에서 10,000원 충전 → 45,000원 사용 = DB 잔액 15,000원
        val dbCard = BalanceCard("card", "편의점", 50_000.0, 15_000.0, date)
        val transactions = listOf(
            Transaction(
                id = "charge", amount = 10_000.0, type = TransactionType.INCOME, category = "기타", memo = "",
                date = date, incomeType = IncomeType.BALANCE_CARD, balanceCardId = "card", cardName = "편의점"
            ),
            Transaction(
                id = "spend", amount = 45_000.0, type = TransactionType.EXPENSE, category = "식비", memo = "",
                date = date, paymentMethod = PaymentMethod.BALANCE_CARD, balanceCardId = "card", cardName = "편의점"
            )
        )

        val result = GetAvailableBalanceCardsUseCase()(transactions, setOf("card"), listOf(dbCard))

        assertEquals(listOf(15_000.0), result.map { it.currentBalance })
    }
}
