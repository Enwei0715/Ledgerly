import notify from "../data/notify.json";
import merchants from "../data/merchants.json";
import { publicNotify, publicMerchants } from "../src/rules";
import { publish, MemoryBucket } from "../src/publish";
import { MemoryStore } from "../src/store";

// Kotlin 端 CategoryTypes.targets 的 key；ServerRulesDataTest 會用 Kotlin 原始碼核對這份清單
const TYPE_CODES = ["subscription", "drink", "lodging", "snack", "convenience", "meal", "grocery", "drugstore", "metro", "rail", "bus", "taxi",
  "bike", "fuel", "parking", "transit_card", "clothing", "online_shop", "department", "game", "movie", "ktv", "telecom", "electricity",
  "water", "gas", "rent", "medical", "insurance", "education", "pet"];
const KINDS = ["NORMAL", "WITHDRAWAL", "TOPUP_OUT", "TOPUP_IN", "TRANSFER_OUT", "TRANSFER_IN", "CARD_PAYMENT"];

it("通知規則：id 不重複、pattern 可編譯且有 amount 群組、沒有巢狀量詞", () => {
  const rules = notify.rules as any[];
  expect(rules.length).toBeGreaterThan(5);
  expect(new Set(rules.map(r => r.id)).size).toBe(rules.length);
  for (const r of rules) {
    expect(() => new RegExp(r.pattern), r.id).not.toThrow();
    expect(r.pattern, r.id).toContain("(?<amount>");
    expect(/\([^)]*[+*]\)[+*{]/.test(r.pattern), r.id).toBe(false);
    expect(["EXPENSE", "INCOME"], r.id).toContain(r.type);
    expect(KINDS, r.id).toContain(r.kind);
    expect(r.samples.length, r.id).toBeGreaterThan(0);
    expect(r.pkgs.length, r.id).toBeGreaterThan(0);
    for (const p of r.pkgs) expect(p, r.id).not.toBe("");
  }
});

it("商家字典：type 在類型代碼清單內，keys 不空", () => {
  const list = merchants.merchants as any[];
  expect(list.length).toBeGreaterThan(100);
  for (const m of list) {
    expect(TYPE_CODES, JSON.stringify(m)).toContain(m.type);
    expect(m.keys.length).toBeGreaterThan(0);
  }
});

it("公開版不含 samples", () => {
  expect(JSON.stringify(publicNotify())).not.toContain("samples");
  expect(publicNotify().rules.length).toBe(notify.rules.length);
  expect(publicMerchants().merchants.length).toBe(merchants.merchants.length);
});

it("publish 寫出兩個檔案並列入 manifest，再發布一次不重寫", async () => {
  const b = new MemoryBucket();
  const now = Date.UTC(2026, 11, 8, 2);
  const paths = await publish(new MemoryStore(), b, now);
  expect(paths).toContain("rules/notify.json");
  expect(paths).toContain("dict/merchants.json");
  const m = JSON.parse((await b.get("manifest.json"))!);
  expect(m.files.map((f: any) => f.path)).toEqual(expect.arrayContaining(["rules/notify.json", "dict/merchants.json"]));
  const n = JSON.parse((await b.get("rules/notify.json"))!);
  expect(n.schema).toBe(1);
  expect(n.updatedAt).toBe(new Date(now).toISOString());
  expect(JSON.stringify(n)).not.toContain("samples");
  expect(b.meta.get("rules/notify.json")!.cacheControl).toBe("public, max-age=3600");
  expect(b.meta.get("dict/merchants.json")!.cacheControl).toBe("public, max-age=3600");
  expect(await publish(new MemoryStore(), b, now + 3600_000)).toEqual([]);
});
