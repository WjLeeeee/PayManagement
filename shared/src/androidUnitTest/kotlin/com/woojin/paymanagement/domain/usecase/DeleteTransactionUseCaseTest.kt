package com.woojin.paymanagement.domain.usecase

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.woojin.paymanagement.data.BalanceCard
import com.woojin.paymanagement.data.IncomeType
import com.woojin.paymanagement.data.PaymentMethod
import com.woojin.paymanagement.data.Transaction
import com.woojin.paymanagement.data.TransactionType
import com.woojin.paymanagement.data.repository.TransactionRepositoryImpl
import com.woojin.paymanagement.database.DatabaseHelper
import com.woojin.paymanagement.database.PayManagementDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * 잔액권을 처음 만든 충전 거래를 지워도, 다른 충전으로 잔액이 남아 있으면 카드는 남아야 함
 */
class DeleteTransactionUseCaseTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PayManagementDatabase.Schema.create(it) }
    private val db = DatabaseHelper(PayManagementDatabase(driver))
    private val delete = DeleteTransactionUseCase(TransactionRepositoryImpl(db), db)
    private val date = LocalDate(2026, 11, 1)

    private fun charge(id: String, amount: Double) = Transaction(
        id = id, amount = amount, type = TransactionType.INCOME, category = "기타수입", memo = "",
        date = date, incomeType = IncomeType.BALANCE_CARD, balanceCardId = "card", cardName = "편의점"
    )

    @Test
    fun deletingFirstChargeKeepsCardWhenRechargeRemains() = runTest {
        // 10,000 생성 → 5,000 충전 → 1,000 사용 = 14,000
        db.insertBalanceCard(BalanceCard("card", "편의점", 10_000.0, 14_000.0, date))
        db.insertTransaction(charge("first", 10_000.0))
        db.insertTransaction(charge("recharge", 5_000.0))
        db.insertTransaction(Transaction("spend", 1_000.0, TransactionType.EXPENSE, "식비", memo = "", date = date,
            paymentMethod = PaymentMethod.BALANCE_CARD, balanceCardId = "card", cardName = "편의점"))

        assertEquals(true, delete.validateDeletion("first").canDelete)
        delete("first")

        assertEquals(4_000.0, db.getBalanceCardById("card")?.currentBalance)
    }

    @Test
    fun deletingOnlyUnusedChargeStillDeletesCard() = runTest {
        db.insertBalanceCard(BalanceCard("card", "편의점", 10_000.0, 10_000.0, date))
        db.insertTransaction(charge("first", 10_000.0))

        delete("first")

        assertNull(db.getBalanceCardById("card"))
    }
}
