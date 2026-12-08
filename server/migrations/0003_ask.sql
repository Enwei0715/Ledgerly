-- 問 AI 的每人每日次數（只存 uid 的雜湊與次數，不存問題或回答）
CREATE TABLE ask_usage (uid_hash TEXT NOT NULL, day TEXT NOT NULL, count INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (uid_hash, day));
