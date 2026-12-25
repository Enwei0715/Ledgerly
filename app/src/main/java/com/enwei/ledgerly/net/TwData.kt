package com.enwei.ledgerly.net

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * 台股公開資料：股票名稱清單（用名稱查代號）與每月營收。
 * 名稱清單存在手機裡 7 天；營收在 App 執行期間快取 12 小時。
 */
object TwData {
    @Serializable
    data class StockInfo(
        val code: String,
        val name: String,
        val industry: String = "",
        val us: Boolean = false,
        val marketCode: String = if (us) "US" else "TW",
        /** 台股掛牌的市場：TWSE 上市、TPEx 上櫃、ESB 興櫃；空字串表示不確定 */
        val board: String = "",
    )

    /** 一個月的營收（元）；[yoy]、[mom] 為年增率、月增率（%）。 */
    data class MonthRevenue(val year: Int, val month: Int, val revenue: Double, val yoy: Double?, val mom: Double?)

    private val lock = Mutex()
    @Volatile private var stocks: List<StockInfo>? = null
    private val revenueCache = ConcurrentHashMap<String, Pair<Long, List<MonthRevenue>>>()

    /** 上市櫃股票清單（代號、名稱、產業）。先用 FinMind，失敗時改用證交所與櫃買中心的開放資料。 */
    suspend fun stockList(context: Context): List<StockInfo> = stocks ?: lock.withLock {
        stocks ?: withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "tw_stocks.json")
            val fresh = file.exists() && System.currentTimeMillis() - file.lastModified() < 7L * 86_400_000
            val cached = if (file.exists()) runCatching {
                Http.json.decodeFromString(ListSerializer(StockInfo.serializer()), file.readText())
            }.getOrNull() else null
            val list = if (fresh && cached.orEmpty().any { it.board.isNotEmpty() }) cached!! else fetchList() ?: cached.orEmpty()
            if (list.isNotEmpty() && list !== cached) runCatching { file.writeText(Http.json.encodeToString(ListSerializer(StockInfo.serializer()), list)) }
            list.also { if (it.isNotEmpty()) stocks = it }
        }
    }

    private suspend fun fetchList(): List<StockInfo>? {
        runCatching {
            val root = Http.getJson("https://api.finmindtrade.com/api/v4/data?dataset=TaiwanStockInfo")
            val data = root.obj("data") as? JsonArray ?: error("no data")
            // 轉過市場的股票會有好幾筆，以最新的一筆為準
            data.sortedByDescending { it.str("date").orEmpty() }.mapNotNull { e ->
                val code = e.str("stock_id")?.trim() ?: return@mapNotNull null
                val name = e.str("stock_name")?.trim() ?: return@mapNotNull null
                if (!code.matches(Regex("[0-9]{4,6}[A-Z]?"))) null else StockInfo(code, name, e.str("industry_category").orEmpty(), board = boardLabel(e.str("type")))
            }.distinctBy { it.code }.takeIf { it.size > 500 }
        }.getOrNull()?.let { return it }
        // 備援：證交所（上市）＋櫃買中心（上櫃）
        val out = ArrayList<StockInfo>()
        runCatching {
            (Http.getJson("https://openapi.twse.com.tw/v1/exchangeReport/STOCK_DAY_ALL") as? JsonArray)?.forEach { e ->
                val c = e.str("Code") ?: return@forEach; val n = e.str("Name") ?: return@forEach
                out += StockInfo(c.trim(), n.trim(), board = "TWSE")
            }
        }
        runCatching {
            (Http.getJson("https://www.tpex.org.tw/openapi/v1/tpex_mainboard_daily_close_quotes") as? JsonArray)?.forEach { e ->
                val c = e.str("SecuritiesCompanyCode") ?: return@forEach; val n = e.str("CompanyName") ?: return@forEach
                out += StockInfo(c.trim(), n.trim(), board = "TPEx")
            }
        }
        return out.filter { it.code.matches(Regex("[0-9]{4,6}[A-Z]?")) }.distinctBy { it.code }.takeIf { it.isNotEmpty() }
    }

    /** 用代號或名稱（部分文字也可以）查股票；代號完全相同、名稱開頭相同的排前面。 */
    suspend fun search(context: Context, query: String, limit: Int = 30): List<StockInfo> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val list = stockList(context)
        return list.filter { it.code.startsWith(q, true) || it.name.contains(q, true) }
            .sortedWith(compareBy<StockInfo>({ it.code != q && it.name != q }, { !it.code.startsWith(q) && !it.name.startsWith(q) }, { it.code.length }, { it.code }))
            .take(limit)
    }

    /** 美股搜尋（Yahoo Finance）：代號或英文名稱，只列股票與 ETF。 */
    suspend fun searchUs(query: String, limit: Int = 15): List<StockInfo> {
        val q = query.trim()
        if (q.isEmpty() || q.none { it.isLetter() && it.code < 128 }) return emptyList()
        return runCatching {
            val root = Http.getJson("https://query2.finance.yahoo.com/v1/finance/search?q=${java.net.URLEncoder.encode(q, "UTF-8")}&quotesCount=$limit&newsCount=0", quick = true)
            (root.obj("quotes") as? JsonArray)?.mapNotNull { e ->
                val sym = e.str("symbol") ?: return@mapNotNull null
                val type = e.str("quoteType").orEmpty()
                val exch = e.str("exchange").orEmpty()
                // 只要美國交易所的股票、ETF（不含 .TW 等外國代號）
                if (type !in setOf("EQUITY", "ETF") || sym.contains('.') || exch !in setOf("NMS", "NYQ", "NGM", "NCM", "ASE", "PCX", "BTS", "NAS", "NYS")) return@mapNotNull null
                StockInfo(sym, e.str("shortname") ?: e.str("longname") ?: sym, if (type == "ETF") "美股 ETF" else "美股", us = true, marketCode = "US")
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    /** 跨市場即時搜尋：支援台股（TWSE/TPEX）、美股（US）、日股（.T）與韓股（.KS/.KQ）。 */
    suspend fun searchGlobal(context: Context, query: String, limit: Int = 20): List<StockInfo> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val localTw = runCatching { search(context, q, limit = 12) }.getOrDefault(emptyList())
            .map { it.copy(marketCode = "TW") }
        val yahooMatches = runCatching {
            val encoded = java.net.URLEncoder.encode(q, "UTF-8")
            val root = Http.getJson(
                "https://query2.finance.yahoo.com/v1/finance/search?q=$encoded&quotesCount=20&newsCount=0",
                quick = true,
            )
            (root.obj("quotes") as? JsonArray)?.mapNotNull { e ->
                val sym = e.str("symbol")?.uppercase() ?: return@mapNotNull null
                val type = e.str("quoteType").orEmpty()
                if (type !in setOf("EQUITY", "ETF")) return@mapNotNull null
                val exch = e.str("exchange").orEmpty().uppercase()
                val dispName = e.str("shortname") ?: e.str("longname") ?: sym
                val mkt = when {
                    sym.endsWith(".TW") || sym.endsWith(".TWO") -> "TW"
                    sym.endsWith(".T") || exch in setOf("JPX", "TYO") -> "JP"
                    sym.endsWith(".KS") || sym.endsWith(".KQ") || exch in setOf("KSC", "KOE") -> "KR"
                    !sym.contains('.') && exch in setOf("NMS", "NYQ", "NGM", "NCM", "ASE", "PCX", "BTS", "NAS", "NYS") -> "US"
                    else -> return@mapNotNull null
                }
                val cleanCode = if (mkt == "TW") sym.substringBefore('.') else sym
                val indLabel = when (mkt) {
                    "TW" -> if (type == "ETF") "台股 ETF" else "台股"
                    "JP" -> if (type == "ETF") "日股 ETF" else "日股"
                    "KR" -> if (type == "ETF") "韓股 ETF" else "韓股"
                    else -> if (type == "ETF") "美股 ETF" else "美股"
                }
                StockInfo(cleanCode, dispName, indLabel, us = mkt != "TW", marketCode = mkt)
            }.orEmpty()
        }.getOrDefault(emptyList())
        (localTw + yahooMatches)
            .distinctBy { it.code.uppercase() }
            .take(limit)
    }

    /** 已載入的股票清單（沒有時為空）。 */
    fun cached(): List<StockInfo> = stocks.orEmpty()

    /** 代號 → 名稱（清單已載入時才有）。 */
    fun nameOf(code: String): String? = stocks?.firstOrNull { it.code == code }?.name

    /** 台股代號 → 掛牌市場；清單還沒載入或查不到時只寫「TW」，不猜。 */
    fun boardOf(code: String): String = stocks?.firstOrNull { it.code == code }?.board?.ifBlank { null } ?: "TW"

    internal fun boardLabel(type: String?): String = when (type?.lowercase()) {
        "twse" -> "TWSE"
        "tpex" -> "TPEx"
        "emerging" -> "ESB"
        else -> ""
    }

    /** 兩個字的股票名稱裡，常當一般詞彙出現的（不當成提到這檔股票）。 */
    private val generic = setOf("台灣", "中華", "全球", "國際", "世界", "亞洲", "中國", "美國", "日本", "第一", "開發", "合作", "聯合", "大眾", "新興", "華夏", "光明", "永續", "未來", "大量")
    /** 金控常見簡稱：「中信銀」「國泰人壽」「富邦證」都算「中信金」「國泰金」「富邦金」。 */
    private val finSuffix = listOf("銀", "金控", "人壽", "證", "產險", "投信")

    /**
     * 從文字找出提到的台股代號：直接寫代號、完整名稱，或金控簡稱；依文字中出現的先後排序。
     * 新聞標註與 AI 回覆都用這個，讓「中信銀奪獎」也能連到 2891 中信金。
     */
    fun codesIn(text: String, max: Int = 8): List<String> {
        if (text.isBlank()) return emptyList()
        val list = stocks.orEmpty().filter { !it.us && it.code.matches(Regex("[1-9][0-9]{3}")) }
        val hits = HashMap<String, Int>()
        Regex("(?<![0-9])([1-9][0-9]{3})(?![0-9])").findAll(text).forEach { m ->
            if (list.any { it.code == m.value }) hits.putIfAbsent(m.value, m.range.first)
        }
        for (st in list) {
            val n = st.name
            if (n.length < 2) continue
            var at = if (n.length >= 3 || n !in generic) text.indexOf(n) else -1
            if (at < 0 && n.length == 3 && n.endsWith("金") && n.take(2) !in generic) {
                at = finSuffix.map { text.indexOf(n.take(2) + it) }.filter { it >= 0 }.minOrNull() ?: -1
            }
            if (at >= 0) hits.putIfAbsent(st.code, at)
        }
        // 名稱互相包含時（「台積」與「台積電」）留下較長的
        return hits.entries.sortedBy { it.value }.map { it.key }.distinct().take(max)
    }

    /** 近 [months] 個月的月營收（舊到新），含年增率與月增率。 */
    suspend fun monthRevenue(code: String, months: Int = 25): List<MonthRevenue> {
        revenueCache[code]?.takeIf { System.currentTimeMillis() - it.first < 12 * 3600_000L }?.let { return it.second }
        val start = java.time.LocalDate.now().minusMonths(months.toLong() + 13).withDayOfMonth(1)
        val raw = runCatching {
            val root = Http.getJson("https://api.finmindtrade.com/api/v4/data?dataset=TaiwanStockMonthRevenue&data_id=$code&start_date=$start")
            (root.obj("data") as? JsonArray)?.mapNotNull { e ->
                val y = e.num("revenue_year")?.toInt() ?: return@mapNotNull null
                val m = e.num("revenue_month")?.toInt() ?: return@mapNotNull null
                val r = e.num("revenue")?.takeIf { it > 0 } ?: return@mapNotNull null
                Triple(y, m, r)
            }.orEmpty()
        }.getOrDefault(emptyList()).distinctBy { it.first * 100 + it.second }.sortedBy { it.first * 100 + it.second }
        if (raw.isEmpty()) {
            // 備援：證交所／櫃買中心公開的「每月營業收入彙總表」（只有最新一個月，含年增、月增）
            latestFromExchange(code)?.let { m -> revenueCache[code] = System.currentTimeMillis() to listOf(m); return listOf(m) }
            return revenueCache[code]?.second.orEmpty()
        }
        val byKey = raw.associate { (it.first * 100 + it.second) to it.third }
        val out = raw.mapIndexed { i, (y, m, r) ->
            val ly = byKey[(y - 1) * 100 + m]
            val prev = raw.getOrNull(i - 1)?.third
            MonthRevenue(y, m, r, ly?.let { (r / it - 1) * 100 }, prev?.let { (r / it - 1) * 100 })
        }.takeLast(months)
        revenueCache[code] = System.currentTimeMillis() to out
        return out
    }

    /** 上市、上櫃公司最新一個月營收（證交所、櫃買中心開放資料），整份表快取 12 小時。 */
    @Volatile private var exchangeTable: Pair<Long, Map<String, MonthRevenue>>? = null

    private suspend fun latestFromExchange(code: String): MonthRevenue? {
        val cached = exchangeTable?.takeIf { System.currentTimeMillis() - it.first < 12 * 3600_000L }?.second
        val table = cached ?: run {
            val map = HashMap<String, MonthRevenue>()
            for (url in listOf("https://openapi.twse.com.tw/v1/opendata/t187ap05_L", "https://www.tpex.org.tw/openapi/v1/mopsfin_t187ap05_O")) {
                runCatching {
                    (Http.getJson(url) as? JsonArray)?.forEach { e ->
                        val c = e.str("公司代號")?.trim() ?: return@forEach
                        val ym = e.str("資料年月")?.trim().orEmpty()
                        // 資料年月是民國年＋月，例如 11410
                        val y = ym.dropLast(2).toIntOrNull()?.plus(1911) ?: return@forEach
                        val m = ym.takeLast(2).toIntOrNull() ?: return@forEach
                        val rev = e.str("營業收入-當月營收")?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@forEach
                        map[c] = MonthRevenue(y, m, rev * 1000, // 單位為千元
                            e.str("營業收入-去年同月增減(%)")?.replace(",", "")?.toDoubleOrNull(),
                            e.str("營業收入-上月比較增減(%)")?.replace(",", "")?.toDoubleOrNull())
                    }
                }
            }
            if (map.isNotEmpty()) exchangeTable = System.currentTimeMillis() to map
            map
        }
        return table[code]
    }
}
