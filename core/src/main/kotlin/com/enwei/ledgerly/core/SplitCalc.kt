package com.enwei.ledgerly.core

/** 多人分帳的分法 */
enum class SplitMode { EQUAL, AMOUNT, PERCENT, SHARES }

/**
 * 多人分帳金額計算（最小單位，例如分）。
 * 均分、比例、份數：總和一定等於總額，除不盡的零頭依序分給前面的人。
 * 按金額：直接採用輸入值，由 [remaining] 告訴畫面還差多少。
 */
object SplitCalc {
    /**
     * @param inputs 每位參與者的輸入：EQUAL 忽略；AMOUNT 為最小單位金額；PERCENT 為百分比；SHARES 為份數
     * @return 每位參與者應付金額（最小單位），順序與 [inputs] 相同
     */
    fun allocate(totalMinor: Long, mode: SplitMode, inputs: List<Double>): List<Long> {
        val n = inputs.size
        if (n == 0 || totalMinor <= 0L) return List(n) { 0L }
        return when (mode) {
            SplitMode.EQUAL -> byWeights(totalMinor, List(n) { 1.0 })
            SplitMode.AMOUNT -> inputs.map { if (it.isFinite() && it > 0) it.toLong() else 0L }
            SplitMode.PERCENT -> {
                val pct = inputs.map { if (it.isFinite() && it > 0) it else 0.0 }
                if (kotlin.math.abs(pct.sum() - 100.0) > 0.001) {
                    // 比例還沒填滿 100%：依比例換算，但不補足，讓畫面顯示剩餘
                    pct.map { Math.floorDiv((totalMinor * it).toLong(), 100L) }
                } else {
                    byWeights(totalMinor, pct)
                }
            }
            SplitMode.SHARES -> byWeights(totalMinor, inputs.map { if (it.isFinite() && it > 0) it else 0.0 })
        }
    }

    /**
     * 我先付的均分：好友每人付整數元（無條件捨去），除不盡的零頭一律由付款的我吸收。
     * 例如 700 元 3 人：好友各 233，我 234。
     * @param unitMinor 一元等於多少最小單位（預設 100）
     * @return 好友每人應付（最小單位）與我自己的部分
     */
    fun equalPayerCovers(totalMinor: Long, friends: Int, unitMinor: Long = 100L): Pair<Long, Long> {
        if (totalMinor <= 0L || friends <= 0) return 0L to totalMinor.coerceAtLeast(0L)
        val people = friends + 1
        val each = (totalMinor / people / unitMinor) * unitMinor
        return each to (totalMinor - each * friends)
    }

    /** 尚未分配的金額（負數代表分配超過總額） */
    fun remaining(totalMinor: Long, allocation: List<Long>): Long = totalMinor - allocation.sum()

    /** 依權重分配，總和等於總額；權重都是 0 時全部回 0 */
    private fun byWeights(totalMinor: Long, weights: List<Double>): List<Long> {
        val sum = weights.sum()
        if (sum <= 0.0) return List(weights.size) { 0L }
        val raw = weights.map { totalMinor * it / sum }
        val base = raw.map { kotlin.math.floor(it).toLong() }.toMutableList()
        var left = totalMinor - base.sum()
        // 零頭先給小數部分最大的人；相同時給前面的人
        val order = raw.indices.filter { weights[it] > 0.0 }.sortedByDescending { raw[it] - base[it] }
        var k = 0
        while (left > 0 && order.isNotEmpty()) {
            base[order[k % order.size]] += 1
            left--
            k++
        }
        return base
    }
}
