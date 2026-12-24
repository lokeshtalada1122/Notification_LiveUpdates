package com.tronx.liveupdatelab.gen

data class Factor(
    val name: String,
    val levels: List<String>,
)

/**
 * Deterministic greedy covering of every pair of factor levels.
 * Tie breaks keep the earlier level in [Factor.levels].
 */
object Pairwise {
    fun cover(factors: List<Factor>): List<Map<String, String>> {
        require(factors.all { it.levels.isNotEmpty() })
        if (factors.isEmpty()) return listOf(emptyMap())
        if (factors.size == 1) {
            return factors[0].levels.map { mapOf(factors[0].name to it) }
        }

        val pending = LinkedHashSet<Need>()
        for (i in factors.indices) {
            for (j in i + 1 until factors.size) {
                for (left in factors[i].levels) {
                    for (right in factors[j].levels) {
                        pending += Need(i, left, j, right)
                    }
                }
            }
        }

        val rows = mutableListOf<Map<String, String>>()
        while (pending.isNotEmpty()) {
            val seed = pending.first()
            val assigned = HashMap<Int, String>()
            assigned[seed.left] = seed.leftValue
            assigned[seed.right] = seed.rightValue
            for (index in factors.indices) {
                if (index in assigned) continue
                var best = factors[index].levels.first()
                var bestScore = -1
                for (level in factors[index].levels) {
                    var score = 0
                    for ((other, otherValue) in assigned) {
                        val lo = minOf(index, other)
                        val hi = maxOf(index, other)
                        val loValue = if (index < other) level else otherValue
                        val hiValue = if (index < other) otherValue else level
                        if (Need(lo, loValue, hi, hiValue) in pending) score++
                    }
                    if (score > bestScore) {
                        bestScore = score
                        best = level
                    }
                }
                assigned[index] = best
            }
            pending.removeIf { need ->
                assigned[need.left] == need.leftValue && assigned[need.right] == need.rightValue
            }
            rows += factors.indices.associate { factors[it].name to assigned.getValue(it) }
        }
        return rows
    }
}

private data class Need(
    val left: Int,
    val leftValue: String,
    val right: Int,
    val rightValue: String,
)
