import type { Dimension } from "./config/dimensions";
import type { Lang } from "./config/sources";

/** 內容範圍；與 App 的 NewsItem.contentLevel 相同寫法。 */
export type ContentLevel = "正文" | "摘要" | "title";

export interface Headline {
  title: string; content: string; contentLevel: ContentLevel;
  source: string; sourceUrl: string; url: string; epochSec: number;
}

/** 一則新聞（對應 D1 items 與公開檔案 news/latest.json 的一筆）。 */
export interface NewsItem {
  id: string; title: string; content: string; contentLevel: ContentLevel;
  source: string; domain: string; url: string; lang: Lang; tier: 1 | 2;
  epochSec: number; query: string; duplicateCount: number;
  tagged: boolean; local: boolean; tries: number;
  symbols: string[]; theme: string; dims: Dimension[];
  sentiment: number; importance: number; note: string;
  official: boolean; singleSource: boolean;
}
