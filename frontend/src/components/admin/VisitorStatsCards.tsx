"use client";

import { useEffect, useState } from "react";
import { CalendarCheck, Eye, UsersRound } from "lucide-react";
import { visitorService } from "@/services/api/services";
import type { VisitorStats } from "@/types/domain";

export const STATS_POLL_MS = 30_000;

const number = new Intl.NumberFormat("fr-FR");

/** Admin dashboard: total / regular / online-now visitors, refreshed every 30 s while visible. */
export function VisitorStatsCards() {
  const [stats, setStats] = useState<VisitorStats | null>(null);
  const [error, setError] = useState(false);

  useEffect(() => {
    let active = true;
    let timer: ReturnType<typeof setInterval> | null = null;
    const load = () => {
      visitorService.stats()
        .then((data) => {
          if (!active) return;
          setStats(data);
          setError(false);
        })
        .catch(() => active && setError(true));
    };
    const start = () => {
      if (timer) return;
      load();
      timer = setInterval(load, STATS_POLL_MS);
    };
    const stop = () => {
      if (timer) clearInterval(timer);
      timer = null;
    };
    const onVisibility = () => (document.visibilityState === "hidden" ? stop() : start());

    start();
    document.addEventListener("visibilitychange", onVisibility);
    return () => {
      active = false;
      stop();
      document.removeEventListener("visibilitychange", onVisibility);
    };
  }, []);

  const cards = [
    { label: "Visiteurs au total", value: stats?.total, hint: "Navigateurs ayant ouvert le site", icon: UsersRound },
    { label: "Visiteurs réguliers", value: stats?.regular, hint: "Revenus au moins 2 jours différents", icon: CalendarCheck },
    {
      label: "En ligne maintenant",
      value: stats?.onlineNow,
      hint: `Actifs ces ${stats?.onlineWindowMinutes ?? 5} dernières minutes`,
      icon: Eye,
      live: true
    }
  ];

  return (
    <section aria-labelledby="visitor-stats-title" className="mt-6">
      <h2 id="visitor-stats-title" className="text-lg font-black text-navy">Visiteurs</h2>
      {error && (
        <p role="alert" className="mt-2 text-sm font-semibold text-redbrand">
          Statistiques indisponibles{stats ? " — dernières valeurs affichées" : ""}.
        </p>
      )}
      <dl className="mt-3 grid gap-4 sm:grid-cols-3">
        {cards.map(({ label, value, hint, icon: Icon, live }) => (
          <div key={label} className="rounded-lg bg-white p-5 shadow-soft">
            <dt className="flex items-center gap-2 text-sm font-bold text-slate-500">
              <Icon size={18} className="text-redbrand" aria-hidden />
              {label}
              {live && <span className="ml-auto h-2 w-2 animate-pulse rounded-full bg-redbrand" aria-hidden />}
            </dt>
            <dd className="mt-2 text-3xl font-black text-navy">{value === undefined ? "…" : number.format(value)}</dd>
            <dd className="mt-1 text-xs font-semibold text-slate-500">{hint}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}
