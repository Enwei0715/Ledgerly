/**
 * 驗證 App 的 Google 登入（Firebase ID token，RS256）。只取出 uid；存進資料庫的只有 uid 的 SHA-256。
 * 公鑰：Google securetoken 的 JWK，依 Cache-Control 的 max-age 快取。
 */

const JWK_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const CLOCK_SKEW_SEC = 300;

function b64uDecode(s: string): Uint8Array {
  const b = s.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((s.length + 3) % 4);
  const bin = atob(b);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function json(part: string): Record<string, unknown> | null {
  try { return JSON.parse(new TextDecoder().decode(b64uDecode(part))) as Record<string, unknown>; } catch { return null; }
}

/** The token's `sub` (uid) when the signature, project, issuer and times are valid; otherwise null. */
export async function verifyIdToken(token: string, projectId: string, now: number,
  keys: () => Promise<JsonWebKey[]>): Promise<string | null> {
  const parts = token.split(".");
  if (parts.length !== 3 || !projectId) return null;
  const header = json(parts[0]);
  const payload = json(parts[1]);
  if (!header || !payload || header.alg !== "RS256" || typeof header.kid !== "string") return null;
  const sec = Math.floor(now / 1000);
  const { aud, iss, sub, exp, iat } = payload as { aud?: unknown; iss?: unknown; sub?: unknown; exp?: unknown; iat?: unknown };
  if (aud !== projectId || iss !== `https://securetoken.google.com/${projectId}`) return null;
  if (typeof sub !== "string" || !sub || typeof exp !== "number" || typeof iat !== "number") return null;
  if (exp <= sec || iat > sec + CLOCK_SKEW_SEC) return null;
  let jwk: JsonWebKey | undefined;
  try { jwk = (await keys()).find(k => (k as { kid?: string }).kid === header.kid); } catch { return null; }
  if (!jwk) return null;
  try {
    const key = await crypto.subtle.importKey("jwk", { kty: jwk.kty, n: jwk.n, e: jwk.e, alg: "RS256", ext: true },
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, b64uDecode(parts[2]),
      new TextEncoder().encode(`${parts[0]}.${parts[1]}`));
    return ok ? sub : null;
  } catch { return null; }
}

/** Google's public keys, cached for the time Google allows. */
export function googleKeys(fetchFn: typeof fetch): () => Promise<JsonWebKey[]> {
  let cached: { keys: JsonWebKey[]; until: number } | null = null;
  return async () => {
    if (cached && Date.now() < cached.until) return cached.keys;
    const r = await fetchFn(JWK_URL);
    if (!r.ok) throw new Error(`jwk ${r.status}`);
    const body = (await r.json()) as { keys?: JsonWebKey[] };
    const maxAge = Number(/max-age=(\d+)/.exec(r.headers.get("cache-control") ?? "")?.[1] ?? 3600);
    cached = { keys: body.keys ?? [], until: Date.now() + maxAge * 1000 };
    return cached.keys;
  };
}

export async function uidHash(uid: string): Promise<string> {
  const d = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(`ledgerly:${uid}`));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, "0")).join("");
}

export function bearer(req: Request): string | null {
  const m = /^Bearer\s+(.+)$/i.exec(req.headers.get("authorization") ?? "");
  return m ? m[1].trim() : null;
}
