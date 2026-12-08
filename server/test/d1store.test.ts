import { D1Store } from "../src/d1store";
import { item } from "./helpers";

/** 記錄每個 SQL 陳述式的假 D1（免費方案每次執行最多 50 個查詢）。 */
function fakeD1() {
  const sqls: string[] = [];
  const stmt = (sql: string): any => ({
    bind: (..._a: unknown[]) => stmt(sql),
    all: async () => ({ results: [] }), run: async () => ({}), first: async () => null,
    _sql: sql,
  });
  const db: any = {
    prepare: (sql: string) => { sqls.push(sql); return stmt(sql); },
    batch: async (list: any[]) => list.map(() => ({ results: [] })),
  };
  return { db: db as D1Database, sqls };
}

it("寫入大量新聞只用固定幾個查詢（不隨則數增加）", async () => {
  const { db, sqls } = fakeD1();
  const many = Array.from({ length: 600 }, (_, k) => item({ id: "id" + k, title: "標題" + k }));
  await new D1Store(db).addItems(many);
  expect(sqls.length).toBeLessThanOrEqual(4);
});

it("覆寫大量新聞只用固定幾個查詢", async () => {
  const { db, sqls } = fakeD1();
  await new D1Store(db).putItems(Array.from({ length: 2000 }, (_, k) => item({ id: "id" + k })));
  expect(sqls.length).toBeLessThanOrEqual(6);
});
