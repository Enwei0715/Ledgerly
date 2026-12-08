import type { NewsItem } from "./types";
import { DIMENSIONS, DIMENSION_KEYWORDS, type Dimension } from "./config/dimensions";

/** 本機題材（移植 App NewsFilter.localThemes，由具體到一般）。 */
const THEMES: [string, string[]][] = [
  ["AI伺服器", ["AI伺服器", "伺服器", "輝達", "NVIDIA", "GPU", "CoWoS", "ASIC", "資料中心", "散熱", "機器人", "人工智慧"]],
  ["半導體", ["半導體", "晶圓", "晶片", "台積電", "製程", "封測", "記憶體", "DRAM", "IC設計", "矽", "semiconductor", "chip"]],
  ["電動車", ["電動車", "特斯拉", "Tesla", "車用", "電池", "充電樁"]],
  ["航運", ["航運", "貨櫃", "散裝", "運價", "航空", "海運", "shipping"]],
  ["金融", ["金控", "銀行", "壽險", "保險", "證券", "金融股", "bank"]],
  ["生技醫療", ["生技", "新藥", "醫療", "藥證", "疫苗", "臨床"]],
  ["能源原物料", ["油價", "原油", "黃金", "鋼鐵", "塑化", "原物料", "銅價", "綠能", "太陽能", "風電", "電價", "oil", "gold", "OPEC"]],
  ["房市營建", ["房市", "營建", "房價", "建商", "預售屋", "房貸"]],
  ["ETF與股利", ["ETF", "配息", "除息", "股利", "殖利率", "填息"]],
  ["財報營收", ["營收", "財報", "EPS", "獲利", "法說", "毛利", "earnings"]],
  ["匯率", ["匯率", "新台幣", "美元", "日圓", "升值", "貶值", "currency", "dollar"]],
  ["總體經濟", ["央行", "利率", "降息", "升息", "通膨", "CPI", "GDP", "PMI", "Fed", "聯準會", "景氣", "關稅", "出口", "經濟成長", "inflation", "Federal Reserve"]],
  ["美股國際", ["美股", "道瓊", "那斯達克", "標普", "費半", "華爾街", "陸股", "日股", "港股", "Wall Street", "Nasdaq"]],
  ["大盤", ["大盤", "加權", "台股", "指數", "外資", "三大法人", "成交量", "融資", "國安基金"]],
];
const UP = ["漲停", "創高", "新高", "大漲", "上修", "利多", "看好", "優於預期", "買超", "調升", "飆", "噴出", "報喜", "轉盈", "成長", "surge", "jump", "rally", "beat"];
const DOWN = ["跌停", "重挫", "大跌", "下修", "利空", "虧損", "衰退", "賣超", "調降", "不如預期", "裁員", "違約", "崩", "示警", "轉虧", "下滑", "plunge", "slump", "miss", "cut"];
const NEGATIONS: [string, string][] = [["不看好", "利空"], ["不如預期", "利空"], ["未如預期", "利空"], ["不再成長", "衰退"], ["不漲", "下滑"]];

const has = (t: string, w: string) => t.toLowerCase().includes(w.toLowerCase());

export function localSentiment(title: string): number {
  const t = NEGATIONS.reduce((acc, [a, b]) => acc.split(a).join(b), title);
  const a = UP.filter(w => has(t, w)).length, b = DOWN.filter(w => has(t, w)).length;
  return a > b ? 1 : b > a ? -1 : 0;
}

/** 依關鍵字標註（AI 額度不足時的後備）；之後 AI 可用時會重新標註（local = true）。 */
export function localTag(i: NewsItem): NewsItem {
  const text = `${i.title} ${i.content.slice(0, 200)}`;
  const theme = THEMES.find(([, ks]) => ks.some(k => has(text, k)))?.[0] ?? "其他財經";
  const dims = DIMENSIONS.filter(d => DIMENSION_KEYWORDS[d].some(k => has(text, k)));
  return { ...i, theme, dims: dims.length ? dims : ["金融市場" as Dimension], sentiment: localSentiment(i.title),
    importance: 2, tagged: true, local: true };
}
