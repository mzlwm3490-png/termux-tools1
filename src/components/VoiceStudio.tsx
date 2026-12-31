import { apiUrl } from "@/lib/native";
import { Loader2, Mic, Square, X } from "lucide-react";
import { useRef, useState } from "react";

import { clearMyVoice, loadMyVoice, saveMyVoice, type MyVoice } from "@/lib/profile";

/** Lets the user paste their ElevenLabs key, record a sample, and clone their own voice. */
export function VoiceStudio({
  onClose,
  onSaved,
}: {
  onClose: () => void;
  onSaved: (voice: MyVoice | null) => void;
}) {
  const existing = loadMyVoice();
  const [apiKey, setApiKey] = useState(existing?.apiKey ?? "");
  const [label, setLabel] = useState(existing?.label ?? "صوتي");
  const [voiceId, setVoiceId] = useState(existing?.voiceId ?? "");
  const [enabled, setEnabled] = useState(existing?.enabled ?? true);
  const [recording, setRecording] = useState(false);
  const [seconds, setSeconds] = useState(0);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [sample, setSample] = useState<Blob | null>(null);
  const recorderRef = useRef<MediaRecorder | null>(null);
  const timerRef = useRef<number | null>(null);

  const stopTimer = () => {
    if (timerRef.current) window.clearInterval(timerRef.current);
    timerRef.current = null;
  };

  const startRecording = async () => {
    setError(null);
    setMessage(null);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const chunks: Blob[] = [];
      const recorder = new MediaRecorder(stream);
      recorder.ondataavailable = (e) => {
        if (e.data.size) chunks.push(e.data);
      };
      recorder.onstop = () => {
        stream.getTracks().forEach((t) => t.stop());
        setSample(new Blob(chunks, { type: "audio/webm" }));
        setRecording(false);
        stopTimer();
      };
      recorderRef.current = recorder;
      recorder.start();
      setRecording(true);
      setSeconds(0);
      timerRef.current = window.setInterval(() => setSeconds((s) => s + 1), 1000);
    } catch {
      setError("لم يُسمح باستخدام المايك. اسمح بالوصول ثم أعد المحاولة.");
    }
  };

  const stopRecording = () => recorderRef.current?.stop();

  const clone = async () => {
    if (!apiKey.trim()) {
      setError("أضف مفتاح ElevenLabs أولاً");
      return;
    }
    if (!sample) {
      setError("سجّل صوتك أولاً (٢٠ ثانية أو أكثر)");
      return;
    }
    setBusy(true);
    setError(null);
    setMessage(null);
    try {
      const form = new FormData();
      form.append("apiKey", apiKey.trim());
      form.append("label", label.trim() || "صوتي");
      form.append("sample", new File([sample], "sample.webm", { type: "audio/webm" }));
      const res = await fetch(apiUrl("/api/clone"), { method: "POST", body: form });
      const data = (await res.json()) as { voiceId?: string; error?: string };
      if (!res.ok || !data.voiceId) throw new Error(data.error || "تعذّر إنشاء الصوت");
      setVoiceId(data.voiceId);
      const next: MyVoice = {
        apiKey: apiKey.trim(),
        voiceId: data.voiceId,
        label: label.trim() || "صوتي",
        enabled: true,
      };
      saveMyVoice(next);
      onSaved(next);
      setEnabled(true);
      setMessage("تم إنشاء صوتك! سيتحدث أبو مظلوم بصوتك من الآن.");
    } catch (e) {
      setError(e instanceof Error ? e.message : "تعذّر إنشاء الصوت");
    } finally {
      setBusy(false);
    }
  };

  const saveOnly = () => {
    if (!apiKey.trim()) {
      setError("أضف المفتاح أولاً");
      return;
    }
    const next: MyVoice = {
      apiKey: apiKey.trim(),
      voiceId: voiceId || undefined,
      label: label.trim() || "صوتي",
      enabled,
    };
    saveMyVoice(next);
    onSaved(next);
    setMessage("تم الحفظ في جهازك.");
  };

  const forget = () => {
    clearMyVoice();
    onSaved(null);
    setApiKey("");
    setVoiceId("");
    setSample(null);
    setMessage("تم حذف المفتاح والصوت من جهازك.");
  };

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto bg-background/85 p-4 backdrop-blur-sm">
      <div className="rise mx-auto w-full max-w-md rounded-[2rem] glass-panel p-6">
        <div className="mb-2 flex items-center justify-between">
          <h2 className="text-xl font-bold">صوتي</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
          >
            <X className="size-4" />
          </button>
        </div>
        <p className="text-xs leading-relaxed text-muted-foreground">
          الصق مفتاح ElevenLabs الخاص بك (يُحفظ في جهازك فقط)، ثم سجّل ٢٠–٣٠ ثانية من صوتك
          ليتحدث أبو مظلوم بصوتك.
        </p>

        <label className="mt-5 block text-sm font-semibold">ElevenLabs API Key</label>
        <input
          value={apiKey}
          onChange={(e) => setApiKey(e.target.value)}
          type="password"
          dir="ltr"
          placeholder="sk_..."
          className="mt-2 w-full rounded-2xl border border-border bg-secondary px-4 py-3 font-en text-sm outline-none placeholder:text-muted-foreground focus:border-primary/60"
        />

        <label className="mt-4 block text-sm font-semibold">اسم الصوت</label>
        <input
          value={label}
          onChange={(e) => setLabel(e.target.value)}
          className="mt-2 w-full rounded-2xl border border-border bg-secondary px-4 py-3 text-sm outline-none focus:border-primary/60"
        />

        <div className="mt-5 rounded-2xl border border-border bg-secondary p-4">
          <p className="text-sm font-semibold">تسجيل صوتك</p>
          <p className="mt-1 text-xs text-muted-foreground">
            اقرأ أي نص بوضوح لمدة ٢٠ ثانية على الأقل.
          </p>
          <div className="mt-3 flex items-center gap-3">
            <button
              type="button"
              onClick={() => (recording ? stopRecording() : void startRecording())}
              className={
                recording
                  ? "grid size-12 place-items-center rounded-full bg-destructive text-primary-foreground"
                  : "brand-gradient grid size-12 place-items-center rounded-full text-primary-foreground"
              }
              aria-label={recording ? "إيقاف التسجيل" : "بدء التسجيل"}
            >
              {recording ? <Square className="size-4" /> : <Mic className="size-5" />}
            </button>
            <p className="text-sm text-muted-foreground">
              {recording
                ? `جارٍ التسجيل… ${seconds} ثانية`
                : sample
                  ? "تم التسجيل ✓"
                  : "اضغط للتسجيل"}
            </p>
          </div>
        </div>

        {voiceId ? (
          <label className="mt-4 flex items-center justify-between rounded-2xl border border-border bg-secondary px-4 py-3 text-sm">
            <span className="font-semibold">استخدم صوتي في الردود</span>
            <input
              type="checkbox"
              checked={enabled}
              onChange={(e) => {
                setEnabled(e.target.checked);
                saveMyVoice({
                  apiKey: apiKey.trim(),
                  voiceId,
                  label,
                  enabled: e.target.checked,
                });
                onSaved({ apiKey: apiKey.trim(), voiceId, label, enabled: e.target.checked });
              }}
              className="size-5 accent-primary"
            />
          </label>
        ) : null}

        {error ? <p className="mt-4 text-xs text-destructive">{error}</p> : null}
        {message ? <p className="mt-4 text-xs text-primary">{message}</p> : null}

        <button
          type="button"
          onClick={() => void clone()}
          disabled={busy}
          className="brand-gradient mt-5 flex w-full items-center justify-center gap-2 rounded-2xl py-3.5 text-[15px] font-bold text-primary-foreground disabled:opacity-60"
        >
          {busy ? <Loader2 className="size-4 animate-spin" /> : null}
          {voiceId ? "إنشاء صوت جديد من التسجيل" : "أنشئ صوتي"}
        </button>
        <div className="mt-3 flex gap-3">
          <button
            type="button"
            onClick={saveOnly}
            className="flex-1 rounded-2xl border border-border bg-secondary py-3 text-sm font-semibold"
          >
            حفظ المفتاح
          </button>
          <button
            type="button"
            onClick={forget}
            className="flex-1 rounded-2xl border border-destructive/40 py-3 text-sm font-semibold text-destructive"
          >
            حذف من الجهاز
          </button>
        </div>
      </div>
    </div>
  );
}
