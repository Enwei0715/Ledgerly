import { SOURCES, type Lang } from "./sources";

export interface Query { q: string; lang: Lang }

/** 一般市場與世界驅動力查詢；收錄條件是「可能影響經濟」，不只財經字眼。 */
const BASE: Query[] = [
  { q: "台灣 股市", lang: "zh" }, { q: "台灣 財經", lang: "zh" }, { q: "全球 市場 經濟", lang: "zh" },
  { q: "地緣政治 台灣 經濟", lang: "zh" }, { q: "政策 法規 產業", lang: "zh" }, { q: "央行 利率 通膨", lang: "zh" },
  { q: "供應鏈 科技 產業", lang: "zh" }, { q: "能源 氣候 電價", lang: "zh" }, { q: "人口 社會 勞動", lang: "zh" },
  { q: "消費 零售 景氣", lang: "zh" },
  { q: "global markets", lang: "en" }, { q: "Federal Reserve", lang: "en" }, { q: "Taiwan economy", lang: "en" },
  { q: "semiconductor supply chain", lang: "en" }, { q: "oil prices OPEC", lang: "en" }, { q: "China economy", lang: "en" },
  { q: "geopolitics trade tariffs", lang: "en" },
];

/** 每個白名單網域另查一次，避免一般查詢漏掉該來源。 */
const PER_SOURCE: Query[] = SOURCES.map(s => ({ q: `site:${s.domain} ${s.lang === "zh" ? "財經" : "markets"}`, lang: s.lang }));

export const QUERIES: Query[] = [...BASE, ...PER_SOURCE];
