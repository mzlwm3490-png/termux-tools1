import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { useEffect, useState } from "react";

import { ChatScreen } from "@/components/ChatScreen";
import { SetupScreen } from "@/components/SetupScreen";
import { loadProfile, type Profile } from "@/lib/profile";

export const Route = createFileRoute("/c/$threadId")({
  head: () => ({
    meta: [
      { title: "المحادثة — أبو مظلوم" },
      {
        name: "description",
        content:
          "محادثتك مع أبو مظلوم: رفيق ذكي عربي يتذكّر كل محادثة، يتحدث بصوتك، وينفّذ أوامرك.",
      },
      { property: "og:title", content: "المحادثة — أبو مظلوم" },
      {
        property: "og:description",
        content: "كل محادثاتك محفوظة في جهازك، ويتحدث إليك بصوتك المستنسخ.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary_large_image" },
    ],
  }),
  component: ThreadPage,
});

function ThreadPage() {
  const { threadId } = Route.useParams();
  const navigate = useNavigate();
  const [profile, setProfile] = useState<Profile | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    setProfile(loadProfile());
    setReady(true);
  }, []);

  if (!ready) return <div className="min-h-[100dvh] bg-background" />;
  if (!profile) {
    return (
      <SetupScreen
        onDone={(p) => {
          setProfile(p);
          void navigate({ to: "/c/$threadId", params: { threadId } });
        }}
      />
    );
  }

  return <ChatScreen key={threadId} profile={profile} threadId={threadId} />;
}
