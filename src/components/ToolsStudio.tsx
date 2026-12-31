import JSZip from "jszip";
import { FileUp, Loader2, Plus, Trash2, Wrench, X } from "lucide-react";
import { useEffect, useState } from "react";

import {
  addTool,
  loadTools,
  removeTool,
  type Tool,
  type ToolFile,
  type ToolLanguage,
} from "@/lib/tools";

const LANGUAGES: { id: ToolLanguage; name: string }[] = [
  { id: "python", name: "Python" },
  { id: "javascript", name: "JavaScript" },
  { id: "html", name: "HTML / CSS" },
];

const TEXT_EXT = /\.(py|js|mjs|cjs|ts|json|txt|md|html|htm|css|csv|yml|yaml|cfg|ini|toml)$/i;

const guessLanguage = (path: string): ToolLanguage =>
  /\.py$/i.test(path) ? "python" : /\.(html?|css)$/i.test(path) ? "html" : "javascript";

function pickEntry(files: ToolFile[]): ToolFile | undefined {
  const preferred = ["main.py", "app.py", "run.py", "index.html", "index.js", "main.js"];
  for (const name of preferred) {
    const hit = files.find((f) => f.path.toLowerCase().endsWith(name));
    if (hit) return hit;
  }
  return files.find((f) => /\.(py|html?|js)$/i.test(f.path));
}

export function ToolsStudio({ onClose }: { onClose: () => void }) {
  const [tools, setTools] = useState<Tool[]>([]);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [language, setLanguage] = useState<ToolLanguage>("python");
  const [entry, setEntry] = useState("");
  const [files, setFiles] = useState<ToolFile[]>([]);
  const [requirements, setRequirements] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => setTools(loadTools()), []);

  const handleFiles = async (list: FileList | null) => {
    if (!list?.length) return;
    setError(null);
    setBusy(true);
    try {
      const collected: ToolFile[] = [];
      let reqs = "";
      for (const file of Array.from(list)) {
        if (/\.zip$/i.test(file.name)) {
          const zip = await JSZip.loadAsync(await file.arrayBuffer());
          const entries = Object.values(zip.files).filter((e) => !e.dir);
          for (const item of entries) {
            if (!TEXT_EXT.test(item.name)) continue;
            const content = await item.async("string");
            if (/requirements\.txt$/i.test(item.name)) reqs = content;
            else collected.push({ path: item.name, content });
          }
        } else if (TEXT_EXT.test(file.name)) {
          const content = await file.text();
          if (/requirements\.txt$/i.test(file.name)) reqs = content;
          else collected.push({ path: file.name, content });
        }
      }
      if (!collected.length && !reqs) throw new Error("لم أجد ملفات نصية داخل ما أضفته");
      setFiles(collected);
      if (reqs) setRequirements(reqs.split(/\r?\n/).filter(Boolean).join("\n"));
      const main = pickEntry(collected);
      if (main) {
        setEntry(main.content);
        setLanguage(guessLanguage(main.path));
        if (!name) setName(main.path.split("/").pop() ?? main.path);
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : "تعذّر قراءة الملفات");
    } finally {
      setBusy(false);
    }
  };

  const save = () => {
    if (!name.trim() || !description.trim() || !entry.trim()) {
      setError("أحتاج اسم الأداة، شرحها، وكودها أو ملفاتها");
      return;
    }
    addTool({
      name: name.trim(),
      description: description.trim(),
      language,
      entry: entry.trim(),
      entryPath: files.length ? pickEntry(files)?.path : undefined,
      files: files.length ? files : [{ path: `tool.${language === "python" ? "py" : "txt"}`, content: entry }],
      requirements: requirements
        .split(/\r?\n|,/)
        .map((r) => r.trim())
        .filter((r) => r && !r.startsWith("#")),
    });
    setTools(loadTools());
    setName("");
    setDescription("");
    setEntry("");
    setFiles([]);
    setRequirements("");
    setError(null);
  };

  const drop = (id: string) => {
    removeTool(id);
    setTools(loadTools());
  };

  return (
    <div className="fixed inset-0 z-50 flex items-end bg-background/80 backdrop-blur-sm">
      <div className="max-h-[92dvh] w-full overflow-y-auto rounded-t-[2rem] glass-panel p-5">
        <div className="mb-4 flex items-center justify-between">
          <p className="flex items-center gap-2 text-base font-semibold">
            <Wrench className="size-4 text-primary" /> أدواتي
          </p>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="grid size-9 place-items-center rounded-full border border-border bg-secondary text-muted-foreground"
          >
            <X className="size-4" />
          </button>
        </div>

        <p className="mb-4 text-xs leading-relaxed text-muted-foreground">
          أضف أداة مع شرحها بكلامك، وبعدها اطلب المهمة بكلام عادي — سأفهم من الشرح أي أداة
          أشغّل بدون أن تذكر اسمها.
        </p>

        <div className="space-y-3">
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="اسم الأداة (مثال: فحص المواقع)"
            className="w-full rounded-2xl border border-border bg-secondary px-4 py-3 text-sm outline-none"
          />
          <textarea
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={3}
            placeholder="شرح الأداة: متى تُستخدم وماذا تفعل — مثال: أداة فحص المواقع، أعطها رابط موقع وتفحصه وتعطي تقريرًا."
            className="w-full rounded-2xl border border-border bg-secondary px-4 py-3 text-sm outline-none"
          />
          <div className="flex gap-2">
            {LANGUAGES.map((l) => (
              <button
                key={l.id}
                type="button"
                onClick={() => setLanguage(l.id)}
                className={
                  language === l.id
                    ? "flex-1 rounded-2xl brand-gradient px-3 py-2 text-xs font-semibold text-primary-foreground"
                    : "flex-1 rounded-2xl border border-border bg-secondary px-3 py-2 text-xs text-muted-foreground"
                }
              >
                {l.name}
              </button>
            ))}
          </div>

          <label className="flex cursor-pointer items-center justify-center gap-2 rounded-2xl border border-dashed border-primary/40 bg-primary/10 px-4 py-4 text-xs font-semibold text-primary">
            {busy ? <Loader2 className="size-4 animate-spin" /> : <FileUp className="size-4" />}
            إضافة ملف أو مشروع كامل (ZIP)
            <input
              type="file"
              multiple
              accept=".zip,.py,.js,.ts,.html,.css,.txt,.json,.md,.csv"
              className="hidden"
              onChange={(e) => void handleFiles(e.target.files)}
            />
          </label>

          {files.length ? (
            <p className="text-[11px] text-muted-foreground">
              {files.length} ملف محفوظ داخل الجهاز: {files.slice(0, 4).map((f) => f.path).join(" · ")}
              {files.length > 4 ? " …" : ""}
            </p>
          ) : null}

          <textarea
            value={entry}
            onChange={(e) => setEntry(e.target.value)}
            rows={5}
            dir="ltr"
            placeholder={"# الكود الرئيسي — المتغير INPUT فيه كلامي أو الرابط\nprint(INPUT)"}
            className="w-full rounded-2xl border border-border bg-secondary px-4 py-3 text-left font-mono text-xs outline-none"
          />
          <textarea
            value={requirements}
            onChange={(e) => setRequirements(e.target.value)}
            rows={2}
            dir="ltr"
            placeholder={"المكتبات (سطر لكل مكتبة) — requests\nbeautifulsoup4"}
            className="w-full rounded-2xl border border-border bg-secondary px-4 py-3 text-left font-mono text-xs outline-none"
          />

          {error ? <p className="text-xs text-destructive">{error}</p> : null}

          <button
            type="button"
            onClick={save}
            className="flex w-full items-center justify-center gap-2 rounded-2xl brand-gradient px-4 py-3 text-sm font-semibold text-primary-foreground"
          >
            <Plus className="size-4" /> حفظ الأداة في الجهاز
          </button>
        </div>

        {tools.length ? (
          <div className="mt-5 space-y-2">
            <p className="text-xs font-semibold text-muted-foreground">الأدوات المحفوظة</p>
            {tools.map((tool) => (
              <div
                key={tool.id}
                className="flex items-start justify-between gap-3 rounded-2xl border border-border bg-secondary px-4 py-3"
              >
                <div className="min-w-0">
                  <p className="truncate text-sm font-semibold">{tool.name}</p>
                  <p className="mt-1 line-clamp-2 text-[11px] text-muted-foreground">
                    {tool.description}
                  </p>
                  <p className="mt-1 text-[10px] text-primary">
                    {tool.language} · {tool.files.length} ملف
                    {tool.requirements.length ? ` · ${tool.requirements.length} مكتبة` : ""}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => drop(tool.id)}
                  aria-label={`حذف ${tool.name}`}
                  className="grid size-8 shrink-0 place-items-center rounded-full border border-border bg-muted text-muted-foreground"
                >
                  <Trash2 className="size-3.5" />
                </button>
              </div>
            ))}
          </div>
        ) : null}
      </div>
    </div>
  );
}
