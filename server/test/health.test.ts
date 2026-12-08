import { handleFetch } from "../src/index";

it("health 回 200 與 ok", async () => {
  const r = await handleFetch(new Request("https://x/health"));
  expect(r.status).toBe(200);
  expect(await r.text()).toBe("ok");
});

it("其他路徑回 404", async () => {
  expect((await handleFetch(new Request("https://x/other"))).status).toBe(404);
});
