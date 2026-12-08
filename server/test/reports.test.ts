import { describe, expect, it } from "vitest";
import { handleAdmin, handleReport, type Report, type ReportStore } from "../src/reports";
import { env } from "./fakes";

class MemReports implements ReportStore {
  rows: Report[] = [];
  async add(r: Omit<Report, "id" | "count" | "status" | "created">, now: number) {
    const hit = this.rows.find(x => x.pkg === r.pkg && x.title === r.title && x.text === r.text && x.direction === r.direction);
    if (hit) hit.count++; else this.rows.push({ ...r, id: this.rows.length + 1, count: 1, status: "pending", created: now });
  }
  async list(status: string) { return this.rows.filter(r => r.status === status); }
  async setStatus(id: number, status: string) { const r = this.rows.find(x => x.id === id); if (!r) return false; r.status = status; return true; }
}

const e = { ...env, ADMIN_TOKEN: "s3cret-admin-token" };
const deps = (store = new MemReports()) => ({ store, now: 1000, verify: async (t: string) => (t === "good" ? "user-1" : null) });
const body = { pkg: "com.cathay.mybank", title: "國泰世華", text: "末四碼{digits}消費新臺幣{amount}，商店：{text}", direction: "expense" };
const post = (b: unknown, token = "good") => new Request("https://api.enwei.org/v1/report", {
  method: "POST", headers: { authorization: `Bearer ${token}` }, body: typeof b === "string" ? b : JSON.stringify(b) });

describe("handleReport", () => {
  it("reportStoredAsPending", async () => {
    const d = deps();
    expect((await handleReport(post(body), e, d)).status).toBe(202);
    expect(d.store.rows).toEqual([{ ...body, id: 1, count: 1, status: "pending", created: 1000 }]);
    expect(JSON.stringify(d.store.rows)).not.toContain("user-1");
  });

  it("repeatReportCounts", async () => {
    const d = deps();
    await handleReport(post(body), e, d);
    await handleReport(post(body), e, d);
    expect(d.store.rows.map(r => r.count)).toEqual([2]);
  });

  it("needs sign-in", async () => {
    const d = deps();
    expect((await handleReport(post(body, "bad"), e, d)).status).toBe(401);
    expect(d.store.rows.length).toBe(0);
  });

  it("reportRejectsMalformed", async () => {
    const d = deps();
    for (const b of ["x", { ...body, pkg: "a b" }, { ...body, title: "t".repeat(101) }, { ...body, text: "t".repeat(401) },
      { ...body, direction: "gift" }, { ...body, text: "末四碼1234消費" }, { ...body, text: "消費 NT$5" }, { ...body, text: "" }]) {
      expect((await handleReport(post(b), e, d)).status).toBe(400);
    }
    expect(d.store.rows.length).toBe(0);
  });
});

describe("handleAdmin", () => {
  const admin = (path: string, init: RequestInit = {}, token = "s3cret-admin-token") =>
    new Request(`https://api.enwei.org${path}`, { ...init, headers: { authorization: `Bearer ${token}` } });

  it("adminNeedsToken", async () => {
    const d = deps();
    expect((await handleAdmin(admin("/v1/admin/reports?status=pending", {}, "wrong"), e, d)).status).toBe(401);
    expect((await handleAdmin(admin("/v1/admin/reports?status=pending"), { ...env }, d)).status).toBe(401);
  });

  it("adminApproves", async () => {
    const d = deps();
    await handleReport(post(body), e, d);
    const list = await handleAdmin(admin("/v1/admin/reports?status=pending"), e, d);
    expect(((await list.json()) as { reports: Report[] }).reports.length).toBe(1);
    const r = await handleAdmin(admin("/v1/admin/reports/1", { method: "POST", body: JSON.stringify({ status: "approved" }) }), e, d);
    expect(r.status).toBe(200);
    expect(d.store.rows[0].status).toBe("approved");
    expect((await handleAdmin(admin("/v1/admin/reports/9", { method: "POST", body: JSON.stringify({ status: "approved" }) }), e, d)).status).toBe(404);
    expect((await handleAdmin(admin("/v1/admin/reports/1", { method: "POST", body: JSON.stringify({ status: "live" }) }), e, d)).status).toBe(400);
  });
});

describe("report limits", () => {
  it("reportsCappedPerDay", async () => {
    const counts = new Map<string, number>();
    const d = { ...deps(), limit: { take: async (h: string, day: string, n: number) => {
      const k = h + day; const c = counts.get(k) ?? 0; if (c >= n) return false; counts.set(k, c + 1); return true; } } };
    for (let i = 0; i < 20; i++) expect((await handleReport(post({ ...body, title: "t" + "x".repeat(i) }), e, d)).status).toBe(202);
    expect((await handleReport(post({ ...body, title: "another" }), e, d)).status).toBe(429);
  });

  it("fullWidthDigitsAndEmailsAreRejected", async () => {
    const d = deps();
    for (const t of ["末四碼１２３４消費", "寄至 a.b@example.com"]) expect((await handleReport(post({ ...body, text: t }), e, d)).status).toBe(400);
  });
});
