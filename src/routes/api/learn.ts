import { createFileRoute } from "@tanstack/react-router";
import { NoObjectGeneratedError, Output, streamText } from "ai";
import { z } from "zod";

import {
  RESPONSES_PROVIDER_OPTIONS,
  createLovableAiGatewayRunIdFetch,
  createResponsesModel,
} from "@/lib/ai-gateway.server";

const schema = z.object({
  facts: z.array(z.string()),
});

export const Route = createFileRoute("/api/learn")({
  server: {
    handlers: {
      POST: async ({ request }) => {
        try {
          const body = (await request.json()) as {
            memory?: string[];
            userMessage?: string;
            assistantMessage?: string;
          };

          const existing = (body.memory ?? []).slice(-40);
          const runIdFetch = createLovableAiGatewayRunIdFetch();

          const result = streamText({
            model: createResponsesModel(runIdFetch),
            output: Output.object({ schema }),
            providerOptions: RESPONSES_PROVIDER_OPTIONS,
            prompt: [
              "أنت وحدة الذاكرة لمساعد عربي. مهمتك تحديث قائمة الحقائق الدائمة عن المستخدم.",
              "احفظ فقط المعلومات الثابتة والمفيدة على المدى الطويل: الاسم، العمل، التفضيلات، الأسلوب المحبوب، الأهداف، اللغة، أشخاص مهمون، حساسيات.",
              "لا تحفظ أسئلة عابرة أو تفاصيل غير مهمة. اكتب كل حقيقة بجملة عربية قصيرة.",
              "أعد القائمة الكاملة المحدَّثة (الحقائق القديمة الصحيحة + الجديدة)، بحد أقصى 30 حقيقة.",
              `الحقائق الحالية: ${existing.length ? existing.join(" | ") : "لا شيء"}`,
              `رسالة المستخدم: ${body.userMessage ?? ""}`,
              `رد المساعد: ${body.assistantMessage ?? ""}`,
            ].join("\n"),
          });

          const output = await result.output;
          const facts = output.facts
            .map((f) => f.trim())
            .filter(Boolean)
            .slice(0, 30);

          return Response.json({ facts });
        } catch (error) {
          if (NoObjectGeneratedError.isInstance(error)) {
            return Response.json({ facts: null });
          }
          console.error("learn route failed:", error);
          return Response.json({ facts: null });
        }
      },
    },
  },
});
