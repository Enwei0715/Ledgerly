import { tick } from "./pipeline";
import { googleKeys, verifyIdToken } from "./auth";
import { D1Counter, handleChat } from "./ask";
import { D1Store } from "./d1store";
import { D1Reports, handleAdmin, handleReport } from "./reports";
import { handlePlaces } from "./placesProxy";

/** 帳理共用伺服器：Cron 每 5 分鐘推進一步新聞整理；HTTP 處理健康檢查、問 AI、Google 地點查詢、格式回報與管理 API（api.enwei.org）。 */
export interface Env {
  DB: D1Database;
  PUBLIC: R2Bucket;
  GROQ_API_KEY?: string;
  GEMINI_API_KEY?: string;
  GROQ_MODEL?: string;
  GEMINI_MODEL?: string;
  /** Google Places API 金鑰（wrangler secret，僅在登入 + 雙重限額內由伺服器代為呼叫） */
  GOOGLE_PLACES_API_KEY?: string;
  /** Firebase 專案 ID：驗證 App 的 Google 登入 */
  FIREBASE_PROJECT_ID?: string;
  /** 管理 API 的權杖（wrangler secret） */
  ADMIN_TOKEN?: string;
  /** 問 AI 每人每日上限，預設 20 */
  ASK_DAILY_LIMIT?: string;
  /** Google 地點查詢每人每日上限，預設 5 */
  PLACES_DAILY_LIMIT?: string;
  /** Google 地點查詢全站每月總上限（低於免費額度 5000），預設 4000 */
  PLACES_MONTHLY_LIMIT?: string;
}

/** HTTP 依賴：測試時換成假的 */
export interface HttpDeps { fetch: typeof fetch; now: number; keys: () => Promise<JsonWebKey[]> }

let liveKeys: (() => Promise<JsonWebKey[]>) | null = null;
function liveDeps(): HttpDeps {
  liveKeys ??= googleKeys((input, init) => fetch(input, init));
  return { fetch: (input, init) => fetch(input, init), now: Date.now(), keys: liveKeys };
}

export async function handleFetch(req: Request, env?: Env, deps?: HttpDeps, ctx?: ExecutionContext): Promise<Response> {
  const path = new URL(req.url).pathname;
  if (path === "/health") return new Response("ok");
  if (!env) return new Response("not found", { status: 404 });
  const d = deps ?? liveDeps();
  const verify = (t: string) => verifyIdToken(t, env.FIREBASE_PROJECT_ID ?? "", d.now, d.keys);
  if (path === "/v1/chat") {
    const store = new D1Store(env.DB);
    return handleChat(req, env, { ai: { fetch: d.fetch, now: d.now, usage: store }, counter: new D1Counter(env.DB),
      now: d.now, verify, news: s => store.recent(s) });
  }
  if (path === "/v1/places") {
    return handlePlaces(req, env, {
      fetch: d.fetch,
      counter: new D1Counter(env.DB),
      now: d.now,
      verify,
      r2: env.PUBLIC,
      waitUntil: ctx ? p => ctx.waitUntil(p) : undefined,
    });
  }
  const reports = { store: new D1Reports(env.DB), now: d.now, verify, limit: new D1Counter(env.DB) };
  if (path === "/v1/report") return handleReport(req, env, reports);
  if (path.startsWith("/v1/admin/")) return handleAdmin(req, env, reports);
  return new Response("not found", { status: 404 });
}

export default {
  fetch(req: Request, env: Env, ctx: ExecutionContext): Promise<Response> { return handleFetch(req, env, undefined, ctx); },
  async scheduled(_e: ScheduledController, env: Env, ctx: ExecutionContext): Promise<void> {
    ctx.waitUntil(tick(env, Date.now()));
  },
};
