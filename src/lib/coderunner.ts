/** Runs code on the device: Python through Pyodide, JavaScript sandboxed, HTML/CSS in a preview frame. */

import type { Tool } from "@/lib/tools";

type PyodideFS = {
  mkdirTree: (path: string) => void;
  writeFile: (path: string, data: string, opts?: { encoding: string }) => void;
};

type Pyodide = {
  runPythonAsync: (code: string) => Promise<unknown>;
  setStdout: (options: { batched: (line: string) => void }) => void;
  setStderr: (options: { batched: (line: string) => void }) => void;
  loadPackage: (name: string) => Promise<void>;
  pyimport: (name: string) => { install: (packages: string[]) => Promise<void> };
  FS: PyodideFS;
};

declare global {
  interface Window {
    loadPyodide?: (options: { indexURL: string }) => Promise<Pyodide>;
  }
}

const PYODIDE_VERSION = "0.26.4";
const PYODIDE_URL = `https://cdn.jsdelivr.net/pyodide/v${PYODIDE_VERSION}/full/`;

let pyodidePromise: Promise<Pyodide> | null = null;
const installed = new Set<string>();

function loadScript(src: string) {
  return new Promise<void>((resolve, reject) => {
    const existing = document.querySelector<HTMLScriptElement>(`script[src="${src}"]`);
    if (existing) {
      if (window.loadPyodide) return resolve();
      existing.addEventListener("load", () => resolve(), { once: true });
      existing.addEventListener("error", () => reject(new Error("script load failed")), {
        once: true,
      });
      return;
    }
    const script = document.createElement("script");
    script.src = src;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error("script load failed"));
    document.head.append(script);
  });
}

async function getPyodide(): Promise<Pyodide> {
  if (!pyodidePromise) {
    pyodidePromise = (async () => {
      await loadScript(`${PYODIDE_URL}pyodide.js`);
      if (!window.loadPyodide) throw new Error("Pyodide unavailable");
      return window.loadPyodide({ indexURL: PYODIDE_URL });
    })();
  }
  return pyodidePromise;
}

/** Downloads Python packages once; afterwards they stay in the browser cache for offline runs. */
export async function installPythonPackages(packages: string[], onLog?: (line: string) => void) {
  const wanted = packages
    .map((p) => p.trim())
    .filter((p) => p && !p.startsWith("#") && !installed.has(p));
  if (!wanted.length) return;
  const py = await getPyodide();
  await py.loadPackage("micropip");
  const micropip = py.pyimport("micropip");
  for (const pkg of wanted) {
    try {
      await micropip.install([pkg]);
      installed.add(pkg);
      onLog?.(`تم تحميل المكتبة ${pkg}`);
    } catch {
      onLog?.(`تعذّر تحميل المكتبة ${pkg} (تحتاج إنترنت أو غير مدعومة)`);
    }
  }
}

export async function runCode(
  code: string,
  language: "python" | "javascript",
): Promise<string> {
  const lines: string[] = [];
  if (language === "python") {
    const py = await getPyodide();
    py.setStdout({ batched: (line) => lines.push(line) });
    py.setStderr({ batched: (line) => lines.push(line) });
    const value = await py.runPythonAsync(code);
    if (value !== undefined && value !== null) lines.push(String(value));
  } else {
    const log = (...args: unknown[]) =>
      lines.push(args.map((a) => (typeof a === "string" ? a : JSON.stringify(a))).join(" "));
    // eslint-disable-next-line no-new-func
    const fn = new Function("console", `"use strict";return (async () => {${code}})();`);
    const value = await fn({ log, info: log, warn: log, error: log });
    if (value !== undefined) lines.push(String(value));
  }
  return lines.join("\n").trim() || "تم التنفيذ بدون مخرجات.";
}

export type ToolRun = { output: string; html?: string };

/** Runs a saved tool, passing whatever the user said as its input. */
export async function runTool(
  tool: Tool,
  input: string,
  onLog?: (line: string) => void,
): Promise<ToolRun> {
  if (tool.language === "html") {
    const css = tool.files.find((f) => f.path.endsWith(".css"))?.content ?? "";
    const js = tool.files.find((f) => f.path.endsWith(".js"))?.content ?? "";
    const html = tool.entry.includes("<html")
      ? tool.entry
      : `<!doctype html><html dir="rtl"><head><meta charset="utf-8"><style>${css}</style></head><body>${tool.entry}<script>${js}</script></body></html>`;
    const doc = css && tool.entry.includes("<html")
      ? tool.entry.replace("</head>", `<style>${css}</style></head>`)
      : html;
    return { output: `تم تشغيل «${tool.name}» في نافذة العرض.`, html: doc };
  }

  if (tool.language === "javascript") {
    const prelude = `const INPUT = ${JSON.stringify(input)};\n`;
    const output = await runCode(prelude + tool.entry, "javascript");
    return { output };
  }

  const py = await getPyodide();
  if (tool.requirements.length) {
    onLog?.("أحمّل المكتبات المطلوبة…");
    await installPythonPackages(tool.requirements, onLog);
  }

  // Put every project file on the virtual filesystem so imports work.
  const root = `/tools/${tool.id}`;
  py.FS.mkdirTree(root);
  for (const file of tool.files) {
    const safe = file.path.replace(/^\/+/, "");
    const dir = safe.includes("/") ? `${root}/${safe.slice(0, safe.lastIndexOf("/"))}` : root;
    py.FS.mkdirTree(dir);
    py.FS.writeFile(`${root}/${safe}`, file.content, { encoding: "utf8" });
  }

  const code = [
    "import sys",
    `sys.path.insert(0, ${JSON.stringify(root)})`,
    `INPUT = ${JSON.stringify(input)}`,
    "import builtins",
    "builtins.INPUT = INPUT",
    tool.entry,
  ].join("\n");

  const output = await runCode(code, "python");
  return { output };
}
