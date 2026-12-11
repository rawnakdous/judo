import { act, render } from "@testing-library/react";
import { HEARTBEAT_MS, VisitTracker } from "@/components/VisitTracker";
import { visitorService } from "@/services/api/services";

jest.mock("@/services/api/services", () => ({ visitorService: { heartbeat: jest.fn(() => Promise.resolve()) } }));
const heartbeat = visitorService.heartbeat as jest.Mock;

function setVisibility(state: "visible" | "hidden") {
  Object.defineProperty(document, "visibilityState", { configurable: true, get: () => state });
  document.dispatchEvent(new Event("visibilitychange"));
}

describe("VisitTracker", () => {
  beforeEach(() => {
    jest.useFakeTimers();
    heartbeat.mockClear();
    localStorage.clear();
    Object.defineProperty(document, "visibilityState", { configurable: true, get: () => "visible" });
  });
  afterEach(() => jest.useRealTimers());

  it("pings on load and every minute with the same browser ID", () => {
    render(<VisitTracker />);
    expect(heartbeat).toHaveBeenCalledTimes(1);
    act(() => jest.advanceTimersByTime(HEARTBEAT_MS * 2));
    expect(heartbeat).toHaveBeenCalledTimes(3);
    const ids = new Set(heartbeat.mock.calls.map((call) => call[0]));
    expect(ids.size).toBe(1);
  });

  it("stops while the tab is hidden and pings again when it comes back", () => {
    render(<VisitTracker />);
    act(() => setVisibility("hidden"));
    act(() => jest.advanceTimersByTime(HEARTBEAT_MS * 3));
    expect(heartbeat).toHaveBeenCalledTimes(1);
    act(() => setVisibility("visible"));
    expect(heartbeat).toHaveBeenCalledTimes(2);
  });

  it("ignores server errors", async () => {
    heartbeat.mockImplementationOnce(() => Promise.reject(new Error("down")));
    render(<VisitTracker />);
    await act(async () => {});
    expect(heartbeat).toHaveBeenCalledTimes(1);
  });
});
