import { createFileRoute } from "@tanstack/react-router";

import { getLovableApiKey } from "@/lib/ai-gateway.server";

/** Turns a recorded voice note into text so the user can talk instead of typing. */
export const Route = createFileRoute("/api/transcribe")({
  server: {
    handlers: {
      POST: async ({ request }) => {
        const form = await request.formData();
        const audio = form.get("audio");
        if (!(audio instanceof File) || audio.size < 1024) {
          return Response.json({ error: "التسجيل فارغ، جرّب مرة أخرى" }, { status: 400 });
        }
        if (audio.size > 14 * 1024 * 1024) {
          return Response.json({ error: "التسجيل طويل جدًا" }, { status: 413 });
        }

        const upstream = new FormData();
        upstream.append("model", "google/gemini-3.5-transcribe");
        upstream.append(
          "file",
          new File([await audio.arrayBuffer()], "recording.webm", { type: "audio/webm" }),
        );

        const response = await fetch("https://ai.gateway.lovable.dev/v1/audio/transcriptions", {
          method: "POST",
          headers: { Authorization: `Bearer ${getLovableApiKey()}` },
          body: upstream,
        });

        const text = await response.text();
        if (!response.ok) {
          console.error(`transcription failed [${response.status}]: ${text}`);
          return Response.json(
            { error: "تعذّر فهم التسجيل، جرّب مرة أخرى" },
            { status: response.status },
          );
        }

        const data = JSON.parse(text) as { text?: string };
        return Response.json({ text: (data.text ?? "").trim() });
      },
    },
  },
});
