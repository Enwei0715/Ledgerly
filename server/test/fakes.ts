import type { AiDeps, UsageStore } from "../src/ai";
import type { Env } from "../src/index";

export const env = { GROQ_API_KEY: "g", GEMINI_API_KEY: "m" } as unknown as Env;

export function res429(retrySec: number): Response {
  return new Response("rate limited", { status: 429, headers: { "Retry-After": String(retrySec) } });
}
/** 依網址回 Groq 或 Gemini 格式的 JSON 回覆。 */
export function resJson(o: unknown): (url: string) => Response {
  return (url: string) => url.includes("groq")
    ? Response.json({ choices: [{ message: { content: JSON.stringify(o) } }], usage: { total_tokens: 100 } })
    : Response.json({ candidates: [{ content: { parts: [{ text: JSON.stringify(o) }] } }], usageMetadata: { totalTokenCount: 100 } });
}

export interface FakeDeps extends AiDeps {
  calls: { model: string; user: string }[];
  cooled: [string, number][];
  fetched: string[];
}

/** responses：每次呼叫 AI 依序取一個（Response 或依網址產生）；exhausted：所有模型今日額度已滿。 */
export function fakeDeps(o: { responses?: (Response | ((url: string) => Response))[]; exhausted?: boolean; now?: number; other?: (url: string) => Response; ai?: (url: string, user: string, system: string) => Response } = {}): FakeDeps {
  const now = o.now ?? Date.UTC(2026, 11, 7, 2);
  const queue = [...(o.responses ?? [])];
  const calls: FakeDeps["calls"] = [], cooled: FakeDeps["cooled"] = [], fetched: string[] = [];
  const usage: UsageStore = {
    async usageOf() { return { tokens: o.exhausted ? 10_000_000 : 0, calls: 0, coolingUntil: 0 }; },
    async addUsage() {},
    async cool(_day, model, until) { cooled.push([model, until]); },
  };
  const fetchFn = (async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = String(input);
    fetched.push(url);
    if (url.includes("groq.com") || url.includes("generativelanguage")) {
      const body = JSON.parse(String(init?.body ?? "{}"));
      const model = url.includes("groq") ? body.model : /models\/([^:]+):/.exec(url)![1];
      const user = url.includes("groq") ? body.messages[1].content : body.contents[0].parts[0].text;
      const system = url.includes("groq") ? body.messages[0].content : body.systemInstruction.parts[0].text;
      calls.push({ model, user });
      const r = queue.shift() ?? (o.ai ? (u: string) => o.ai!(u, user, system) : undefined);
      if (!r) return new Response("no more", { status: 500 });
      return typeof r === "function" ? r(url) : r;
    }
    return o.other ? o.other(url) : new Response("", { status: 404 });
  }) as typeof fetch;
  return { fetch: fetchFn, now, usage, calls, cooled, fetched };
}
