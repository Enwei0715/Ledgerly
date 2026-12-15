/**
 * 把各國的 <cc>.json 合成 countries.json：App 依此列出可下載的國家、檔案大小，並用範圍判斷使用者在哪一國。
 * 用法：npx vite-node scripts/places-catalog.ts -- <各國 json 所在資料夾> <輸出檔>
 */
import { readdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const [dir, out] = process.argv.slice(2).filter(a => a !== "--");
if (!dir || !out) { console.error("usage: places-catalog.ts <dir> <out>"); process.exit(2); }
const countries = readdirSync(dir, { recursive: true }).map(String)
  .filter(f => /(^|[\\/])[a-z-]{2,12}\.json$/.test(f) && !f.endsWith("index.json"))
  .map(f => JSON.parse(readFileSync(join(dir, f), "utf8")))
  .filter(c => c.schema === 1 && c.cc && c.sha256)
  .sort((a, b) => String(a.cc).localeCompare(String(b.cc)));
if (countries.length === 0) { console.error("no countries"); process.exit(1); }
writeFileSync(out, JSON.stringify({ schema: 1, updatedAt: new Date().toISOString(), countries }));
console.log(`catalog: ${countries.map(c => c.cc).join(", ")}`);
