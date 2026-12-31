export type VoiceId = "lina" | "samer" | "noor";

export type Voice = {
  id: VoiceId;
  name: string;
  tagline: string;
  /** Gateway TTS voice */
  ttsVoice: string;
};

export const VOICES: Voice[] = [
  { id: "lina", name: "صوت «لينا»", tagline: "ناعم ودود · أنثوي", ttsVoice: "coral" },
  { id: "samer", name: "صوت «سامر»", tagline: "واثق وهادئ · ذكوري", ttsVoice: "onyx" },
  { id: "noor", name: "صوت «نور»", tagline: "حيوي ومشرق · محايد", ttsVoice: "shimmer" },
];

export type Profile = {
  voice: VoiceId;
  /** data URL of the user's uploaded photo */
  photo: string;
  name?: string | undefined;
};

/** The user's own cloned voice (ElevenLabs), stored on the device only. */
export type MyVoice = {
  apiKey: string;
  voiceId?: string | undefined;
  label?: string | undefined;
  /** use the cloned voice for replies instead of the preset voice */
  enabled: boolean;
};

export type Thread = { id: string; title: string; updatedAt: number };

export type ScheduledLink = {
  id: string;
  url: string;
  at: number;
  note?: string | undefined;
  done: boolean;
};

const PROFILE_KEY = "noor.profile";
const MEMORY_KEY = "noor.memory";
const MYVOICE_KEY = "noor.myvoice";
const THREADS_KEY = "noor.threads";
const TASKS_KEY = "noor.tasks";
const threadKey = (id: string) => `noor.thread.${id}`;
/** legacy single-conversation store, migrated into the first thread */
const LEGACY_MESSAGES_KEY = "noor.messages";

function read<T>(key: string): T | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : null;
  } catch {
    return null;
  }
}

function write(key: string, value: unknown) {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch {
    /* storage full or unavailable */
  }
}

function remove(key: string) {
  if (typeof window !== "undefined") window.localStorage.removeItem(key);
}

export const loadProfile = () => read<Profile>(PROFILE_KEY);
export const saveProfile = (profile: Profile) => write(PROFILE_KEY, profile);
export const clearProfile = () => remove(PROFILE_KEY);

export const loadMemory = () => read<string[]>(MEMORY_KEY) ?? [];
export const saveMemory = (facts: string[]) => write(MEMORY_KEY, facts.slice(-60));

export const loadMyVoice = () => read<MyVoice>(MYVOICE_KEY);
export const saveMyVoice = (voice: MyVoice) => write(MYVOICE_KEY, voice);
export const clearMyVoice = () => remove(MYVOICE_KEY);

export const newId = () =>
  `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 8)}`;

export function loadThreads(): Thread[] {
  const threads = read<Thread[]>(THREADS_KEY);
  if (threads?.length) return [...threads].sort((a, b) => b.updatedAt - a.updatedAt);

  // migrate the old single conversation, if any
  const legacy = read<unknown[]>(LEGACY_MESSAGES_KEY);
  if (legacy?.length) {
    const thread: Thread = { id: newId(), title: "محادثتي الأولى", updatedAt: Date.now() };
    write(THREADS_KEY, [thread]);
    write(threadKey(thread.id), legacy);
    remove(LEGACY_MESSAGES_KEY);
    return [thread];
  }
  return [];
}

export const saveThreads = (threads: Thread[]) => write(THREADS_KEY, threads);

export function createThread(title = "محادثة جديدة"): Thread {
  const thread: Thread = { id: newId(), title, updatedAt: Date.now() };
  saveThreads([thread, ...loadThreads()]);
  write(threadKey(thread.id), []);
  return thread;
}

export function touchThread(id: string, title?: string) {
  const threads = loadThreads();
  const next = threads.map((t) =>
    t.id === id ? { ...t, updatedAt: Date.now(), title: title?.trim() || t.title } : t,
  );
  saveThreads(next);
  return next;
}

export function deleteThread(id: string) {
  saveThreads(loadThreads().filter((t) => t.id !== id));
  remove(threadKey(id));
}

export const loadThreadMessages = <T>(id: string) => read<T[]>(threadKey(id)) ?? [];
export const saveThreadMessages = (id: string, messages: unknown[]) =>
  write(threadKey(id), messages);

export const loadTasks = () => read<ScheduledLink[]>(TASKS_KEY) ?? [];
export const saveTasks = (tasks: ScheduledLink[]) => write(TASKS_KEY, tasks.slice(-40));

export const voiceById = (id: VoiceId | undefined): Voice =>
  VOICES.find((v) => v.id === id) ?? (VOICES[0] as Voice);
