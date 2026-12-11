import { render, screen } from "@testing-library/react";
import { VisitorStatsCards } from "@/components/admin/VisitorStatsCards";
import { visitorService } from "@/services/api/services";

jest.mock("@/services/api/services", () => ({ visitorService: { stats: jest.fn() } }));
const stats = visitorService.stats as jest.Mock;

function valueOf(label: string) {
  const term = screen.getByText(label);
  return term.closest("div")?.querySelector("dd")?.textContent;
}

describe("VisitorStatsCards", () => {
  it("shows total, regular and online-now visitors", async () => {
    stats.mockResolvedValue({ total: 1250, regular: 310, onlineNow: 42, onlineWindowMinutes: 5, generatedAt: "2026-12-11T10:00:00Z" });
    render(<VisitorStatsCards />);
    expect(await screen.findByText("42")).toBeInTheDocument();
    expect(valueOf("Visiteurs au total")?.replace(/\s/g, "")).toBe("1250");
    expect(valueOf("Visiteurs réguliers")).toBe("310");
    expect(valueOf("En ligne maintenant")).toBe("42");
    expect(screen.getByText("Actifs ces 5 dernières minutes")).toBeInTheDocument();
  });

  it("says when stats cannot be loaded", async () => {
    stats.mockRejectedValue(new Error("403"));
    render(<VisitorStatsCards />);
    expect(await screen.findByRole("alert")).toHaveTextContent("Statistiques indisponibles");
  });
});
