import type { ReactNode } from "react";

import type { Background } from "@/lib/tools";

const TINTS: Record<Background, { a: string; b: string }> = {
  aurora: { a: "bg-accent/25", b: "bg-primary/20" },
  midnight: { a: "bg-violet-500/20", b: "bg-indigo-500/20" },
  ember: { a: "bg-red-500/20", b: "bg-orange-500/15" },
  forest: { a: "bg-emerald-500/20", b: "bg-teal-500/15" },
  plain: { a: "bg-transparent", b: "bg-transparent" },
};

/** Dark canvas with floating glass shapes — the app's shared background. */
export function BrandCanvas({
  children,
  background = "aurora",
}: {
  children: ReactNode;
  background?: Background;
}) {
  const tint = TINTS[background] ?? TINTS.aurora;

  return (
    <div dir="rtl" className="relative min-h-[100dvh] overflow-hidden bg-background font-ar">
      <div className="canvas-glow absolute inset-0" />
      <div
        className={`kfloat absolute -top-24 -start-24 size-72 rounded-[2.5rem] border border-border backdrop-blur-2xl ${tint.a}`}
      />
      <div
        className={`kfloat2 absolute -bottom-28 -end-16 size-80 rounded-[3rem] border border-border backdrop-blur-2xl ${tint.b}`}
      />
      <div className="absolute start-1/2 top-1/3 size-40 -translate-x-1/2 rounded-full bg-primary/10 blur-3xl" />
      <div className="relative mx-auto flex min-h-[100dvh] w-full max-w-md flex-col">
        {children}
      </div>
    </div>
  );
}
