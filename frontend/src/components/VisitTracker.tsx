"use client";

import { useEffect } from "react";
import { visitorService } from "@/services/api/services";
import { getVisitorId } from "@/services/visitor";

export const HEARTBEAT_MS = 60_000;

/**
 * Tells the server this browser has the site open: once on load, then every minute while the tab is
 * visible, and again when it becomes visible. Failures are ignored (counting must never bother visitors).
 */
export function VisitTracker() {
  useEffect(() => {
    let timer: ReturnType<typeof setInterval> | null = null;
    const ping = () => {
      visitorService.heartbeat(getVisitorId()).catch(() => {});
    };
    const start = () => {
      if (timer) return;
      ping();
      timer = setInterval(ping, HEARTBEAT_MS);
    };
    const stop = () => {
      if (timer) clearInterval(timer);
      timer = null;
    };
    const onVisibility = () => (document.visibilityState === "hidden" ? stop() : start());

    if (document.visibilityState !== "hidden") start();
    document.addEventListener("visibilitychange", onVisibility);
    return () => {
      stop();
      document.removeEventListener("visibilitychange", onVisibility);
    };
  }, []);

  return null;
}
