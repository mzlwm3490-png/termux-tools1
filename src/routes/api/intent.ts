import { createFileRoute } from "@tanstack/react-router";
import { NoObjectGeneratedError, Output, streamText } from "ai";
import { z } from "zod";

import {
  RESPONSES_PROVIDER_OPTIONS,
  createLovableAiGatewayRunIdFetch,
  createResponsesModel,
} from "@/lib/ai-gateway.server";

const schema = z.object({
  action: z.enum(["none", "open_link", "schedule_link", "run_code", "run_tool"]),
  url: z.string().nullable(),
  /** seconds from now to run the action */
  delaySeconds: z.number().nullable(),
  code: z.string().nullable(),
  language: z.enum(["python", "javascript"]).nullable(),
  /** id of a saved tool, chosen from the user's own description of it */
  toolId: z.string().nullable(),
  /** what to feed the tool (a link, a name, a question) */
  toolInput: z.string().nullable(),
  note: z.string().nullable(),
});

type ToolInfo = { id: string; name: string; description: string; language: string };
type AliasInfo = { name: string; url: string };

/** Reads the user's message and decides what the app should do on the device. */
export const Route = createFileRoute("/api/intent")({
  server: {
    handlers: {
      POST: async ({ request }) => {
        try {
          const { message, nowIso, tools, aliases } = (await request.json()) as {
            message?: string;
            nowIso?: string;
            tools?: ToolInfo[];
            aliases?: AliasInfo[];
          };
          const text = (message ?? "").trim();
          if (!text) return Response.json({ action: "none" });

          const toolList = (tools ?? []).slice(0, 40);
          const aliasList = (aliases ?? []).slice(0, 60);

          const result = streamText({
            model: createResponsesModel(createLovableAiGatewayRunIdFetch()),
            output: Output.object({ schema }),
            providerOptions: RESPONSES_PROVIDER_OPTIONS,
            prompt: [
              "أنت مُحلِّل نوايا لتطبيق عربي يعمل على جهاز المستخدم. حدّد ما يجب تنفيذه.",
              "run_tool: الطلب يطابق وصف إحدى الأدوات المحفوظة — ضع معرّفها في toolId وما يجب تمريره لها (رابط/نص) في toolInput.",
              "مهم: اختر الأداة من الشرح المكتوب لها، حتى إذا لم يذكر المستخدم اسمها إطلاقًا (مثال: يقول «افحص هذا الموقع» وعندك أداة موصوفة بأنها تفحص المواقع).",
              "open_link: يطلب فتح رابط الآن. إن ذكر اسمًا مختصرًا لموقع محفوظ، استخدم رابطه من قائمة الروابط المحفوظة.",
              "schedule_link: يطلب فتح رابط بعد مدة أو في وقت محدد. delaySeconds = عدد الثواني من الآن.",
              "run_code: يطلب تشغيل كود مباشر — ضع الكود في code واللغة في language.",
              "none: كلام أو سؤال عادي.",
              "لا تخترع روابط. أعد null لكل حقل غير مستخدم.",
              `الوقت الحالي: ${nowIso ?? new Date().toISOString()}`,
              toolList.length
                ? `الأدوات المحفوظة:\n${toolList
                    .map((t) => `- id=${t.id} | الاسم: ${t.name} | الشرح: ${t.description}`)
                    .join("\n")}`
                : "لا توجد أدوات محفوظة.",
              aliasList.length
                ? `روابط محفوظة بأسماء:\n${aliasList
                    .map((a) => `- ${a.name} => ${a.url}`)
                    .join("\n")}`
                : "لا روابط محفوظة.",
              `رسالة المستخدم: ${text}`,
            ].join("\n"),
          });

          const output = await result.output;
          return Response.json(output);
        } catch (error) {
          if (NoObjectGeneratedError.isInstance(error)) {
            return Response.json({ action: "none" });
          }
          console.error("intent route failed:", error);
          return Response.json({ action: "none" });
        }
      },
    },
  },
});
