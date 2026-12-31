package com.woojin.paymanagement.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.woojin.paymanagement.data.Transaction
import com.woojin.paymanagement.data.TransactionType
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 예산 사용 현황은 더치페이 거래를 내 부담분(displayAmount)만큼만 세야 함
 */
class SpentAmountByCategoryTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { PayManagementDatabase.Schema.create(it) }
    private val db = DatabaseHelper(PayManagementDatabase(driver))
    private val date = LocalDate(2026, 11, 1)

    @Test
    fun settlementExpenseCountsOnlyMyShare() = runTest {
        db.insertTransaction(Transaction("dutch", 50_000.0, TransactionType.EXPENSE, "식비", memo = "", date = date,
            settlementAmount = 40_000.0, isSettlement = true))
        db.insertTransaction(Transaction("solo", 5_000.0, TransactionType.EXPENSE, "식비", memo = "", date = date))

        assertEquals(15_000.0, db.getSpentAmountByCategory("식비", date, date))
    }
}
