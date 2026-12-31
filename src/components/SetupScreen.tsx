import { apiUrl } from "@/lib/native";
import { useRef, useState } from "react";
import { Play, Loader2 } from "lucide-react";

import { BrandCanvas } from "@/components/BrandCanvas";
import { BrandMark } from "@/components/BrandMark";
import { VOICES, saveProfile, type Profile, type VoiceId } from "@/lib/profile";
import { cn } from "@/lib/utils";

const SAMPLE_TEXT = "أهلاً بك، أنا رفيقك الذكي. سأتعلم منك مع كل محادثة.";

function readAsDataUrl(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.onerror = () => reject(new Error("read failed"));
    reader.readAsDataURL(file);
  });
}

/** Center-crops the photo to a small square data URL so it fits in device storage. */
async function fileToSquareDataUrl(file: File, size = 512): Promise<string> {
  const dataUrl = await readAsDataUrl(file);
  try {
    const image = await new Promise<HTMLImageElement>((resolve, reject) => {
      const img = new Image();
      img.onload = () => resolve(img);
      img.onerror = () => reject(new Error("decode failed"));
      img.src = dataUrl;
    });
    const canvas = document.createElement("canvas");
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d");
    if (!ctx) return dataUrl;
    const side = Math.min(image.naturalWidth, image.naturalHeight);
    ctx.drawImage(
      image,
      (image.naturalWidth - side) / 2,
      (image.naturalHeight - side) / 2,
      side,
      side,
      0,
      0,
      size,
      size,
    );
    return canvas.toDataURL("image/jpeg", 0.82);
  } catch {
    return dataUrl;
  }
}

export function SetupScreen({ onDone }: { onDone: (profile: Profile) => void }) {
  const [voice, setVoice] = useState<VoiceId>("lina");
  const [photo, setPhoto] = useState<string>("");
  const [name, setName] = useState("");
  const [previewing, setPreviewing] = useState<VoiceId | null>(null);
  const [error, setError] = useState<string | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  const playSample = async (id: VoiceId, ttsVoice: string) => {
    setError(null);
    setPreviewing(id);
    try {
      const res = await fetch(apiUrl("/api/speak"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ text: SAMPLE_TEXT, voice: ttsVoice }),
      });
      if (!res.ok) throw new Error("تعذّر تشغيل المقطع الصوتي الآن");
      const blob = await res.blob();
      audioRef.current?.pause();
      const audio = new Audio(URL.createObjectURL(blob));
      audioRef.current = audio;
      await audio.play();
    } catch (e) {
      setError(e instanceof Error ? e.message : "تعذّر تشغيل الصوت");
    } finally {
      setPreviewing(null);
    }
  };

  const pickPhoto = async (file: File | undefined) => {
    if (!file) return;
    setError(null);
    try {
      setPhoto(await fileToSquareDataUrl(file));
    } catch {
      setError("تعذّر قراءة الصورة، جرّب صورة أخرى");
    }
  };

  const start = () => {
    if (!photo) {
      setError("أضف صورتك أولاً لتظهر أثناء المحادثة");
      return;
    }
    const profile: Profile = { voice, photo, name: name.trim() || undefined };
    saveProfile(profile);
    onDone(profile);
  };

  return (
    <BrandCanvas>
      <div className="flex flex-col gap-8 px-5 py-8">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <BrandMark className="size-9" />
            <span className="font-en text-lg font-bold tracking-tight">NOOR</span>
          </div>
          <span className="font-en text-[11px] uppercase tracking-[0.2em] text-muted-foreground">
            v1
          </span>
        </div>

        <div className="sheen rise rounded-[2rem] glass-panel p-6">
          <p className="mb-1 font-en text-[11px] uppercase tracking-[0.25em] text-primary">
            Setup · ٠١
          </p>
          <h1 className="text-3xl font-bold leading-tight">اختر صوت رفيقك</h1>
          <p className="mt-2 text-sm leading-relaxed text-muted-foreground">
            صوت مميّز يُشبه أسلوبك، ثم أضف صورتك لتبدأ المحادثة.
          </p>

          <div className="mt-5 flex flex-col gap-3">
            {VOICES.map((v) => {
              const selected = voice === v.id;
              return (
                <button
                  key={v.id}
                  type="button"
                  onClick={() => setVoice(v.id)}
                  className={cn(
                    "rounded-2xl border p-4 text-start backdrop-blur-md transition-transform active:scale-[0.98]",
                    selected
                      ? "border-primary/60 bg-primary/15"
                      : "border-border bg-secondary",
                  )}
                >
                  <div className="flex items-center justify-between">
                    <div>
                      <p className="font-semibold">{v.name}</p>
                      <p className="text-xs text-muted-foreground">{v.tagline}</p>
                    </div>
                    <span
                      role="button"
                      tabIndex={0}
                      onClick={(e) => {
                        e.stopPropagation();
                        void playSample(v.id, v.ttsVoice);
                      }}
                      onKeyDown={(e) => {
                        if (e.key === "Enter" || e.key === " ") {
                          e.stopPropagation();
                          void playSample(v.id, v.ttsVoice);
                        }
                      }}
                      className={cn(
                        "grid size-10 place-items-center rounded-full border",
                        selected
                          ? "border-primary/50 bg-primary/20 text-primary"
                          : "border-border bg-muted text-muted-foreground",
                      )}
                    >
                      {previewing === v.id ? (
                        <Loader2 className="size-4 animate-spin" />
                      ) : (
                        <Play className="size-4" />
                      )}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>

          <div className="mt-6">
            <p className="mb-2 text-sm font-semibold">صورتك</p>
            <div className="flex items-center gap-4">
              <div className="grid size-24 shrink-0 place-items-center overflow-hidden rounded-2xl bg-muted outline outline-offset-[-1px] outline-border">
                {photo ? (
                  <img src={photo} alt="صورتك" className="size-full object-cover" />
                ) : (
                  <span className="text-[10px] font-medium uppercase tracking-[0.15em] text-muted-foreground">
                    صورة
                  </span>
                )}
              </div>
              <button
                type="button"
                onClick={() => fileRef.current?.click()}
                className="flex-1 rounded-2xl border border-dashed border-border bg-secondary py-4 text-sm text-muted-foreground"
              >
                {photo ? "تغيير الصورة" : "رفع صورة"}
              </button>
              <input
                ref={fileRef}
                type="file"
                accept="image/*"
                className="hidden"
                onChange={(e) => void pickPhoto(e.target.files?.[0])}
              />
            </div>
          </div>

          <div className="mt-6">
            <p className="mb-2 text-sm font-semibold">اسمك (اختياري)</p>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="كيف أناديك؟"
              className="w-full rounded-2xl border border-border bg-secondary px-4 py-3 text-sm outline-none placeholder:text-muted-foreground focus:border-primary/60"
            />
          </div>

          {error ? <p className="mt-4 text-xs text-destructive">{error}</p> : null}

          <button
            type="button"
            onClick={start}
            className="brand-gradient mt-6 w-full rounded-2xl py-3.5 text-[15px] font-bold text-primary-foreground transition-transform active:scale-[0.98]"
          >
            ابدأ المحادثة
          </button>
        </div>
      </div>
    </BrandCanvas>
  );
}
