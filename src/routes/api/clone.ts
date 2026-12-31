import { createFileRoute } from "@tanstack/react-router";

/** Creates an ElevenLabs instant voice clone from a short sample the user records. */
export const Route = createFileRoute("/api/clone")({
  server: {
    handlers: {
      POST: async ({ request }) => {
        const form = await request.formData();
        const apiKey = String(form.get("apiKey") ?? "").trim();
        const sample = form.get("sample");
        const label = String(form.get("label") ?? "صوتي").slice(0, 40);

        if (!apiKey) {
          return Response.json({ error: "أضف مفتاح ElevenLabs أولاً" }, { status: 400 });
        }
        if (!(sample instanceof File) || sample.size < 4096) {
          return Response.json(
            { error: "التسجيل قصير جدًا، سجّل 20 ثانية على الأقل" },
            { status: 400 },
          );
        }

        const upstream = new FormData();
        upstream.append("name", label);
        upstream.append("files", sample, "sample.webm");
        upstream.append("description", "Cloned voice created inside Abu Mathloum app");

        const response = await fetch("https://api.elevenlabs.io/v1/voices/add", {
          method: "POST",
          headers: { "xi-api-key": apiKey },
          body: upstream,
        });

        const text = await response.text();
        if (!response.ok) {
          console.error(`voice clone failed [${response.status}]: ${text}`);
          return Response.json(
            {
              error:
                response.status === 401
                  ? "المفتاح غير صحيح أو منتهي"
                  : "تعذّر إنشاء الصوت، تأكد من المفتاح وجودة التسجيل",
              detail: text.slice(0, 400),
            },
            { status: response.status },
          );
        }

        const data = JSON.parse(text) as { voice_id?: string };
        if (!data.voice_id) {
          return Response.json({ error: "لم يتم إرجاع معرف الصوت" }, { status: 502 });
        }
        return Response.json({ voiceId: data.voice_id, label });
      },
    },
  },
});
