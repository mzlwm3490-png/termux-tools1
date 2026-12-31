import { apiUrl, isNative, openUrl, scheduleNativeLink } from "@/lib/native";
import { useChat } from "@ai-sdk/react";
import { useNavigate } from "@tanstack/react-router";
import { DefaultChatTransport, type UIMessage } from "ai";
import {
  Info,
  Loader2,
  Menu,
  Mic,
  Palette,
  Plus,
  Settings2,
  Square,
  Trash2,
  Volume2,
  WifiOff,
  Wrench,
  X,
} from "lucide-react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";

import {
  Conversation,
  ConversationContent,
  ConversationScrollButton,
} from "@/components/ai-elements/conversation";
import { Message, MessageContent, MessageResponse } from "@/components/ai-elements/message";
import {
  PromptInput,
  PromptInputFooter,
  PromptInputSubmit,
  PromptInputTextarea,
} from "@/components/ai-elements/prompt-input";
import { Shimmer } from "@/components/ai-elements/shimmer";
import { BrandCanvas } from "@/components/BrandCanvas";
import { BrandMark } from "@/components/BrandMark";
import { DeveloperCard } from "@/components/DeveloperCard";
import { ToolsStudio } from "@/components/ToolsStudio";
import { VoiceStudio } from "@/components/VoiceStudio";
import { runCode, runTool } from "@/lib/coderunner";
import {
  createThread,
  deleteThread,
  loadMemory,
  loadMyVoice,
  loadTasks,
  loadThreadMessages,
  loadThreads,
  saveMemory,
  saveTasks,
  saveThreadMessages,
  touchThread,
  voiceById,
  type MyVoice,
  type Profile,
  type ScheduledLink,
  type Thread,
} from "@/lib/profile";
import {
  BACKGROUNDS,
  addLesson,
  findAlias,
  loadBackground,
  loadLessons,
  loadTools,
  offlineAnswer,
  rememberLink,
  saveBackground,
  toolCatalogue,
  loadAliases,
  type Background,
} from "@/lib/tools";

const textOf = (message: UIMessage) =>
  message.parts
    .filter((part) => part.type === "text")
    .map((part) => (part as { text: string }).text)
    .join(" ")
    .trim();

type IntentResult = {
  action: "none" | "open_link" | "schedule_link" | "run_code" | "run_tool";
  url?: string | null;
  delaySeconds?: number | null;
  code?: string | null;
  language?: "python" | "javascript" | null;
  toolId?: string | null;
  toolInput?: string | null;
  note?: string | null;
};

const normalizeUrl = (url: string) => (/^https?:\/\//i.test(url) ? url : `https://${url}`);

const timeLabel = (at: number) =>
  new Date(at).toLocaleTimeString("ar", { hour: "2-digit", minute: "2-digit" });

const URL_RE = /(https?:\/\/[^\s]+|www\.[^\s]+)/gi;

/** "علّمني: السؤال = الجواب" teaches the app directly, and works with no internet. */
const parseLesson = (text: string) => {
  const match = text.match(/^\s*(?:عل[ّ]?مني|تعلم|احفظ)\s*[:：]?\s*(.+?)\s*=\s*(.+)$/s);
  if (!match) return null;
  return { question: match[1]!.trim(), answer: match[2]!.trim() };
};

const localMessage = (role: "user" | "assistant", text: string): UIMessage => ({
  id: `${role}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
  role,
  parts: [{ type: "text", text }],
});

export function ChatScreen({ profile, threadId }: { profile: Profile; threadId: string }) {
  const navigate = useNavigate();
  const voice = voiceById(profile.voice);
  const memoryRef = useRef<string[]>([]);
  const [initialMessages] = useState<UIMessage[]>(() => loadThreadMessages<UIMessage>(threadId));
  const [threads, setThreads] = useState<Thread[]>(() => loadThreads());
  const [myVoice, setMyVoice] = useState<MyVoice | null>(null);
  const [tasks, setTasks] = useState<ScheduledLink[]>([]);
  const [speakingId, setSpeakingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notes, setNotes] = useState<string[]>([]);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [studioOpen, setStudioOpen] = useState(false);
  const [toolsOpen, setToolsOpen] = useState(false);
  const [devOpen, setDevOpen] = useState(false);
  const [bgOpen, setBgOpen] = useState(false);
  const [background, setBackground] = useState<Background>("aurora");
  const [preview, setPreview] = useState<string | null>(null);
  const [recording, setRecording] = useState(false);
  const [transcribing, setTranscribing] = useState(false);
  const [online, setOnline] = useState(true);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const recorderRef = useRef<MediaRecorder | null>(null);
  const textareaRef = useRef<HTMLTextAreaElement | null>(null);
  const spokenRef = useRef<string | null>(null);
  const [input, setInput] = useState("");

  useEffect(() => {
    memoryRef.current = loadMemory();
    setMyVoice(loadMyVoice());
    setTasks(loadTasks());
    setThreads(loadThreads());
    setBackground(loadBackground());
    setOnline(navigator.onLine);
    const up = () => setOnline(true);
    const down = () => setOnline(false);
    window.addEventListener("online", up);
    window.addEventListener("offline", down);
    return () => {
      window.removeEventListener("online", up);
      window.removeEventListener("offline", down);
    };
  }, []);

  const addNote = useCallback(
    (note: string) => setNotes((prev) => [...prev.slice(-4), note]),
    [],
  );

  const runScheduled = useCallback((task: ScheduledLink) => {
    void openUrl(task.url);
    setTasks((prev) => {
      const next = prev.map((t) => (t.id === task.id ? { ...t, done: true } : t));
      saveTasks(next);
      return next;
    });
  }, []);

  const scheduleTask = useCallback(
    (task: ScheduledLink) => {
      // On Android the alarm lives in the system and opens the link even if the app is closed.
      if (isNative()) {
        void scheduleNativeLink(task);
        return;
      }
      window.setTimeout(() => runScheduled(task), Math.max(0, task.at - Date.now()));
    },
    [runScheduled],
  );

  /** Re-arm timers for links scheduled before a restart. */
  useEffect(() => {
    if (isNative()) return;
    loadTasks()
      .filter((t) => !t.done && t.at > Date.now())
      .forEach((task) =>
        window.setTimeout(() => runScheduled(task), task.at - Date.now()),
      );
  }, [runScheduled]);

  const { messages, setMessages, sendMessage, status, stop } = useChat({
    id: threadId,
    messages: initialMessages,
    transport: new DefaultChatTransport({
      api: apiUrl("/api/chat"),
      prepareSendMessagesRequest: ({ messages: msgs }) => ({
        body: {
          messages: msgs,
          memory: memoryRef.current,
          assistantName: "مساعد أبو مظلوم",
          lessons: loadLessons().map((l) => ({ question: l.question, answer: l.answer })),
          tools: loadTools().map((t) => ({ name: t.name, description: t.description })),
        },
      }),
    }),
    onError: (e) => setError(e.message || "حدث خطأ أثناء الرد"),
    onFinish: ({ message }) => {
      const assistantText = textOf(message);
      const lastUser = [...messages].reverse().find((m) => m.role === "user");
      void fetch(apiUrl("/api/learn"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          memory: memoryRef.current,
          userMessage: lastUser ? textOf(lastUser) : "",
          assistantMessage: assistantText,
        }),
      })
        .then((r) => (r.ok ? r.json() : null))
        .then((data: { facts?: string[] | null } | null) => {
          if (data?.facts?.length) {
            memoryRef.current = data.facts;
            saveMemory(data.facts);
          }
        })
        .catch(() => undefined);
    },
  });

  // Persist this thread's messages so nothing is lost after a restart.
  useEffect(() => {
    if (!messages.length) return;
    saveThreadMessages(threadId, messages);
    const firstUser = messages.find((m) => m.role === "user");
    const title = firstUser ? textOf(firstUser).slice(0, 34) : undefined;
    setThreads(touchThread(threadId, title));
  }, [messages, threadId]);

  useEffect(() => {
    if (status === "ready") textareaRef.current?.focus();
  }, [status]);

  const ttsBody = useMemo(
    () =>
      myVoice?.enabled && myVoice.voiceId
        ? { apiKey: myVoice.apiKey, voiceId: myVoice.voiceId }
        : { voice: voice.ttsVoice },
    [myVoice, voice.ttsVoice],
  );

  const speak = useCallback(
    async (id: string, text: string) => {
      if (!text) return;
      setSpeakingId(id);
      try {
        const res = await fetch(apiUrl("/api/speak"), {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ text, ...ttsBody }),
        });
        if (!res.ok) throw new Error("تعذّر توليد الصوت الآن");
        const blob = await res.blob();
        audioRef.current?.pause();
        const audio = new Audio(URL.createObjectURL(blob));
        audioRef.current = audio;
        audio.onended = () => setSpeakingId(null);
        await audio.play();
      } catch {
        setSpeakingId(null);
      }
    },
    [ttsBody],
  );

  /** Reads every finished reply out loud on its own, no button needed. */
  useEffect(() => {
    if (status !== "ready") return;
    const last = messages[messages.length - 1];
    if (!last || last.role !== "assistant") return;
    if (spokenRef.current === last.id) return;
    const text = textOf(last);
    if (!text || !navigator.onLine) return;
    spokenRef.current = last.id;
    void speak(last.id, text);
  }, [messages, status, speak]);

  /** Detects practical requests (tools, links, code) and performs them on the device. */
  const handleIntent = useCallback(
    async (text: string) => {
      const tools = loadTools();

      // Remember any link the user mentions, so "شغل جوجل" works next time.
      const urls = text.match(URL_RE);
      urls?.forEach((u) => rememberLink(u));

      // Offline shortcut: a saved short name still opens without the model.
      if (!navigator.onLine) {
        const alias = findAlias(text);
        if (alias && /شغل|افتح|ادخل/.test(text)) {
          void openUrl(alias.url);
          addNote(`فتحت ${alias.name}`);
        }
        return;
      }

      try {
        const res = await fetch(apiUrl("/api/intent"), {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            message: text,
            nowIso: new Date().toISOString(),
            tools: toolCatalogue(tools),
            aliases: loadAliases().map((a) => ({ name: a.name, url: a.url })),
          }),
        });
        if (!res.ok) return;
        const intent = (await res.json()) as IntentResult;

        if (intent.action === "run_tool" && intent.toolId) {
          const tool = tools.find((t) => t.id === intent.toolId);
          if (!tool) return;
          addNote(`أشغّل أداة «${tool.name}»…`);
          try {
            const run = await runTool(tool, intent.toolInput ?? text, addNote);
            if (run.html) setPreview(run.html);
            addNote(`نتيجة «${tool.name}»:\n${run.output}`);
          } catch (e) {
            addNote(`فشل تشغيل «${tool.name}»: ${e instanceof Error ? e.message : "خطأ"}`);
          }
          return;
        }

        if (intent.action === "open_link" && intent.url) {
          const url = normalizeUrl(intent.url);
          rememberLink(url);
          void openUrl(url);
          addNote(`فتحت الرابط: ${intent.url}`);
          return;
        }

        if (intent.action === "schedule_link" && intent.url) {
          const at = Date.now() + Math.max(5, intent.delaySeconds ?? 60) * 1000;
          const task: ScheduledLink = {
            id: `${Date.now()}`,
            url: normalizeUrl(intent.url),
            at,
            note: intent.note ?? undefined,
            done: false,
          };
          rememberLink(task.url);
          setTasks((prev) => {
            const next = [...prev, task];
            saveTasks(next);
            return next;
          });
          scheduleTask(task);
          addNote(`سأفتح الرابط الساعة ${timeLabel(at)}`);
          return;
        }

        if (intent.action === "run_code" && intent.code) {
          addNote(`أشغّل كود ${intent.language === "python" ? "Python" : "JavaScript"}…`);
          try {
            const output = await runCode(intent.code, intent.language ?? "python");
            addNote(`نتيجة التنفيذ:\n${output}`);
          } catch (e) {
            addNote(`فشل التنفيذ: ${e instanceof Error ? e.message : "خطأ"}`);
          }
        }
      } catch {
        /* intents are best-effort */
      }
    },
    [addNote, scheduleTask],
  );

  const submit = (text: string) => {
    const value = text.trim();
    if (!value) return;
    setError(null);
    setInput("");

    // Teaching works with or without internet, and is remembered forever.
    const lesson = parseLesson(value);
    if (lesson) {
      addLesson(lesson.question, lesson.answer);
      setMessages([
        ...messages,
        localMessage("user", value),
        localMessage("assistant", `حفظتها يا أخي: إذا سألتني عن «${lesson.question}» سأجيب بما علّمتني.`),
      ]);
      return;
    }

    if (!navigator.onLine) {
      const reply = offlineAnswer(value, memoryRef.current);
      setMessages([...messages, localMessage("user", value), localMessage("assistant", reply)]);
      void handleIntent(value);
      return;
    }

    void sendMessage({ text: value });
    void handleIntent(value);
  };

  const startRecording = async () => {
    setError(null);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const chunks: Blob[] = [];
      const recorder = new MediaRecorder(stream);
      recorder.ondataavailable = (e) => {
        if (e.data.size) chunks.push(e.data);
      };
      recorder.onstop = async () => {
        stream.getTracks().forEach((t) => t.stop());
        setRecording(false);
        const blob = new Blob(chunks, { type: "audio/webm" });
        if (blob.size < 2048) {
          setError("التسجيل قصير جدًا");
          return;
        }
        setTranscribing(true);
        try {
          const form = new FormData();
          form.append("audio", new File([blob], "recording.webm", { type: "audio/webm" }));
          const res = await fetch(apiUrl("/api/transcribe"), { method: "POST", body: form });
          const data = (await res.json()) as { text?: string; error?: string };
          if (!res.ok || !data.text) throw new Error(data.error || "تعذّر فهم التسجيل");
          // Sent straight away — no need to press send.
          submit(data.text);
        } catch (e) {
          setError(e instanceof Error ? e.message : "تعذّر فهم التسجيل");
        } finally {
          setTranscribing(false);
        }
      };
      recorderRef.current = recorder;
      recorder.start();
      setRecording(true);
    } catch {
      setError("اسمح باستخدام المايك لتتحدث بصوتك");
    }
  };

  const openThread = (id: string) => {
    setDrawerOpen(false);
    void navigate({ to: "/c/$threadId", params: { threadId: id } });
  };

  const startNewThread = () => {
    const thread = createThread();
    setThreads(loadThreads());
    openThread(thread.id);
  };

  const removeThread = (id: string) => {
    deleteThread(id);
    const rest = loadThreads();
    setThreads(rest);
    if (id === threadId) {
      const next = rest[0] ?? createThread();
      setThreads(loadThreads());
      openThread(next.id);
    }
  };

  const chooseBackground = (bg: Background) => {
    setBackground(bg);
    saveBackground(bg);
    setBgOpen(false);
  };

  const pendingTasks = tasks.filter((t) => !t.done);

  return (
    <BrandCanvas background={background}>
      <div className="flex min-h-[100dvh] flex-col px-4 pt-6 pb-4">
        <div className="mb-3 flex items-center justify-between rounded-[1.5rem] glass-panel px-3 py-3">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setDrawerOpen(true)}
              aria-label="المحادثات السابقة"
              className="grid size-10 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
            >
              <Menu className="size-4" />
            </button>
            <BrandMark className="size-9 rounded-full" />
            <div>
              <p className="text-sm font-semibold leading-none">مساعد أبو مظلوم</p>
              <p className="mt-1 text-[11px] text-primary">
                {!online
                  ? "بدون إنترنت · أعمل من ذاكرتي"
                  : status === "streaming"
                    ? "يكتب الآن…"
                    : "متصل الآن"}
              </p>
            </div>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setToolsOpen(true)}
              aria-label="أدواتي"
              className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
            >
              <Wrench className="size-4" />
            </button>
            <button
              type="button"
              onClick={() => setBgOpen(true)}
              aria-label="خلفية المحادثة"
              className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
            >
              <Palette className="size-4" />
            </button>
            <button
              type="button"
              onClick={() => setDevOpen(true)}
              aria-label="معلومات المطور"
              className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
            >
              <Info className="size-4" />
            </button>
            <button
              type="button"
              onClick={() => setStudioOpen(true)}
              aria-label="صوتي"
              className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
            >
              <Settings2 className="size-4" />
            </button>
          </div>
        </div>

        {!online ? (
          <div className="mb-2 flex items-center gap-2 rounded-2xl border border-border bg-muted px-4 py-2 text-xs text-muted-foreground">
            <WifiOff className="size-3.5" /> بدون إنترنت: أجيب من ذاكرتي ودروسك، وأشغّل أدواتك
            المحفوظة.
          </div>
        ) : null}

        {pendingTasks.length ? (
          <div className="mb-2 rounded-2xl border border-primary/30 bg-primary/10 px-4 py-2 text-xs text-primary">
            مواعيد قادمة:{" "}
            {pendingTasks.map((t) => `${timeLabel(t.at)} · ${t.url}`).join(" — ")}
          </div>
        ) : null}

        <div className="sheen relative flex min-h-0 flex-1 flex-col rounded-[2rem] glass-panel p-3">
          <Conversation className="relative flex-1">
            <ConversationContent className="flex flex-col gap-3 p-1">
              {messages.length === 0 ? (
                <div className="rise mt-10 flex flex-col items-center gap-3 px-6 text-center">
                  <BrandMark className="size-16 rounded-2xl" />
                  <p className="text-base font-semibold">أنا مساعد أبو مظلوم، تحت أمرك يا أخي</p>
                  <p className="text-sm text-muted-foreground">
                    تحدّث بالمايك فأرسل كلامك وأرد بصوتي مباشرة. أضف أدواتك بشرحها وأنا أفهم
                    متى أشغّلها، وأفتح الروابط بأسمائها وفي وقتها.
                  </p>
                </div>
              ) : null}

              {messages.map((message) => {
                const text = textOf(message);
                if (message.role === "user") {
                  return (
                    <div key={message.id} className="rise flex items-end justify-end gap-2">
                      <Message from="user" className="max-w-[75%] [&>div]:bg-transparent">
                        <MessageContent className="brand-gradient rounded-2xl rounded-bl-md px-4 py-3 text-sm font-medium leading-relaxed text-primary-foreground">
                          {text}
                        </MessageContent>
                      </Message>
                      <img
                        src={profile.photo}
                        alt="صورتك"
                        className="size-10 shrink-0 rounded-full object-cover outline outline-offset-[-1px] outline-border"
                      />
                    </div>
                  );
                }

                return (
                  <div key={message.id} className="rise flex items-end gap-2">
                    <BrandMark className="size-10 shrink-0 rounded-full" />
                    <Message from="assistant" className="max-w-[80%]">
                      <MessageContent className="rounded-2xl rounded-br-md border border-border bg-secondary px-4 py-3 text-sm leading-relaxed">
                        <MessageResponse>{text}</MessageResponse>
                        {text ? (
                          <button
                            type="button"
                            onClick={() => void speak(message.id, text)}
                            className="mt-3 inline-flex items-center gap-2 rounded-full border border-primary/40 bg-primary/15 px-3 py-1.5 text-xs font-semibold text-primary"
                          >
                            {speakingId === message.id ? (
                              <Loader2 className="size-3.5 animate-spin" />
                            ) : (
                              <Volume2 className="size-3.5" />
                            )}
                            أعد السماع
                          </button>
                        ) : null}
                      </MessageContent>
                    </Message>
                  </div>
                );
              })}

              {notes.map((note, i) => (
                <div
                  key={`${note}-${i}`}
                  className="mx-auto max-w-[90%] whitespace-pre-wrap rounded-2xl border border-border bg-muted px-4 py-2 text-center text-xs text-muted-foreground"
                >
                  {note}
                </div>
              ))}

              {status === "submitted" ? (
                <div className="flex items-end gap-2">
                  <BrandMark className="size-10 shrink-0 rounded-full" />
                  <div className="rounded-2xl rounded-br-md border border-border bg-secondary px-4 py-3">
                    <Shimmer className="text-sm">يفكّر…</Shimmer>
                  </div>
                </div>
              ) : null}
            </ConversationContent>
            <ConversationScrollButton className="brand-gradient size-10 border-0 text-primary-foreground shadow-lg" />
          </Conversation>

          {error ? <p className="px-2 pb-1 text-xs text-destructive">{error}</p> : null}

          <PromptInput
            className="mt-2 rounded-3xl border border-border bg-secondary"
            onSubmit={(_, event) => {
              event.preventDefault();
              submit(input);
            }}
          >
            <PromptInputTextarea
              ref={textareaRef}
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="اكتب أو تحدّث بالمايك… (علّمني: السؤال = الجواب)"
              autoFocus
              className="bg-transparent text-sm"
            />
            <PromptInputFooter className="justify-between border-0">
              <button
                type="button"
                onClick={() => (recording ? recorderRef.current?.stop() : void startRecording())}
                aria-label={recording ? "إيقاف التسجيل" : "التحدث بالمايك"}
                className={
                  recording
                    ? "grid size-9 place-items-center rounded-full bg-destructive text-primary-foreground"
                    : "grid size-9 place-items-center rounded-full border border-border bg-muted text-muted-foreground"
                }
              >
                {transcribing ? (
                  <Loader2 className="size-4 animate-spin" />
                ) : recording ? (
                  <Square className="size-3.5" />
                ) : (
                  <Mic className="size-4" />
                )}
              </button>
              <PromptInputSubmit
                status={status}
                onStop={stop}
                disabled={status === "ready" && !input.trim()}
                className="brand-gradient text-primary-foreground"
              />
            </PromptInputFooter>
          </PromptInput>
        </div>
      </div>

      {drawerOpen ? (
        <div className="fixed inset-0 z-40 flex bg-background/80 backdrop-blur-sm">
          <div className="rise h-full w-[82%] max-w-xs overflow-y-auto glass-panel p-4">
            <div className="flex items-center justify-between">
              <p className="text-base font-bold">محادثاتي</p>
              <button
                type="button"
                onClick={() => setDrawerOpen(false)}
                aria-label="إغلاق"
                className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
              >
                <X className="size-4" />
              </button>
            </div>
            <button
              type="button"
              onClick={startNewThread}
              className="brand-gradient mt-4 flex w-full items-center justify-center gap-2 rounded-2xl py-3 text-sm font-bold text-primary-foreground"
            >
              <Plus className="size-4" /> محادثة جديدة
            </button>
            <div className="mt-4 flex flex-col gap-2">
              {threads.map((thread) => (
                <div
                  key={thread.id}
                  className={
                    thread.id === threadId
                      ? "flex items-center gap-2 rounded-2xl border border-primary/50 bg-primary/15 px-3 py-2"
                      : "flex items-center gap-2 rounded-2xl border border-border bg-secondary px-3 py-2"
                  }
                >
                  <button
                    type="button"
                    onClick={() => openThread(thread.id)}
                    className="min-w-0 flex-1 text-start"
                  >
                    <p className="truncate text-sm font-semibold">{thread.title}</p>
                    <p className="text-[11px] text-muted-foreground">
                      {new Date(thread.updatedAt).toLocaleString("ar")}
                    </p>
                  </button>
                  <button
                    type="button"
                    onClick={() => removeThread(thread.id)}
                    aria-label="حذف المحادثة"
                    className="grid size-8 place-items-center rounded-full text-destructive"
                  >
                    <Trash2 className="size-4" />
                  </button>
                </div>
              ))}
            </div>
          </div>
          <button
            type="button"
            aria-label="إغلاق"
            className="h-full flex-1"
            onClick={() => setDrawerOpen(false)}
          />
        </div>
      ) : null}

      {bgOpen ? (
        <div className="fixed inset-0 z-50 flex items-end bg-background/80 backdrop-blur-sm">
          <div className="w-full rounded-t-[2rem] glass-panel p-5">
            <div className="mb-4 flex items-center justify-between">
              <p className="text-base font-semibold">خلفية المحادثة</p>
              <button
                type="button"
                onClick={() => setBgOpen(false)}
                aria-label="إغلاق"
                className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
              >
                <X className="size-4" />
              </button>
            </div>
            <div className="grid grid-cols-2 gap-2">
              {BACKGROUNDS.map((bg) => (
                <button
                  key={bg.id}
                  type="button"
                  onClick={() => chooseBackground(bg.id)}
                  className={
                    background === bg.id
                      ? "rounded-2xl brand-gradient px-4 py-3 text-sm font-semibold text-primary-foreground"
                      : "rounded-2xl border border-border bg-secondary px-4 py-3 text-sm text-muted-foreground"
                  }
                >
                  {bg.name}
                </button>
              ))}
            </div>
          </div>
        </div>
      ) : null}

      {preview ? (
        <div className="fixed inset-0 z-50 flex flex-col bg-background/95 p-3">
          <button
            type="button"
            onClick={() => setPreview(null)}
            className="mb-2 self-end rounded-full border border-border bg-secondary px-4 py-2 text-xs"
          >
            إغلاق العرض
          </button>
          <iframe
            title="عرض الأداة"
            srcDoc={preview}
            sandbox="allow-scripts"
            className="flex-1 rounded-2xl border border-border bg-white"
          />
        </div>
      ) : null}

      {toolsOpen ? <ToolsStudio onClose={() => setToolsOpen(false)} /> : null}
      {studioOpen ? (
        <VoiceStudio onClose={() => setStudioOpen(false)} onSaved={(v) => setMyVoice(v)} />
      ) : null}
      {devOpen ? <DeveloperCard onClose={() => setDevOpen(false)} /> : null}
    </BrandCanvas>
  );
}
