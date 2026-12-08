/** 台股休市日（移植 core/TaiwanHolidays.kt 內建資料：平日放假含補假；週末補行上班）。 */
const HOLIDAYS: Record<number, string[]> = {
  2025: ["0101", "0127", "0128", "0129", "0130", "0131", "0228", "0403", "0404", "0501", "0530", "0929", "1006", "1010", "1024", "1225"],
  2026: ["0101", "0216", "0217", "0218", "0219", "0220", "0227", "0403", "0406", "0501", "0619", "0925", "0928", "1009", "1026", "1225"],
  2027: ["0101", "0204", "0205", "0208", "0209", "0210", "0301", "0405", "0406", "0430", "0609", "0915", "0928", "1011", "1025", "1224", "1231"],
};
const WORKDAYS: Record<number, string[]> = { 2025: ["0208"] };

/** epoch 秒 → 台北日期 YYYY-MM-DD。 */
export function taipeiDay(epochSec: number): string {
  return new Date(epochSec * 1000 + 8 * 3600_000).toISOString().slice(0, 10);
}

/** 交易日：非週末（補行上班日除外）且不在休市清單。沒有資料的年份只排除週末。 */
export function isTradingDay(day: string): boolean {
  const [y, m, d] = day.split("-");
  const key = m + d;
  if (WORKDAYS[Number(y)]?.includes(key)) return true;
  const dow = new Date(`${day}T00:00:00Z`).getUTCDay();
  if (dow === 0 || dow === 6) return false;
  return !HOLIDAYS[Number(y)]?.includes(key);
}
