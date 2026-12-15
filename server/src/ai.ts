import type { Env } from "./index";
import type { NewsItem } from "./types";
import { DIMENSIONS, type Dimension } from "./config/dimensions";
import { localTag } from "./localTag";

export interface Usage { tokens: number; calls: number; coolingUntil: number }
export interface UsageStore {
  usageOf(day: string, model: string): Promise<Usage>;
  addUsage(day: string, model: string, tokens: number): Promise<void>;
  cool(day: string, model: string, until: number): Promise<void>;
}
export interface AiDeps { fetch: typeof fetch; now: number; usage: UsageStore }

/** 依序嘗試的模型與每日 token 上限（數值可依實際方案調整）。 */
export const MODELS: { provider: "groq" | "gemini"; model: string; dailyTokens: number }[] = [
  { provider: "groq", model: "openai/gpt-oss-20b", dailyTokens: 200_000 },
  { provider: "gemini", model: "gemini-3.5-flash-lite", dailyTokens: 1_000_000 },
];

/** 額度以 UTC 日期計算（Groq 以 UTC 重置；Gemini 實際在美西午夜，保守地以較早者為準）。 */
export const usageDay = (now: number) => new Date(now).toISOString().slice(0, 10);

/** 回覆字串 → JSON 物件；容忍 ```json 包裝與前後多餘文字。 */
export function parseLoose(text: string): unknown | null {
  const t = text.replace(/```(?:json)?/g, "").trim();
  for (const s of [t, t.slice(t.indexOf("{"), t.lastIndexOf("}") + 1)]) {
    try { const o = JSON.parse(s); if (o && typeof o === "object") return o; } catch { /* 試下一種 */ }
  }
  return null;
}

async function callOne(deps: AiDeps, provider: "groq" | "gemini", key: string, model: string, system: string, user: string, maxOut: number): Promise<Response> {
  if (provider === "groq") {
    return deps.fetch("https://api.groq.com/openai/v1/chat/completions", {
      method: "POST", headers: { "content-type": "application/json", authorization: `Bearer ${key}` },
      // gpt-oss 是推理模型：思考過程也算在 max_tokens 裡，調低推理強度並多留空間，否則輸出會是空的
      body: JSON.stringify({ model, temperature: 0.2, max_tokens: Math.min(32_768, Math.max(1024, maxOut * 4)), reasoning_effort: "low",
        response_format: { type: "json_object" },
        messages: [{ role: "system", content: system }, { role: "user", content: user }] }),
    });
  }
  return deps.fetch(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`, {
    method: "POST", headers: { "content-type": "application/json", "x-goog-api-key": key },
    body: JSON.stringify({ systemInstruction: { parts: [{ text: system }] }, contents: [{ role: "user", parts: [{ text: user }] }],
      generationConfig: { responseMimeType: "application/json", temperature: 0.2, maxOutputTokens: Math.min(maxOut, 16384) } }),
  });
}

/**
 * 每日額度分配：新聞標註與整理最多用到 70%，每日報告可用到 90%，問 AI 可用到 95%。
 * 背景整理先停下來，保留額度給使用者的提問與每日報告（過去問 AI 只能用 50%，整理卻能用 95%，提問常被擋）。
 */
export const PIPELINE_SHARE = 0.7;
export const REPORT_SHARE = 0.9;
export const ASK_SHARE = 0.95;

/** 依序試各模型；略過沒有金鑰、冷卻中或今日用量達 share（預設為新聞整理的 70%）的模型。都失敗回 null。 */
export async function chatJson(env: Env, deps: AiDeps, system: string, user: string, maxOut: number, share = PIPELINE_SHARE): Promise<unknown | null> {
  const day = usageDay(deps.now);
  for (const m of MODELS) {
    const key = m.provider === "groq" ? env.GROQ_API_KEY : env.GEMINI_API_KEY;
    if (!key) continue;
    const model = (m.provider === "groq" ? env.GROQ_MODEL : env.GEMINI_MODEL)?.trim() || m.model;
    const u = await deps.usage.usageOf(day, model);
    if (u.coolingUntil > deps.now || u.tokens >= m.dailyTokens * share) continue;
    let resp: Response;
    try { resp = await callOne(deps, m.provider, key, model, system, user, maxOut); }
    catch (e) { console.error("ai fetch failed", model, String(e)); continue; }
    if (resp.status === 429 || resp.status === 503) {
      console.warn("ai cooling", model, resp.status, (await resp.text().catch(() => "")).slice(0, 300));
      const sec = Number(resp.headers.get("Retry-After")) || 60;
      await deps.usage.cool(day, model, deps.now + sec * 1000);
      continue;
    }
    if (!resp.ok) { console.warn("ai status", model, resp.status, (await resp.text().catch(() => "")).slice(0, 300)); continue; }
    let body: any;
    try { body = await resp.json(); } catch { continue; }
    const content: string = m.provider === "groq" ? body?.choices?.[0]?.message?.content ?? ""
      : (body?.candidates?.[0]?.content?.parts ?? []).filter((p: any) => !p.thought).map((p: any) => p.text ?? "").join("");
    const tokens = Number(m.provider === "groq" ? body?.usage?.total_tokens : body?.usageMetadata?.totalTokenCount)
      || Math.ceil((system.length + user.length + content.length) / 2);
    await deps.usage.addUsage(day, model, tokens);
    const parsed = parseLoose(content);
    if (parsed) return parsed;
  }
  return null;
}

function headTail(text: string, n = 200): string {
  const t = text.replace(/\s+/g, " ").trim();
  return t.length <= n * 2 + 10 ? t : `${t.slice(0, n)} … ${t.slice(-n)}`;
}

const TAG_SYSTEM = (known: string[]) =>
  "你是台股新聞標註員。逐則判斷：相關的台股代號（4～6 碼，只填你確定的，例如台積電 2330；不確定就空陣列）、" +
  "題材請依內容自行歸納成簡短名稱，不得套用固定題材清單；題材必須是產業或投資概念，" +
  "大盤漲跌、外資買賣、總體經濟、利率匯率、政策這類市場新聞一律標成「大盤」或「總經」；對相關台股的多空 m（-2 大利空、-1 利空、0 中性、1 利多、2 大利多）、" +
  "重要性 p（1～5，5 是會影響大盤或主流題材的重大消息，一般個股新聞 2～3，業配與無關新聞 1）；p 為 4 以上時用 n 寫 20 字內重點。" +
  `面向 d：這則新聞反映的世界驅動力，只能從「${DIMENSIONS.join("、")}」選 1～3 個。` +
  "社會、政治、氣候事件即使沒有財經字眼，也依它對經濟的可能影響給重要性。英文新聞的 t 與 n 一律用繁體中文。" +
  "內容標成「title」時不得假設你已讀到正文；僅依輸入內容判斷。逐筆都要輸出，不能省略。" +
  "只回 JSON：{\"r\": [{\"i\": 編號, \"s\": [代號], \"t\": 題材, \"m\": 數字, \"p\": 數字, \"n\": 字串或空, \"d\": [面向]}]}" +
  (known.length ? `已經用過的題材名稱（不是固定清單）：${known.join("、")}。屬於其中某個題材時請用完全相同的名稱；都不合適才自己歸納新的簡短名稱（6 字內）。` : "");

const CODE = /^[0-9]{4,6}[A-Z]?$/;
const clamp = (v: unknown, lo: number, hi: number, dflt: number) => {
  const n = Math.round(Number(v));
  return Number.isFinite(n) ? Math.min(hi, Math.max(lo, n)) : dflt;
};

/** 一批新聞送 AI 標註；回 id → 標註欄位。AI 完全沒有回覆時回 null。 */
export async function tagBatch(env: Env, deps: AiDeps, items: NewsItem[], known: string[]): Promise<Map<string, Partial<NewsItem>> | null> {
  const user = items.map((it, i) => `${i}. [${it.contentLevel}] ${it.title}` + (it.content ? `\n來源內容：${headTail(it.content)}` : "")).join("\n\n");
  const r: any = await chatJson(env, deps, TAG_SYSTEM(known), user, 40 * items.length + 200);
  if (!r || !Array.isArray(r.r)) return null;
  const out = new Map<string, Partial<NewsItem>>();
  for (const o of r.r) {
    const it = items[Math.round(Number(o?.i))];
    if (!it) continue;
    const dims = (Array.isArray(o.d) ? o.d : []).filter((d: unknown): d is Dimension => DIMENSIONS.includes(d as Dimension));
    out.set(it.id, {
      symbols: [...new Set((Array.isArray(o.s) ? o.s : []).map((s: unknown) => String(s).trim()).filter((s: string) => CODE.test(s)))].slice(0, 5) as string[],
      theme: String(o.t ?? "").slice(0, 40) || "其他",
      sentiment: clamp(o.m, -2, 2, 0), importance: clamp(o.p, 1, 5, 1), note: String(o.n ?? "").slice(0, 40),
      dims: dims.length ? dims.slice(0, 3) : ["金融市場"],
    });
  }
  return out;
}

/** 每批最多 20 則、約 5000 字（Groq 每分鐘 token 限制）。 */
export const BATCH = 20, BATCH_CHARS = 5000;

/** 標一批：AI 沒回覆時整批用關鍵字標註；AI 漏回的那則 tries+1，滿 3 次改用關鍵字。 */
export async function pickTagBatch(env: Env, deps: AiDeps, pending: NewsItem[], known: string[]): Promise<NewsItem[]> {
  const batch: NewsItem[] = [];
  let chars = 0;
  for (const it of pending) {
    const len = it.title.length + Math.min(it.content.length, 410) + 20;
    if (batch.length >= BATCH || (batch.length > 0 && chars + len > BATCH_CHARS)) break;
    batch.push(it); chars += len;
  }
  const tags = await tagBatch(env, deps, batch, known);
  if (!tags) return batch.map(localTag);
  return batch.map(i => {
    const t = tags.get(i.id);
    // 原有代號（例如官方訊息的公司代號）保留，再加上 AI 標的
    if (t) return { ...i, ...t, symbols: [...new Set([...i.symbols, ...(t.symbols ?? [])])].slice(0, 6), tagged: true, local: false };
    const tries = i.tries + 1;
    return tries >= 3 ? localTag({ ...i, tries }) : { ...i, tries };
  });
}
