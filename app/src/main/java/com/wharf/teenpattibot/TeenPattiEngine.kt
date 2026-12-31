package com.wharf.teenpattibot

enum class HandRank(val label: String) {
    TRAIL, PURE_SEQ, SEQ, COLOUR, PAIR, HIGH
}

data class HandEval(val rank: HandRank, val strength: Int, val highCard: Int)

class TeenPattiEngine {
    private val ranks = listOf("2","3","4","5","6","7","8","9","10","J","Q","K","A")

    private fun rankVal(c: String) = ranks.indexOf(c.dropLast(1)) + 2

    fun evaluate(cards: List<String>): HandEval {
        require(cards.size == 3)
        val vals = cards.map { rankVal(it) }.sorted()
        val suits = cards.map { it.last() }
        val sameSuit = suits.toSet().size == 1
        val isSeq = vals.zipWithNext().all { (a, b) -> b == a + 1 } ||
                    vals == listOf(2, 3, 14)
        val sameRank = vals.toSet().size == 1
        val pair = vals.groupingBy { it }.eachCount().values.any { it == 2 }
        val high = vals.last()

        val rank = when {
            sameRank -> HandRank.TRAIL
            isSeq && sameSuit -> HandRank.PURE_SEQ
            isSeq -> HandRank.SEQ
            sameSuit -> HandRank.COLOUR
            pair -> HandRank.PAIR
            else -> HandRank.HIGH
        }
        val strength = rank.ordinal * 1000 + high
        return HandEval(rank, strength, high)
    }

    enum class Action { BLIND, CHAAL, PACK, SHOW }

    fun decide(cards: List<String>, seen: Boolean, potSize: Int, chaalAmt: Int): Action {
        val e = evaluate(cards)
        return when {
            e.rank == HandRank.TRAIL -> if (seen) Action.SHOW else Action.CHAAL
            e.rank == HandRank.PURE_SEQ -> Action.CHAAL
            e.rank == HandRank.SEQ && e.highCard >= 10 -> Action.CHAAL
            e.rank == HandRank.COLOUR && e.highCard >= 11 -> Action.CHAAL
            e.rank == HandRank.PAIR && e.highCard >= 12 -> Action.CHAAL
            e.rank == HandRank.HIGH && e.highCard >= 13 ->
                if (seen) Action.SHOW else Action.BLIND
            seen && potSize > chaalAmt * 6 -> Action.PACK
            else -> if (!seen) Action.BLIND else Action.PACK
        }
    }
}
