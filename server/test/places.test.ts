import { describe, expect, it } from "vitest";
import { buildLines, toLine } from "../src/places";

const point = (props: Record<string, string>, lon = 121.5654321, lat = 25.0330129) =>
  ({ type: "Feature", geometry: { type: "Point", coordinates: [lon, lat] }, properties: props });

describe("toLine", () => {
  it("prefers name:zh over name and keeps the branch", () => {
    expect(toLine(point({ shop: "convenience", name: "FamilyMart", "name:zh": "全家", branch: "信義店" })))
      .toBe("25033013\t121565432\tconvenience\t全家\t信義店");
  });

  it("uses the centre of a polygon's bounding box", () => {
    const poly = {
      type: "Feature",
      geometry: { type: "Polygon", coordinates: [[[121.0, 25.0], [121.002, 25.0], [121.002, 25.004], [121.0, 25.004], [121.0, 25.0]]] },
      properties: { amenity: "fuel", name: "台塑石油" },
    };
    expect(toLine(poly)).toBe("25002000\t121001000\tfuel\t台塑石油\t");
  });

  it("keeps shops and listed amenities only", () => {
    expect(toLine(point({ amenity: "restaurant", name: "鼎泰豐" }))).toContain("\trestaurant\t鼎泰豐\t");
    expect(toLine(point({ amenity: "bench", name: "長椅" }))).toBeNull();
    expect(toLine(point({ amenity: "school", name: "國小" }))).toBeNull();
    expect(toLine(point({ shop: "bakery", name: "麵包店" }))).toContain("\tbakery\t");
  });

  it("drops unnamed places", () => {
    expect(toLine(point({ shop: "convenience" }))).toBeNull();
    expect(toLine(point({ shop: "convenience", name: "  " }))).toBeNull();
  });

  it("replaces tabs and newlines in names", () => {
    expect(toLine(point({ shop: "convenience", name: "全家\t便利\n商店" }))).toContain("\t全家 便利 商店\t");
  });
});

describe("buildLines", () => {
  it("parses geojsonseq records (with RS prefix) and skips junk", async () => {
    async function* input() {
      yield "\x1e" + JSON.stringify(point({ shop: "convenience", name: "全家" }));
      yield "not json";
      yield JSON.stringify(point({ amenity: "bench", name: "長椅" }));
      yield "";
    }
    const out: string[] = [];
    for await (const l of buildLines(input())) out.push(l);
    expect(out).toEqual(["25033013\t121565432\tconvenience\t全家\t"]);
  });
});

describe("checkBuild", () => {
  it("refuses a broken extract", async () => {
    const { checkBuild, MIN_COUNT, MAX_GZ_BYTES } = await import("../src/places");
    expect(checkBuild(1_000_000, MIN_COUNT)).toBeNull();
    expect(checkBuild(1_000_000, MIN_COUNT - 1)).toMatch(/too few/);
    expect(checkBuild(MAX_GZ_BYTES + 1, MIN_COUNT)).toMatch(/too large/);
  });
});

describe("per-country builds", () => {
  it("allows a smaller minimum for small countries and computes the bounding box", async () => {
    const { checkBuild, bbox } = await import("../src/places");
    expect(checkBuild(1_000, 3_000, 2_000)).toBeNull();
    expect(checkBuild(1_000, 1_000, 2_000)).toMatch(/too few/);
    expect(bbox(["25033013\t121565432\tx\ta\t", "22000000\t120000000\tx\tb\t"])).toEqual([22, 120, 25.03, 121.57]);
  });

  it("drops parking", () => {
    expect(toLine(point({ amenity: "parking", name: "停車場" }))).toBeNull();
  });
});
