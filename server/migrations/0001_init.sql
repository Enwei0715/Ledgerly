-- 新聞（一則一列）；JSON 陣列欄位以字串存放
CREATE TABLE items (
  id TEXT PRIMARY KEY, title TEXT NOT NULL, content TEXT NOT NULL DEFAULT '', content_level TEXT NOT NULL DEFAULT 'title',
  source TEXT NOT NULL DEFAULT '', domain TEXT NOT NULL DEFAULT '', url TEXT NOT NULL DEFAULT '', lang TEXT NOT NULL DEFAULT 'zh',
  tier INTEGER NOT NULL DEFAULT 2, epoch_sec INTEGER NOT NULL, query TEXT NOT NULL DEFAULT '', duplicate_count INTEGER NOT NULL DEFAULT 1,
  tagged INTEGER NOT NULL DEFAULT 0, local INTEGER NOT NULL DEFAULT 0, tries INTEGER NOT NULL DEFAULT 0,
  symbols TEXT NOT NULL DEFAULT '[]', theme TEXT NOT NULL DEFAULT '', dims TEXT NOT NULL DEFAULT '[]',
  sentiment INTEGER NOT NULL DEFAULT 0, importance INTEGER NOT NULL DEFAULT 1, note TEXT NOT NULL DEFAULT '',
  official INTEGER NOT NULL DEFAULT 0, single_source INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX items_pending ON items(tagged, local);
CREATE INDEX items_time ON items(epoch_sec);
-- 「日期|題材」重點
CREATE TABLE digests (key TEXT PRIMARY KEY, day TEXT NOT NULL, theme TEXT NOT NULL, points TEXT NOT NULL, count INTEGER NOT NULL, content_hash TEXT NOT NULL, updated_at INTEGER NOT NULL);
-- 每日公共市場報告
CREATE TABLE reports (day TEXT PRIMARY KEY, body TEXT NOT NULL, created_at INTEGER NOT NULL);
-- 流程狀態（游標、上次執行時間、dirty）
CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT NOT NULL);
-- AI 每日用量與冷卻
CREATE TABLE ai_usage (day TEXT NOT NULL, model TEXT NOT NULL, tokens INTEGER NOT NULL DEFAULT 0, calls INTEGER NOT NULL DEFAULT 0, cooling_until INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(day, model));
