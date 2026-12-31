import { createFileRoute } from "@tanstack/react-router";

import { getLovableApiKey } from "@/lib/ai-gateway.server";

export const Route = createFileRoute("/api/speak")({
  server: {
    handlers: {
      POST: async ({ request }) => {
        const { text, voice, apiKey, voiceId } = (await request.json()) as {
          text?: string;
          voice?: string;
          apiKey?: string;
          voiceId?: string;
        };
        if (!text || !text.trim()) {
          return new Response(JSON.stringify({ error: "لا يوجد نص للقراءة" }), {
            status: 400,
            headers: { "Content-Type": "application/json" },
          });
        }

        const input = text.slice(0, 3000);

        // The user's own cloned voice (ElevenLabs), when they set it up.
        if (apiKey && voiceId) {
          const eleven = await fetch(
            `https://api.elevenlabs.io/v1/text-to-speech/${voiceId}?output_format=mp3_44100_128`,
            {
              method: "POST",
              headers: { "xi-api-key": apiKey, "Content-Type": "application/json" },
              body: JSON.stringify({
                text: input,
                model_id: "eleven_multilingual_v2",
                voice_settings: { stability: 0.5, similarity_boost: 0.8, speed: 1 },
              }),
            },
          );
          if (!eleven.ok) {
            const detail = await eleven.text().catch(() => "");
            console.error(`eleven tts failed [${eleven.status}]: ${detail}`);
            return new Response(
              JSON.stringify({ error: "تعذّر تشغيل صوتك المستنسخ، تحقق من المفتاح" }),
              { status: eleven.status, headers: { "Content-Type": "application/json" } },
            );
          }
          return new Response(eleven.body, {
            headers: { "Content-Type": "audio/mpeg", "Cache-Control": "no-store" },
          });
        }

        const response = await fetch("https://ai.gateway.lovable.dev/v1/audio/speech", {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${getLovableApiKey()}`,
          },
          body: JSON.stringify({
            model: "openai/gpt-4o-mini-tts",
            input,
            voice: voice || "coral",
            response_format: "mp3",
            stream_format: "audio",
          }),
        });

        if (!response.ok) {
          const detail = await response.text().catch(() => "");
          console.error(`speech failed [${response.status}]: ${detail}`);
          return new Response(JSON.stringify({ error: detail || "تعذّر توليد الصوت" }), {
            status: response.status,
            headers: { "Content-Type": "application/json" },
          });
        }

        return new Response(response.body, {
          headers: { "Content-Type": "audio/mpeg", "Cache-Control": "no-store" },
        });
      },
    },
  },
});
