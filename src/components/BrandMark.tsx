import logo from "@/assets/abu-mazloum.jpg";
import { cn } from "@/lib/utils";

export function BrandMark({ className }: { className?: string }) {
  return (
    <img
      src={logo}
      alt="مساعد أبو مظلوم"
      width={720}
      height={720}
      className={cn("rounded-xl object-cover", className)}
    />
  );
}
