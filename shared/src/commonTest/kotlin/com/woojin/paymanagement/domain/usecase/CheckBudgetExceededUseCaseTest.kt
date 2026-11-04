package com.woojin.paymanagement.domain.usecase

import com.woojin.paymanagement.data.Category
import com.woojin.paymanagement.data.TransactionType
import kotlin.test.Test
import kotlin.test.assertEquals

class CheckBudgetExceededUseCaseTest {

    @Test
    fun sameNameIncomeOrSubCategoryDoesNotStealExpenseCategoryId() {
        // 기본 카테고리 정렬 순서 그대로 (지출 식비 sortOrder 0, 수입 식비 sortOrder 1)
        val categories = listOf(
            Category("expense", "식비", "🍔", TransactionType.EXPENSE, sortOrder = 0),
            Category("income", "식비", "🍔", TransactionType.INCOME, sortOrder = 1),
            Category("sub", "식비", "🍔", TransactionType.EXPENSE, sortOrder = 2, parentId = "other")
        )

        assertEquals("expense", expenseCategoryIdByName(categories)["식비"])
    }
}
