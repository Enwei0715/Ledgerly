/**
 * GitHub Actions 每月執行：把 osmium 匯出的 OpenStreetMap 店家（geojsonseq）轉成商店地圖。
 * 用法：npx vite-node scripts/places.ts -- <places.geojsonseq> <輸出資料夾>
 * 產生 tw.tsv.gz 與 index.json；檔案過大或店家過少（資料來源損壞）時以錯誤結束，不取代線上的地圖。
 */
import { createReadStream, mkdirSync, writeFileSync } from "node:fs";
import { createInterface } from "node:readline";
import { gzipSync } from "node:zlib";
import { createHash } from "node:crypto";
import { join } from "node:path";
import { buildLines, cellKey, checkBuild } from "../src/places";

const [input, outDir] = process.argv.slice(2).filter(a => a !== "--");
if (!input || !outDir) { console.error("usage: places.ts <in.geojsonseq> <out-dir>"); process.exit(2); }

const lines: string[] = [];
const records = createInterface({ input: createReadStream(input, "utf8"), crlfDelay: Infinity });
for await (const line of buildLines(records)) lines.push(line);
lines.sort((a, b) => cellKey(a) - cellKey(b));

const gz = gzipSync(Buffer.from(lines.join("\n") + "\n", "utf8"), { level: 9 });
const problem = checkBuild(gz.length, lines.length);
if (problem) { console.error(problem); process.exit(1); }

mkdirSync(outDir, { recursive: true });
writeFileSync(join(outDir, "tw.tsv.gz"), gz);
const index = {
  schema: 1,
  updatedAt: new Date().toISOString(),
  sha256: createHash("sha256").update(gz).digest("hex"),
  bytes: gz.length,
  count: lines.length,
};
writeFileSync(join(outDir, "index.json"), JSON.stringify(index));
console.log(`stores ${lines.length}, ${gz.length} bytes`);
