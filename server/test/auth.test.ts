import { beforeAll, describe, expect, it } from "vitest";
import { verifyIdToken, uidHash, bearer } from "../src/auth";

const P = "p1";
const NOW = 1_800_000_000_000;
let priv: CryptoKey;
let jwk: JsonWebKey;

const b64u = (b: ArrayBuffer | Uint8Array) =>
  Buffer.from(b instanceof Uint8Array ? b : new Uint8Array(b)).toString("base64").replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const enc = (o: unknown) => b64u(new TextEncoder().encode(JSON.stringify(o)));

async function sign(header: Record<string, unknown>, payload: Record<string, unknown>): Promise<string> {
  const data = `${enc(header)}.${enc(payload)}`;
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", priv, new TextEncoder().encode(data));
  return `${data}.${b64u(sig)}`;
}
const sec = Math.floor(NOW / 1000);
const good = { aud: P, iss: `https://securetoken.google.com/${P}`, sub: "user-1", iat: sec - 60, exp: sec + 3000 };
const hdr = { alg: "RS256", kid: "k1", typ: "JWT" };
const keys = async () => [jwk];

beforeAll(async () => {
  const kp = (await crypto.subtle.generateKey(
    { name: "RSASSA-PKCS1-v1_5", modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: "SHA-256" }, true, ["sign", "verify"])) as CryptoKeyPair;
  priv = kp.privateKey;
  jwk = { ...((await crypto.subtle.exportKey("jwk", kp.publicKey)) as JsonWebKey), kid: "k1" } as JsonWebKey;
});

describe("verifyIdToken", () => {
  it("acceptsValidToken", async () => {
    expect(await verifyIdToken(await sign(hdr, good), P, NOW, keys)).toBe("user-1");
  });

  it("rejectsBadTokens", async () => {
    const cases = [
      await sign(hdr, { ...good, exp: sec - 1 }),
      await sign(hdr, { ...good, aud: "other" }),
      await sign(hdr, { ...good, iss: "https://securetoken.google.com/other" }),
      await sign(hdr, { ...good, iat: sec + 600 }),
      await sign(hdr, { ...good, sub: "" }),
      await sign({ ...hdr, kid: "nope" }, good),
      await sign({ ...hdr, alg: "none" }, good),
    ];
    const t = await sign(hdr, good);
    const [h, , s] = t.split(".");
    cases.push(`${h}.${enc({ ...good, sub: "evil" })}.${s}`, "garbage", "");
    for (const c of cases) expect(await verifyIdToken(c, P, NOW, keys)).toBeNull();
  });
});

describe("helpers", () => {
  it("bearer reads the Authorization header", () => {
    expect(bearer(new Request("https://x", { headers: { authorization: "Bearer abc" } }))).toBe("abc");
    expect(bearer(new Request("https://x"))).toBeNull();
  });
  it("uidHash is hex sha-256 and hides the uid", async () => {
    const h = await uidHash("user-1");
    expect(h).toMatch(/^[0-9a-f]{64}$/);
    expect(h).not.toContain("user");
  });
});
