import clsx from "clsx";

export function BrandMark({ compact = false, dark = false }: { compact?: boolean; dark?: boolean }) {
  return (
    <div className="flex items-center gap-3">
      <img
        src="/logo-voix-judo.jpg"
        alt=""
        className={clsx("shrink-0 rounded-full object-cover", compact ? "h-10 w-10" : "h-12 w-12")}
      />
      {!compact && (
        <div className="leading-tight">
          <p className={clsx("text-sm font-black tracking-wide", dark ? "text-white" : "text-navy")}>VOIX DU JUDO</p>
          <p className="text-sm font-black tracking-wide text-redbrand">ALG{"\u00C9"}RIEN</p>
        </div>
      )}
    </div>
  );
}
