/**
 * 雜訊：娛樂、體育、星座、八卦這類不影響經濟的新聞。
 * 地震、天氣、選舉、社會事件屬於世界驅動力，不算雜訊（規格 §7.3.2）。
 */
const NOISE = ["藝人", "明星", "演唱會", "綜藝", "戲劇", "電影", "網紅", "緋聞", "球賽", "棒球", "籃球", "職棒", "NBA", "MLB",
  "世界盃", "奧運", "星座", "運勢", "食譜", "美食", "寵物", "八卦", "celebrity", "horoscope", "recipe"];

export function isNoise(title: string): boolean {
  const t = title.toLowerCase();
  return NOISE.some(w => t.includes(w.toLowerCase()));
}
