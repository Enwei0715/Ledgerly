-- 通知格式回報（去識別化的範本，不記錄回報者）；開發者審核後手動寫進 rules/notify.json
CREATE TABLE format_reports (
  id INTEGER PRIMARY KEY AUTOINCREMENT, pkg TEXT NOT NULL, title TEXT NOT NULL, text TEXT NOT NULL, direction TEXT NOT NULL,
  count INTEGER NOT NULL DEFAULT 1, status TEXT NOT NULL DEFAULT 'pending', created INTEGER NOT NULL,
  UNIQUE (pkg, title, text, direction)
);
