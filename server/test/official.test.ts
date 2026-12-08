import { officialItems, markOfficial } from "../src/official";
import { item, T } from "./helpers";

it("民國日期與時間轉成台北時間", async () => {
  const [i] = await officialItems([{ "發言日期": "1151207", "發言時間": "83010", "公司代號": "1909", "公司名稱": "榮成",
    "主旨 ": "公告11月自結損益", "說明": "1.事實發生日…" }], "twse");
  expect(i.epochSec).toBe(Date.UTC(2026, 11, 7, 0, 30, 10) / 1000);
  expect(i.symbols).toEqual(["1909"]);
  expect(i.title).toBe("榮成：公告11月自結損益");
  expect(i.tier).toBe(1);
  expect(i.official).toBe(true);
  expect(i.contentLevel).toBe("正文");
  expect(i.source).toBe("公開資訊觀測站");
});

it("櫃買欄位名稱也能讀，主旨換行壓成一行", async () => {
  const [i] = await officialItems([{ "發言日期": "1151206", "發言時間": "140003", "SecuritiesCompanyCode": "3489", "CompanyName": "長耀地產",
    "主旨": "公告更名 \r\n「長耀地產」", "說明": "" }], "tpex");
  expect(i.symbols).toEqual(["3489"]);
  expect(i.title).toBe("長耀地產：公告更名 「長耀地產」");
  expect(i.epochSec).toBe(Date.UTC(2026, 11, 6, 6, 0, 3) / 1000);
});

it("缺代號或日期的列略過", async () => {
  expect(await officialItems([{ "公司名稱": "x" }, null, "bad"], "twse")).toEqual([]);
});

it("內容最多 400 字", async () => {
  const [i] = await officialItems([{ "發言日期": "1151207", "發言時間": "90000", "公司代號": "2330", "公司名稱": "台積電", "主旨": "s", "說明": "字".repeat(900) }], "twse");
  expect(i.content.length).toBe(400);
});

it("同代號一天內的新聞標官方證實", () => {
  const out = markOfficial([item({ symbols: ["1909"], epochSec: T })], [item({ symbols: ["1909"], epochSec: T + 3600, tier: 1 })]);
  expect(out[0].official).toBe(true);
});

it("超過一天不標", () => {
  const out = markOfficial([item({ symbols: ["1909"], epochSec: T })], [item({ symbols: ["1909"], epochSec: T + 200000, tier: 1 })]);
  expect(out[0].official).toBe(false);
});

it("不同代號不標", () => {
  const out = markOfficial([item({ symbols: ["2330"], epochSec: T })], [item({ symbols: ["1909"], epochSec: T, tier: 1 })]);
  expect(out[0].official).toBe(false);
});
