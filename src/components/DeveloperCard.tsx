import { X } from "lucide-react";

import { BrandMark } from "@/components/BrandMark";

export const DEVELOPER_NAME = "محمد جميل سالم علي مجمل";

export function DeveloperCard({ onClose }: { onClose: () => void }) {
  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-background/80 p-5 backdrop-blur-sm">
      <div className="rise w-full max-w-sm rounded-[2rem] glass-panel p-6 text-center">
        <div className="flex justify-end">
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
          >
            <X className="size-4" />
          </button>
        </div>
        <BrandMark className="mx-auto size-16 rounded-2xl" />
        <p className="mt-4 font-en text-[11px] uppercase tracking-[0.25em] text-primary">
          Developer
        </p>
        <h2 className="mt-1 text-2xl font-bold">أبو مظلوم</h2>
        <p className="mt-3 text-sm text-muted-foreground">تطوير وبرمجة</p>
        <p className="mt-1 text-lg font-semibold">{DEVELOPER_NAME}</p>
        <p className="mt-4 text-xs leading-relaxed text-muted-foreground">
          رفيق ذكي يتعلّم منك، يتحدث بصوتك، ينفّذ الأوامر، ويفتح الروابط في الوقت الذي تحدده.
        </p>
      </div>
    </div>
  );
}
