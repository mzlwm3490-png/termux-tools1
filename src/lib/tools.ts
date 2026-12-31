/** Tools the user adds from inside the app (single file, pasted code, or a whole ZIP project). */

export type ToolLanguage = "python" | "javascript" | "html";

export type ToolFile = { path: string; content: string };

export type Tool = {
  id: string;
  name: string;
  /** The user's own explanation — this is what lets the assistant pick the tool without being told its name. */
  description: string;
  language: ToolLanguage;
  /** main file contents */
  entry: string;
  entryPath?: string | undefined;
  files: ToolFile[];
  /** python package names, e.g. from a requirements.txt */
  requirements: string[];
  createdAt: number;
};

/** A short name for a link, so "شغل جوجل" works later. */
export type LinkAlias = { id: string; name: string; url: string };

export type Background =
  | "aurora"
  | "midnight"
  | "ember"
  | "forest"
  | "plain";

const TOOLS_KEY = "noor.tools";
const ALIASES_KEY = "noor.aliases";
const BG_KEY = "noor.background";
const OFFLINE_KEY = "noor.lessons";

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
  if (typeof window === "undefined") return true;
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
    return true;
  } catch {
    return false;
  }
}

export const newId = () =>
  `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 8)}`;

export const loadTools = (): Tool[] => read<Tool[]>(TOOLS_KEY) ?? [];
export const saveTools = (tools: Tool[]) => write(TOOLS_KEY, tools);

export function addTool(tool: Omit<Tool, "id" | "createdAt">): Tool {
  const full: Tool = { ...tool, id: newId(), createdAt: Date.now() };
  saveTools([full, ...loadTools()]);
  return full;
}

export function removeTool(id: string) {
  saveTools(loadTools().filter((t) => t.id !== id));
}

export const loadAliases = (): LinkAlias[] => read<LinkAlias[]>(ALIASES_KEY) ?? [];
export const saveAliases = (aliases: LinkAlias[]) => write(ALIASES_KEY, aliases);

/** Remembers a link under a friendly name derived from its host, unless it already exists. */
export function rememberLink(url: string, name?: string): LinkAlias {
  const aliases = loadAliases();
  const clean = /^https?:\/\//i.test(url) ? url : `https://${url}`;
  const existing = aliases.find((a) => a.url === clean);
  if (existing) return existing;
  let label = name?.trim();
  if (!label) {
    try {
      label = new URL(clean).hostname.replace(/^www\./, "").split(".")[0] ?? clean;
    } catch {
      label = clean;
    }
  }
  const alias: LinkAlias = { id: newId(), name: label, url: clean };
  saveAliases([alias, ...aliases].slice(0, 80));
  return alias;
}

export function findAlias(query: string): LinkAlias | undefined {
  const q = query.trim().toLowerCase();
  if (!q) return undefined;
  return loadAliases().find(
    (a) => q.includes(a.name.toLowerCase()) || a.name.toLowerCase().includes(q),
  );
}

export const loadBackground = (): Background => read<Background>(BG_KEY) ?? "aurora";
export const saveBackground = (bg: Background) => write(BG_KEY, bg);

export const BACKGROUNDS: { id: Background; name: string }[] = [
  { id: "aurora", name: "شفق أخضر" },
  { id: "midnight", name: "ليل بنفسجي" },
  { id: "ember", name: "جمر أحمر" },
  { id: "forest", name: "غابة هادئة" },
  { id: "plain", name: "سادة داكن" },
];

/** Lessons the user teaches directly; usable with no internet. */
export type Lesson = { id: string; question: string; answer: string };

export const loadLessons = (): Lesson[] => read<Lesson[]>(OFFLINE_KEY) ?? [];
export const saveLessons = (lessons: Lesson[]) => write(OFFLINE_KEY, lessons.slice(-300));

export function addLesson(question: string, answer: string) {
  const lessons = loadLessons();
  const next = [...lessons, { id: newId(), question: question.trim(), answer: answer.trim() }];
  saveLessons(next);
  return next;
}

/** Best local answer with no internet: memory facts + taught lessons. */
export function offlineAnswer(question: string, memory: string[]): string {
  const q = question.trim().toLowerCase();
  const words = q.split(/\s+/).filter((w) => w.length > 2);
  const score = (text: string) =>
    words.reduce((sum, w) => (text.toLowerCase().includes(w) ? sum + 1 : sum), 0);

  const lesson = loadLessons()
    .map((l) => ({ l, s: score(l.question) }))
    .sort((a, b) => b.s - a.s)[0];
  if (lesson && lesson.s > 0) return lesson.l.answer;

  const facts = memory.filter((f) => score(f) > 0).slice(0, 4);
  if (facts.length) return `من الذي أعرفه عنك يا أخي:\n- ${facts.join("\n- ")}`;

  return "أنا الآن بدون إنترنت يا أخي. علّمني الجواب بكتابة: علّمني: السؤال = الجواب، وسأتذكره دائمًا.";
}

/** Catalogue sent to the model so it can choose a tool from the user's own description. */
export const toolCatalogue = (tools: Tool[]) =>
  tools.map((t) => ({
    id: t.id,
    name: t.name,
    description: t.description,
    language: t.language,
  }));
