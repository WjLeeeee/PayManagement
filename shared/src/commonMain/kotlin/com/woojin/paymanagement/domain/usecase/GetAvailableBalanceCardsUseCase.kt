package com.woojin.paymanagement.domain.usecase

import com.woojin.paymanagement.data.BalanceCard
import com.woojin.paymanagement.data.Transaction
import com.woojin.paymanagement.data.TransactionType
import com.woojin.paymanagement.data.IncomeType

class GetAvailableBalanceCardsUseCase {
    operator fun invoke(
        transactions: List<Transaction>,
        activeCardIds: Set<String>? = null,
        dbCards: List<BalanceCard> = emptyList()
    ): List<BalanceCard> {
        // 카드 이름으로 그룹화 (같은 이름의 카드는 하나로 통합)
        val balanceCardMap = mutableMapOf<String, BalanceCard>()

        // 잔액권 수입 거래에서 잔액권 생성
        transactions.filter {
            it.type == TransactionType.INCOME &&
            it.incomeType == IncomeType.BALANCE_CARD &&
            !it.balanceCardId.isNullOrBlank() &&
            !it.cardName.isNullOrBlank()
        }.forEach { transaction ->
            val cardName = transaction.cardName!!
            val cardId = transaction.balanceCardId!!

            if (!balanceCardMap.containsKey(cardName)) {
                balanceCardMap[cardName] = BalanceCard(
                    id = cardId, // 첫 번째로 발견된 ID 사용
                    name = cardName,
                    initialAmount = 0.0,
                    currentBalance = 0.0,
                    createdDate = transaction.date,
                    isActive = true
                )
            }

            val currentCard = balanceCardMap[cardName]!!
            balanceCardMap[cardName] = currentCard.copy(
                initialAmount = currentCard.initialAmount + transaction.amount,
                currentBalance = currentCard.currentBalance + transaction.amount
            )
        }

        // 잔액권 사용 거래에서 잔액 차감
        transactions.filter {
            it.balanceCardId != null &&
            it.type == TransactionType.EXPENSE
        }.forEach { transaction ->
            val cardName = transaction.cardName
            if (cardName != null && balanceCardMap.containsKey(cardName)) {
                val card = balanceCardMap[cardName]!!
                balanceCardMap[cardName] = card.copy(
                    currentBalance = card.currentBalance - transaction.amount
                )
            }
        }

        // DB에 있는 카드는 DB 잔액이 기준 (결제수단 관리에서 등록한 초기 금액은 거래로 안 남아 계산값이 모자람)
        val dbCardsById = dbCards.associateBy { it.id }
        balanceCardMap.entries.forEach { entry -> dbCardsById[entry.value.id]?.let { entry.setValue(it) } }

        // DB에 직접 추가된 카드 중 거래 내역이 없는 카드 병합
        val existingIds = balanceCardMap.values.map { it.id }.toSet()
        dbCards.filter { it.isActive && it.currentBalance > 0 && !existingIds.contains(it.id) }
            .forEach { dbCard ->
                // 같은 이름의 옛 카드가 다 썼거나 비활성이면 새 카드로 교체 (안 그러면 새 카드가 가려짐)
                val sameName = balanceCardMap[dbCard.name]
                if (sameName == null || sameName.currentBalance <= 0 ||
                    (activeCardIds != null && sameName.id !in activeCardIds)
                ) {
                    balanceCardMap[dbCard.name] = dbCard
                }
            }

        // 잔액이 있는 카드 반환 (activeCardIds가 null이면 필터 없음, 빈 Set이면 전부 차단)
        return balanceCardMap.values.filter {
            it.currentBalance > 0 && (activeCardIds == null || activeCardIds.contains(it.id))
        }
    }
}