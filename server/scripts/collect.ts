/**
 * GitHub Actions 每小時執行：抓 Google 新聞，產生寫入 D1 收件匣的 SQL。
 * 用法：npx vite-node scripts/collect.ts -- <輸出 SQL 路徑>
 * 沒有任何新聞時不產生檔案；所有查詢都失敗時以錯誤結束，讓 Actions 顯示失敗。
 */
import { writeFileSync } from "node:fs";
import { QUERIES } from "../src/config/queries";
import { collectAll, inboxChunks, inboxSql } from "../src/collect";

const out = process.argv.slice(2).filter(a => a !== "--")[0];
if (!out) { console.error("usage: collect.ts <out.sql>"); process.exit(2); }

const { items, ok, failed } = await collectAll((input, init) => fetch(input, init), QUERIES);
console.log(`queries ok ${ok}/${QUERIES.length}, items ${items.length}`);
for (const f of failed) console.log(`failed: ${f}`);
if (ok === 0) { console.error("all queries failed"); process.exit(1); }
if (items.length) {
  const chunks = inboxChunks(items);
  writeFileSync(out, inboxSql(chunks, Date.now()), "utf8");
  console.log(`wrote ${chunks.length} inbox rows to ${out}`);
}
