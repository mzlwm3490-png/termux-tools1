import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { useEffect, useState } from "react";

import { SetupScreen } from "@/components/SetupScreen";
import { createThread, loadProfile, loadThreads, type Profile } from "@/lib/profile";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "أبو مظلوم — رفيقك الذكي بصوتك وصورتك" },
      {
        name: "description",
        content:
          "أبو مظلوم: رفيق ذكاء اصطناعي عربي يحفظ كل محادثاتك، يتحدث بصوتك المستنسخ، يفتح الروابط في وقتها، ويشغّل الأكواد.",
      },
      { property: "og:title", content: "أبو مظلوم — رفيقك الذكي بصوتك وصورتك" },
      {
        property: "og:description",
        content: "محادثات محفوظة، صوتك الخاص، تنفيذ أوامر وجدولة روابط — كل ذلك بالعربية.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
    ],
  }),
  component: Index,
});

function Index() {
  const navigate = useNavigate();
  const [profile, setProfile] = useState<Profile | null>(null);
  const [ready, setReady] = useState(false);

  const goToLatestThread = () => {
    const threads = loadThreads();
    const thread = threads[0] ?? createThread();
    void navigate({ to: "/c/$threadId", params: { threadId: thread.id }, replace: true });
  };

  useEffect(() => {
    const saved = loadProfile();
    setProfile(saved);
    setReady(true);
    if (saved) goToLatestThread();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (!ready || profile) return <div className="min-h-[100dvh] bg-background" />;

  return (
    <SetupScreen
      onDone={(p) => {
        setProfile(p);
        goToLatestThread();
      }}
    />
  );
}
