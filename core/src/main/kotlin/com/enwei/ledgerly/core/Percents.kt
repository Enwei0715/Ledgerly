package com.enwei.ledgerly.core

/** 把各項金額換成整數百分比，加起來剛好 100（各自四捨五入會出現 99% 或 101%）；總額為 0 時全部是 0。 */
fun wholePercents(values: List<Double>): List<Int> {
    val total = values.sumOf { it.coerceAtLeast(0.0) }
    if (total <= 0.0) return values.map { 0 }
    val exact = values.map { it.coerceAtLeast(0.0) / total * 100 }
    val out = exact.map { it.toInt() }.toMutableList()
    exact.indices.sortedByDescending { exact[it] - out[it] }.take(100 - out.sum()).forEach { out[it]++ }
    return out
}
