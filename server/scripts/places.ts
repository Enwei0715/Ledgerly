/**
 * GitHub Actions 每月執行：把 osmium 匯出的 OpenStreetMap 店家（geojsonseq）轉成某個國家的商店地圖。
 * 用法：npx vite-node scripts/places.ts -- <places.geojsonseq> <輸出資料夾> <國家代碼> [最少店家數]
 * 產生 <cc>.tsv.gz 與 <cc>.json；台灣另外輸出舊版 App 讀的 index.json。
 * 檔案過大或店家過少（資料來源損壞）時以錯誤結束，不取代線上的地圖。
 */
import { createReadStream, mkdirSync, writeFileSync } from "node:fs";
import { createInterface } from "node:readline";
import { gzipSync } from "node:zlib";
import { createHash } from "node:crypto";
import { join } from "node:path";
import { bbox, buildLines, cellKey, checkBuild, MIN_COUNT } from "../src/places";

const [input, outDir, cc = "tw", minArg] = process.argv.slice(2).filter(a => a !== "--");
if (!input || !outDir || !/^[a-z-]{2,12}$/.test(cc)) { console.error("usage: places.ts <in.geojsonseq> <out-dir> <cc> [min]"); process.exit(2); }

const lines: string[] = [];
const records = createInterface({ input: createReadStream(input, "utf8"), crlfDelay: Infinity });
for await (const line of buildLines(records)) lines.push(line);
lines.sort((a, b) => cellKey(a) - cellKey(b));

const gz = gzipSync(Buffer.from(lines.join("\n") + "\n", "utf8"), { level: 9 });
const problem = checkBuild(gz.length, lines.length, minArg ? Number(minArg) : MIN_COUNT);
if (problem) { console.error(problem); process.exit(1); }

mkdirSync(outDir, { recursive: true });
writeFileSync(join(outDir, `${cc}.tsv.gz`), gz);
const index = {
  schema: 1,
  cc,
  updatedAt: new Date().toISOString(),
  sha256: createHash("sha256").update(gz).digest("hex"),
  bytes: gz.length,
  count: lines.length,
  bbox: bbox(lines),
};
writeFileSync(join(outDir, `${cc}.json`), JSON.stringify(index));
if (cc === "tw") writeFileSync(join(outDir, "index.json"), JSON.stringify(index));
console.log(`${cc}: stores ${lines.length}, ${gz.length} bytes`);
