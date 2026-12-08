package com.enwei.moneymanager.core.places

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/** 付費底圖失敗時的保護：失敗的圖磚不再重試付費來源；連續失敗 [maxConsecutive] 次就整個停用。 */
class TileFailureGuard(private val maxConsecutive: Int = 5) {
    private val failedKeys = ConcurrentHashMap.newKeySet<String>()
    private val consecutive = AtomicInteger(0)
    fun allowed(key: String) = consecutive.get() < maxConsecutive && key !in failedKeys
    fun ok() { consecutive.set(0) }
    fun fail(key: String) { failedKeys.add(key); consecutive.incrementAndGet() }
}
