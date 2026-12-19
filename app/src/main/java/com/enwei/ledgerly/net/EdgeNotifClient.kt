package com.enwei.ledgerly.net

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.util.Log
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.core.edge.EdgeNotifDecoder
import com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision
import com.enwei.ledgerly.core.edge.EdgeNotifLabels
import com.enwei.ledgerly.core.edge.EdgeNotifModelMeta
import com.enwei.ledgerly.core.edge.PrunedUnigramTokenizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.LongBuffer
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Local Edge AI notification classifier backed by ONNX Runtime Android.
 * Model artifacts are downloaded on demand over Wi-Fi from Cloudflare R2 (`models/notif-v1/`)
 * and verified by exact byte length + SHA-256 before atomic replacement.
 */
object EdgeNotifClient {
    private const val TAG = "EdgeNotifClient"
    private const val DIR = "edge_notif"
    private const val MODEL_JSON = "model.json"
    private const val VOCAB_JSON = "vocab.json"
    private const val LABELS_JSON = "labels.json"
    private const val BASE_PATH = "models/notif-v1/"

    private val json = Json { ignoreUnknownKeys = true }
    private val syncLock = Mutex()
    private val downloadClient by lazy {
        Http.client.newBuilder()
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .build()
    }

    private class LoadedEngine(
        val meta: EdgeNotifModelMeta,
        val labels: EdgeNotifLabels,
        val tokenizer: PrunedUnigramTokenizer,
        val env: OrtEnvironment,
        val session: OrtSession,
    )

    @Volatile private var appCtx: Context? = null
    @Volatile private var engine: LoadedEngine? = null

    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
    }

    private fun dir(ctx: Context): File = File(ctx.filesDir, DIR)

    private fun readLocalMeta(ctx: Context): EdgeNotifModelMeta? = runCatching {
        val f = File(dir(ctx), MODEL_JSON)
        if (!f.exists()) return@runCatching null
        json.decodeFromString(EdgeNotifModelMeta.serializer(), f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun downloaded(ctx: Context): Boolean {
        val meta = readLocalMeta(ctx) ?: return false
        val d = dir(ctx)
        return File(d, meta.file).exists() &&
            File(d, VOCAB_JSON).exists() &&
            File(d, LABELS_JSON).exists()
    }

    fun release() {
        synchronized(this) {
            val prev = engine
            engine = null
            runCatching { prev?.session?.close() }
        }
    }

    /**
     * Checks `model.json` on R2 and downloads updated artifacts when needed.
     * Returns null on success / already up-to-date, or a short error message otherwise.
     */
    suspend fun sync(ctx: Context, allowMetered: Boolean = false): String? = withContext(Dispatchers.IO) {
        if (!allowMetered && !FeedClient.unmetered(ctx)) {
            return@withContext "目前不是 Wi-Fi，稍後再下載本地辨識模型"
        }
        syncLock.withLock {
            var tmpModel: File? = null
            var tmpVocab: File? = null
            var tmpLabels: File? = null
            var tmpMeta: File? = null
            runCatching {
                val metaUrl = "${BuildConfig.FEED_BASE}${BASE_PATH}$MODEL_JSON?t=${System.currentTimeMillis() / 3_600_000}"
                val metaText = fetchString(metaUrl)
                val meta = json.decodeFromString(EdgeNotifModelMeta.serializer(), metaText)
                if (meta.schema != EdgeNotifModelMeta.SCHEMA) {
                    return@runCatching "本地辨識模型格式不符，請更新 App"
                }
                val d = dir(ctx)
                val localMeta = readLocalMeta(ctx)
                if (localMeta?.sha256.equals(meta.sha256, ignoreCase = true) && downloaded(ctx)) {
                    return@runCatching null
                }

                d.mkdirs()
                val version = meta.sha256
                val modelTmp = File(d, "${meta.file}.tmp").also { tmpModel = it }
                val vocabTmp = File(d, "$VOCAB_JSON.tmp").also { tmpVocab = it }
                val labelsTmp = File(d, "$LABELS_JSON.tmp").also { tmpLabels = it }
                val metaTmp = File(d, "$MODEL_JSON.tmp").also { tmpMeta = it }

                // Stream ONNX weights directly to disk with byte count + SHA-256 verification.
                val modelUrl = "${BuildConfig.FEED_BASE}${BASE_PATH}${meta.file}?v=$version"
                downloadVerifiedFile(modelUrl, modelTmp, meta.bytes, meta.sha256)

                // Download and validate vocab.json and labels.json before swapping anything.
                val vocabText = fetchString("${BuildConfig.FEED_BASE}${BASE_PATH}$VOCAB_JSON?v=$version")
                val parsedTok = PrunedUnigramTokenizer.fromJson(vocabText)
                if (parsedTok.vocabSize != meta.vocabSize) {
                    throw IOException("vocab size mismatch: ${parsedTok.vocabSize} != ${meta.vocabSize}")
                }
                vocabTmp.writeText(vocabText, Charsets.UTF_8)

                val labelsText = fetchString("${BuildConfig.FEED_BASE}${BASE_PATH}$LABELS_JSON?v=$version")
                val parsedLabels = json.decodeFromString(EdgeNotifLabels.serializer(), labelsText)
                if (parsedLabels.intents.isEmpty() || parsedLabels.slots.isEmpty()) {
                    throw IOException("labels.json is empty")
                }
                labelsTmp.writeText(labelsText, Charsets.UTF_8)

                metaTmp.writeText(metaText, Charsets.UTF_8)

                // Replace payload files first, model.json last so partial state never looks complete.
                replaceAtomic(modelTmp, File(d, meta.file))
                replaceAtomic(vocabTmp, File(d, VOCAB_JSON))
                replaceAtomic(labelsTmp, File(d, LABELS_JSON))
                replaceAtomic(metaTmp, File(d, MODEL_JSON))
                release()
                null
            }.getOrElse { e ->
                Log.w(TAG, "Edge model sync failed", e)
                listOfNotNull(tmpModel, tmpVocab, tmpLabels, tmpMeta).forEach { runCatching { it.delete() } }
                "無法下載本地辨識模型，請稍後再試"
            }
        }
    }

    /**
     * Runs local ONNX inference for a notification.
     * Returns null if the model is not downloaded yet or if anything fails (never throws).
     */
    fun classify(
        pkg: String,
        title: String?,
        text: String?,
        defaultCurrency: String = "TWD",
    ): EdgeDecision? {
        val ctx = appCtx ?: return null
        if (!downloaded(ctx)) return null
        return try {
            val loaded = ensureLoaded(ctx) ?: return null
            val input = EdgeNotifDecoder.formatInput(pkg, title, text)
            val encoded = loaded.tokenizer.tokenizeWithOffsets(input, loaded.meta.maxLen)
            val seqLen = encoded.ids.size.toLong()
            val shape = longArrayOf(1L, seqLen)

            OnnxTensor.createTensor(loaded.env, LongBuffer.wrap(encoded.ids), shape).use { idsTensor ->
                OnnxTensor.createTensor(loaded.env, LongBuffer.wrap(encoded.attentionMask), shape).use { maskTensor ->
                    val inputs = mapOf(
                        "input_ids" to idsTensor,
                        "attention_mask" to maskTensor,
                    )
                    loaded.session.run(inputs).use { result ->
                        @Suppress("UNCHECKED_CAST")
                        val intentBatch = result.get("intent_logits").orElse(null)?.value as? Array<FloatArray>
                            ?: return null
                        @Suppress("UNCHECKED_CAST")
                        val slotBatch = result.get("slot_logits").orElse(null)?.value as? Array<Array<FloatArray>>
                            ?: return null
                        if (intentBatch.isEmpty() || slotBatch.isEmpty()) return null
                        EdgeNotifDecoder.decode(
                            input = input,
                            intentLogits = intentBatch[0],
                            slotLogits = slotBatch[0],
                            startOffsets = encoded.startOffsets,
                            endOffsets = encoded.endOffsets,
                            labels = loaded.labels,
                            tempIntent = loaded.meta.tempIntent,
                            tempSlot = loaded.meta.tempSlot,
                            pendingThreshold = loaded.meta.recommendedPendingThreshold,
                            defaultCurrency = defaultCurrency,
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Local Edge inference failed", t)
            null
        }
    }

    private fun ensureLoaded(ctx: Context): LoadedEngine? {
        engine?.let { return it }
        return synchronized(this) {
            engine?.let { return it }
            try {
                val meta = readLocalMeta(ctx) ?: return null
                val d = dir(ctx)
                val modelFile = File(d, meta.file)
                val vocabFile = File(d, VOCAB_JSON)
                val labelsFile = File(d, LABELS_JSON)
                if (!modelFile.exists() || !vocabFile.exists() || !labelsFile.exists()) return null

                val labels = json.decodeFromString(EdgeNotifLabels.serializer(), labelsFile.readText(Charsets.UTF_8))
                val tokenizer = PrunedUnigramTokenizer.fromJson(vocabFile.readText(Charsets.UTF_8))
                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setIntraOpNumThreads(2)
                }
                val session = env.createSession(modelFile.absolutePath, opts)
                LoadedEngine(meta, labels, tokenizer, env, session).also { engine = it }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to initialize ONNX Runtime session", t)
                null
            }
        }
    }

    private fun fetchString(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Ledgerly/${BuildConfig.VERSION_NAME}")
            .build()
        return downloadClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IOException("Empty response body")
        }
    }

    private fun downloadVerifiedFile(url: String, target: File, expectedBytes: Long, expectedSha256: String) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Ledgerly/${BuildConfig.VERSION_NAME}")
            .build()
        downloadClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("Empty model body")
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            val buf = ByteArray(64 * 1024)
            body.byteStream().use { input ->
                FileOutputStream(target).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        total += read
                    }
                    output.fd.sync()
                }
            }
            if (expectedBytes > 0L && total != expectedBytes) {
                target.delete()
                throw IOException("Model size mismatch: $total != $expectedBytes")
            }
            val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualHex.equals(expectedSha256, ignoreCase = true)) {
                target.delete()
                throw IOException("Model SHA-256 mismatch")
            }
        }
    }

    private fun replaceAtomic(tmp: File, dest: File) {
        dest.parentFile?.mkdirs()
        try {
            Files.move(tmp.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
