/** Random, anonymous per-browser ID used only to count visitors. Nothing personal is stored. */
export const VISITOR_ID_KEY = "jcc_visitor_id";

let memoryId: string | null = null;

function randomUuid(): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return crypto.randomUUID();
  }
  // crypto.randomUUID only exists on HTTPS/localhost; build a v4 UUID by hand otherwise.
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function getVisitorId(): string {
  try {
    const stored = localStorage.getItem(VISITOR_ID_KEY);
    if (stored && UUID_RE.test(stored)) return stored;
    const id = randomUuid();
    localStorage.setItem(VISITOR_ID_KEY, id);
    return id;
  } catch {
    // Storage blocked (private mode, strict settings): count this tab only.
    memoryId ??= randomUuid();
    return memoryId;
  }
}
