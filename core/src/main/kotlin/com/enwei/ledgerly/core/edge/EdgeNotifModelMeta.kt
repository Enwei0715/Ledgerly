package com.enwei.ledgerly.core.edge

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EdgeNotifModelMeta(
    val schema: Int,
    @SerialName("model_id") val modelId: String,
    @SerialName("vocab_size") val vocabSize: Int,
    @SerialName("max_len") val maxLen: Int,
    val file: String,
    val bytes: Long,
    val sha256: String,
    @SerialName("temp_intent") val tempIntent: Float = 1.0f,
    @SerialName("temp_slot") val tempSlot: Float = 1.0f,
    @SerialName("recommended_auto_threshold") val recommendedAutoThreshold: Float = 0.90f,
    @SerialName("recommended_pending_threshold") val recommendedPendingThreshold: Float = 0.55f,
) {
    companion object {
        const val SCHEMA = 1
    }
}

@Serializable
data class EdgeNotifLabels(
    val intents: List<String>,
    val slots: List<String>,
)
