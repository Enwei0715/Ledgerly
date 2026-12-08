-- GitHub Actions 蒐集到的新聞（Cloudflare 連 Google 新聞常被拒）；Worker 下一次執行收進 items 後刪除
CREATE TABLE inbox (id INTEGER PRIMARY KEY AUTOINCREMENT, created_at INTEGER NOT NULL, body TEXT NOT NULL);
