import { getVisitorId, VISITOR_ID_KEY } from "@/services/visitor";

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

describe("getVisitorId", () => {
  beforeEach(() => localStorage.clear());

  it("creates one random UUID and keeps it for this browser", () => {
    const id = getVisitorId();
    expect(id).toMatch(UUID_RE);
    expect(localStorage.getItem(VISITOR_ID_KEY)).toBe(id);
    expect(getVisitorId()).toBe(id);
  });

  it("replaces a corrupted stored value", () => {
    localStorage.setItem(VISITOR_ID_KEY, "hello");
    expect(getVisitorId()).toMatch(UUID_RE);
  });

  it("still works when storage is blocked", () => {
    const spy = jest.spyOn(Storage.prototype, "getItem").mockImplementation(() => {
      throw new Error("blocked");
    });
    const first = getVisitorId();
    expect(first).toMatch(UUID_RE);
    expect(getVisitorId()).toBe(first);
    spy.mockRestore();
  });
});
