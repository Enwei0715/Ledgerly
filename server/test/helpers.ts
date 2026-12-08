import type { Headline, NewsItem } from "../src/types";

export const T = Date.UTC(2026, 11, 7, 2) / 1000;

export function h(o: Partial<Headline> = {}): Headline {
  return { title: "央行理監事會決議利率不變", content: "央行今日宣布…", contentLevel: "摘要", source: "經濟日報",
    sourceUrl: "https://money.udn.com", url: "https://news.google.com/a", epochSec: T, ...o };
}

export function item(o: Partial<NewsItem> = {}): NewsItem {
  return { id: "a", title: "央行理監事會決議利率不變", content: "", contentLevel: "title", source: "經濟日報",
    domain: "money.udn.com", url: "", lang: "zh", tier: 2, epochSec: T, query: "q", duplicateCount: 1,
    tagged: false, local: false, tries: 0, symbols: [], theme: "", dims: [], sentiment: 0, importance: 1, note: "",
    official: false, singleSource: false, ...o };
}
