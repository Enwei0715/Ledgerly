import notify from "../data/notify.json";
import merchants from "../data/merchants.json";

/** 公開的通知格式庫：樣本（samples）只在開發端用來測試，不發布。 */
export function publicNotify(): { rules: object[] } {
  return { rules: notify.rules.map(({ samples: _samples, ...rule }) => rule) };
}

export function publicMerchants(): { merchants: object[] } {
  return { merchants: merchants.merchants };
}
