/** 八大面向：新聞描述的是世界的哪一種驅動力（規格 §7.3.2 第二層）。 */
export const DIMENSIONS = ["地緣政治", "政策法規", "總體經濟", "產業與科技", "能源與氣候", "社會與人口", "消費與勞動", "金融市場"] as const;
export type Dimension = typeof DIMENSIONS[number];

/** AI 額度不足時的關鍵字標註用（中英文）。 */
export const DIMENSION_KEYWORDS: Record<Dimension, string[]> = {
  "地緣政治": ["戰爭", "衝突", "制裁", "台海", "選舉", "外交", "軍演", "美中", "俄烏", "中東", "war", "sanction", "election", "geopolit", "military"],
  "政策法規": ["政策", "法案", "立法", "監管", "金管會", "補助", "稅", "關稅", "禁令", "policy", "regulat", "tariff", "bill", "law"],
  "總體經濟": ["央行", "利率", "升息", "降息", "通膨", "CPI", "GDP", "PMI", "景氣", "聯準會", "Fed", "inflation", "interest rate", "recession", "economy"],
  "產業與科技": ["半導體", "晶片", "AI", "伺服器", "供應鏈", "電動車", "製程", "營收", "產能", "semiconductor", "chip", "supply chain", "technology", "earnings"],
  "能源與氣候": ["油價", "原油", "電價", "天然氣", "綠能", "颱風", "地震", "乾旱", "碳", "oil", "energy", "climate", "OPEC", "earthquake", "drought"],
  "社會與人口": ["人口", "少子化", "高齡", "移民", "罷工", "疫情", "治安", "教育", "population", "aging", "strike", "pandemic", "migration"],
  "消費與勞動": ["消費", "零售", "薪資", "就業", "失業", "缺工", "百貨", "餐飲", "consumer", "retail", "wage", "jobs", "unemployment", "labor"],
  "金融市場": ["台股", "美股", "大盤", "外資", "匯率", "債券", "殖利率", "ETF", "股市", "stocks", "bond", "yield", "market", "currency", "Nasdaq"],
};
