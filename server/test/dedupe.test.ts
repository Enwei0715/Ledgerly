import { toItems, markSingleSource, fingerprint, grams, similar } from "../src/dedupe";
import { isNoise } from "../src/filter";
import { h, item } from "./helpers";

it("非白名單來源被濾掉", async () => {
  expect(await toItems([h({ sourceUrl: "https://contentfarm.example" })], "q", "zh")).toEqual([]);
});

it("相同內容合併、累加篇數並保留較長內容", async () => {
  const items = await toItems([h({ content: "短" }), h({ content: "短" })], "q", "zh");
  expect(items).toHaveLength(1);
  expect(items[0].duplicateCount).toBe(2);
  expect(items[0].domain).toBe("money.udn.com");
  expect(items[0].tier).toBe(2);
});

it("id 取指紋前 16 碼且同內容同 id", async () => {
  const fp = await fingerprint("標題", "內容");
  expect(fp).toMatch(/^[0-9a-f]{64}$/);
  const [a] = await toItems([h({ content: "內容 X" })], "q", "zh");
  const [b] = await toItems([h({ content: "內容  x" })], "q2", "zh");
  expect(a.id).toBe(b.id);
  expect(a.id).toHaveLength(16);
});

it("地震與選舉新聞不被當雜訊", () => {
  expect(isNoise("強震衝擊半導體供應鏈")).toBe(false);
  expect(isNoise("美國大選結果牽動匯市")).toBe(false);
});

it("藝人與球賽新聞是雜訊", () => {
  expect(isNoise("藝人演唱會門票秒殺")).toBe(true);
  expect(isNoise("職棒總冠軍賽今晚開打")).toBe(true);
});

it("雜訊新聞不收", async () => {
  expect(await toItems([h({ title: "藝人演唱會門票秒殺", content: "" })], "q", "zh")).toEqual([]);
});

it("相似標題判斷", () => {
  expect(similar(grams("央行宣布升息半碼 房貸族壓力增"), grams("央行宣布升息半碼 房貸族壓力大增"))).toBe(true);
  expect(similar(grams("央行宣布升息半碼"), grams("台積電法說會釋出利多消息"))).toBe(false);
});

it("兩家媒體報導同一事件不算單一來源", () => {
  const out = markSingleSource([item({ id: "1", title: "央行宣布升息半碼 房貸族壓力增", domain: "cna.com.tw" }),
                                item({ id: "2", title: "央行宣布升息半碼 房貸族壓力大增", domain: "money.udn.com" })]);
  expect(out.every(i => !i.singleSource)).toBe(true);
});

it("只有一家報導時標單一來源", () => {
  expect(markSingleSource([item({ title: "某公司傳將併購海外大廠消息", domain: "cnyes.com" })])[0].singleSource).toBe(true);
});

it("官方公告本身不標單一來源", () => {
  expect(markSingleSource([item({ title: "榮成：公告11月自結損益", domain: "mops.twse.com.tw", tier: 1 })])[0].singleSource).toBe(false);
});

it("同一網域報導兩次仍是單一來源", () => {
  const out = markSingleSource([item({ id: "1", title: "央行宣布升息半碼 房貸族壓力增", domain: "cnyes.com" }),
                                item({ id: "2", title: "央行宣布升息半碼 房貸族壓力大增", domain: "cnyes.com" })]);
  expect(out.every(i => i.singleSource)).toBe(true);
});

it("1500 則新聞分群夠快（免費方案 CPU 限制）", () => {
  // 接近真實標題的用字量：約 1500 個常用漢字，每則 18 字；另有 1/5 是同一事件的改寫
  let seed = 7; const rnd = () => (seed = (seed * 1103515245 + 12345) % 2147483648) / 2147483648;
  const ch = () => String.fromCharCode(0x4e00 + Math.floor(rnd() * 1500));
  const many = Array.from({ length: 1500 }, (_, k) => item({ id: String(k), domain: k % 2 ? "cna.com.tw" : "cnyes.com",
    title: k % 5 === 0 && k > 0 ? "央行宣布升息半碼房貸族壓力增" + ch() + ch() : Array.from({ length: 18 }, ch).join("") }));
  // 取 3 次中最快的一次，避免和其他測試並行時的干擾
  const times = [0, 1, 2].map(() => { const t0 = performance.now(); markSingleSource(many); return performance.now() - t0; });
  expect(Math.min(...times)).toBeLessThan(60);
});

it("大事件被 60 篇報導時不標單一來源", () => {
  const many = Array.from({ length: 60 }, (_, k) => item({ id: String(k), domain: k % 2 ? "cna.com.tw" : "cnyes.com",
    title: `央行宣布升息半碼 房貸族壓力增${"一二三四五六七八九十"[k % 10]}` }));
  expect(markSingleSource(many).filter(i => i.singleSource)).toHaveLength(0);
});
