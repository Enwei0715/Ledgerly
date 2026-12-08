import { publish, MemoryBucket, latestItems } from "../src/publish";
import { MemoryStore } from "../src/store";
import { contentHash } from "../src/digest";
import { item } from "./helpers";

const NOW = Date.UTC(2026, 11, 7, 2);
const NOW_SEC = NOW / 1000;

function seeded(n2 = 3, n1 = 1): MemoryStore {
  const s = new MemoryStore();
  for (let k = 0; k < n2; k++) s.items.set("n" + k, item({ id: "n" + k, epochSec: NOW_SEC - k * 60, importance: (k % 5) + 1, tagged: true }));
  for (let k = 0; k < n1; k++) s.items.set("o" + k, item({ id: "o" + k, tier: 1, epochSec: NOW_SEC - k * 60, tagged: true }));
  s.items.set("n0", { ...s.items.get("n0")!, theme: "半導體" });
  s.items.set("old", item({ id: "old", epochSec: NOW_SEC - 3 * 86400 }));
  s.digestMap.set("2026-12-07|半導體", { key: "2026-12-07|半導體", day: "2026-12-07", theme: "半導體", count: 1, contentHash: contentHash(["n0"]), updatedAt: NOW,
    points: [{ text: "重點", symbols: [], sentiment: 0, count: 1, sourceIds: ["n0"] }] });
  s.reports.set("2026-12-07", { day: "2026-12-07", summary: "s", outlook: "盤整", themes: [], keyNews: [], overview: [], createdAt: NOW });
  return s;
}
const read = async (b: MemoryBucket, k: string) => JSON.parse((await b.get(k))!);

it("寫出新聞、重點、報告與 manifest", async () => {
  const b = new MemoryBucket();
  const paths = await publish(seeded(), b, NOW);
  expect(paths.sort()).toEqual(["dict/merchants.json", "manifest.json", "news/digest/2026-12-07.json", "news/latest.json", "news/report/2026-12-07.json", "rules/notify.json"]);
  const m = await read(b, "manifest.json");
  expect(m.schema).toBe(1);
  expect(m.files.map((f: any) => f.path).sort()).toEqual(paths.filter(p => p !== "manifest.json").sort());
  expect(m.files[0].sha256).toMatch(/^[0-9a-f]{64}$/);
  expect(b.meta.get("manifest.json")!.cacheControl).toBe("public, max-age=60");
  expect(b.meta.get("news/latest.json")!.cacheControl).toBe("public, max-age=300");
  expect(b.meta.get("news/latest.json")!.contentType).toBe("application/json; charset=utf-8");
});

it("latest 只含 48 小時內、依時間新到舊", async () => {
  const b = new MemoryBucket();
  await publish(seeded(), b, NOW);
  const l = await read(b, "news/latest.json");
  expect(l.schema).toBe(1);
  expect(l.items.map((i: any) => i.id)).not.toContain("old");
  const t = l.items.map((i: any) => i.epochSec);
  expect([...t].sort((a, c) => c - a)).toEqual(t);
});

it("內容沒變時第二次不重寫任何檔案", async () => {
  const s = seeded(), b = new MemoryBucket();
  await publish(s, b, NOW);
  expect(await publish(s, b, NOW + 60_000)).toEqual([]);
});

it("只有新聞變動時只重寫新聞與 manifest", async () => {
  const s = seeded(), b = new MemoryBucket();
  await publish(s, b, NOW);
  s.items.set("new", item({ id: "new", epochSec: NOW_SEC }));
  expect((await publish(s, b, NOW + 60_000)).sort()).toEqual(["manifest.json", "news/latest.json"]);
  const m = await read(b, "manifest.json");
  expect(m.files.map((f: any) => f.path)).toContain("news/digest/2026-12-07.json");
});

it("latest 最多 400 則一般新聞（重要的先），官方訊息另計", async () => {
  const b = new MemoryBucket();
  await publish(seeded(450, 30), b, NOW);
  const l = await read(b, "news/latest.json");
  const general = l.items.filter((i: any) => i.tier === 2);
  expect(general).toHaveLength(400);
  expect(general.filter((i: any) => i.importance === 1)).toHaveLength(450 / 5 - 50);
  expect(l.items.filter((i: any) => i.tier === 1)).toHaveLength(30);
});

it("發布的新聞都已標註（未標註的先用關鍵字標註）", () => {
  const out = latestItems([item({ id: "u", tagged: false, title: "央行宣布升息半碼" })]);
  expect(out[0].tagged).toBe(true);
  expect(out[0].local).toBe(true);
  expect(out[0].theme).not.toBe("");
});

it("不發布已經沒有新聞的題材重點", async () => {
  const s = seeded();
  s.items.set("n0", { ...s.items.get("n0")!, theme: "半導體" });
  s.digestMap.set("2026-12-07|已改題材", { key: "2026-12-07|已改題材", day: "2026-12-07", theme: "已改題材", count: 1, contentHash: "x", updatedAt: NOW,
    points: [{ text: "舊", symbols: [], sentiment: 0, count: 1, sourceIds: ["gone"] }] });
  const b = new MemoryBucket();
  await publish(s, b, NOW);
  const d = await read(b, "news/digest/2026-12-07.json");
  expect(d.digests.map((x: any) => x.theme)).toEqual(["半導體"]);
});
