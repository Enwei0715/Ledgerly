/**
 * 通知格式回報：使用者同意後，App 送出去除金額、卡號、商家與人名的格式範本。
 * 存成「待審」；開發者審核後再手動寫進 rules/notify.json（伺服器不自動產生規則）。回報不記錄是誰送的。
 */
import { bearer, uidHash } from "./auth";
import { taipeiDay } from "./holidays";
import type { Env } from "./index";

export interface Report {
  id: number; pkg: string; title: string; text: string; direction: string; count: number; status: string; created: number;
}

export interface ReportStore {
  add(r: Omit<Report, "id" | "count" | "status" | "created">, now: number): Promise<void>;
  list(status: string): Promise<Report[]>;
  setStatus(id: number, status: string): Promise<boolean>;
}

export class D1Reports implements ReportStore {
  constructor(private db: D1Database) {}
  async add(r: Omit<Report, "id" | "count" | "status" | "created">, now: number): Promise<void> {
    await this.db.prepare(
      "INSERT INTO format_reports (pkg, title, text, direction, count, status, created) VALUES (?1, ?2, ?3, ?4, 1, 'pending', ?5) " +
      "ON CONFLICT(pkg, title, text, direction) DO UPDATE SET count = count + 1").bind(r.pkg, r.title, r.text, r.direction, now).run();
  }
  async list(status: string): Promise<Report[]> {
    const r = await this.db.prepare("SELECT * FROM format_reports WHERE status = ?1 ORDER BY count DESC, id LIMIT 200").bind(status).all<Report>();
    return r.results ?? [];
  }
  async setStatus(id: number, status: string): Promise<boolean> {
    const r = await this.db.prepare("UPDATE format_reports SET status = ?1 WHERE id = ?2").bind(status, id).run();
    return (r.meta?.changes ?? 0) > 0;
  }
}

export interface ReportDeps {
  store: ReportStore; now: number; verify: (token: string) => Promise<string | null>;
  /** 每個帳號每日回報上限（與問 AI 共用計數表，鍵加 "r:" 前綴）。 */
  limit?: { take(uidHash: string, day: string, limit: number): Promise<boolean> };
}
const DAILY_REPORTS = 20;

const DIRECTIONS = new Set(["expense", "income", "transfer_out", "transfer_in"]);
const STATUSES = new Set(["pending", "approved", "rejected"]);
const PKG = /^[a-zA-Z0-9_.]{3,100}$/;
/** 去識別化的再次檢查：仍有兩位以上的數字或金額就拒收 */
const LEFTOVER = /\d{2,}|(?:NT\$|NTD|TWD|新[臺台]幣|\$)\s*\d|\d\s*元|@/i;

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json; charset=utf-8" } });

export async function handleReport(req: Request, _env: Env, d: ReportDeps): Promise<Response> {
  if (req.method !== "POST") return json(405, { error: "method not allowed" });
  const token = bearer(req);
  const uid = token ? await d.verify(token) : null;
  if (!uid) return json(401, { error: "需要登入 Google 帳號" });
  let o: Record<string, unknown>;
  try { o = (await req.json()) as Record<string, unknown>; } catch { return json(400, { error: "格式不正確" }); }
  const s = (k: string) => (typeof o?.[k] === "string" ? (o[k] as string).trim() : "");
  const r = { pkg: s("pkg"), title: s("title"), text: s("text"), direction: s("direction") };
  if (!PKG.test(r.pkg) || r.title.length > 100 || !r.text || r.text.length > 400 || !DIRECTIONS.has(r.direction) ||
    LEFTOVER.test(r.title.normalize("NFKC")) || LEFTOVER.test(r.text.normalize("NFKC"))) return json(400, { error: "格式不正確" });
  if (d.limit && !(await d.limit.take("r:" + (await uidHash(uid)), taipeiDay(Math.floor(d.now / 1000)), DAILY_REPORTS)))
    return json(429, { error: "今日的回報次數已達上限，明天再試。" });
  await d.store.add(r, d.now);
  return json(202, { ok: true });
}

/** 固定時間比較，避免從回應時間猜出權杖 */
function sameToken(a: string, b: string): boolean {
  const x = new TextEncoder().encode(a), y = new TextEncoder().encode(b);
  let diff = x.length ^ y.length;
  for (let i = 0; i < Math.max(x.length, y.length); i++) diff |= (x[i] ?? 0) ^ (y[i] ?? 0);
  return diff === 0;
}

export async function handleAdmin(req: Request, env: Env, d: ReportDeps): Promise<Response> {
  const token = bearer(req);
  if (!env.ADMIN_TOKEN || !token || !sameToken(token, env.ADMIN_TOKEN)) return json(401, { error: "unauthorized" });
  const url = new URL(req.url);
  if (req.method === "GET" && url.pathname === "/v1/admin/reports") {
    const status = url.searchParams.get("status") ?? "pending";
    if (!STATUSES.has(status)) return json(400, { error: "bad status" });
    return json(200, { reports: await d.store.list(status) });
  }
  const m = /^\/v1\/admin\/reports\/(\d+)$/.exec(url.pathname);
  if (req.method === "POST" && m) {
    let status = "";
    try { status = String(((await req.json()) as { status?: unknown }).status ?? ""); } catch { /* 下面回 400 */ }
    if (!STATUSES.has(status)) return json(400, { error: "bad status" });
    return (await d.store.setStatus(Number(m[1]), status)) ? json(200, { ok: true }) : json(404, { error: "not found" });
  }
  return json(404, { error: "not found" });
}
