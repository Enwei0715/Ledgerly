/** 帳理共用伺服器：Cron 每 5 分鐘推進一步新聞整理；HTTP 目前只有健康檢查。 */
export interface Env {
  DB: D1Database;
  PUBLIC: R2Bucket;
  GROQ_API_KEY?: string;
  GEMINI_API_KEY?: string;
}

// Task 7 換成 pipeline 的 tick
async function tick(_env: Env, _now: number): Promise<unknown> { return undefined; }

export function handleFetch(req: Request): Response {
  const path = new URL(req.url).pathname;
  if (path === "/health") return new Response("ok");
  return new Response("not found", { status: 404 });
}

export default {
  fetch(req: Request, _env: Env): Response { return handleFetch(req); },
  async scheduled(_e: ScheduledController, env: Env, ctx: ExecutionContext): Promise<void> {
    ctx.waitUntil(tick(env, Date.now()));
  },
};
