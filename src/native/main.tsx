/**
 * Entry for the Android app: the whole interface is bundled inside the APK,
 * so it opens instantly with Wi‑Fi off. Only AI replies need internet.
 */
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import {
  Outlet,
  RouterProvider,
  createHashHistory,
  createRootRoute,
  createRoute,
  createRouter,
  useNavigate,
  useParams,
} from "@tanstack/react-router";
import { StrictMode, useEffect, useState } from "react";
import { createRoot } from "react-dom/client";

import "../styles.css";
import { ChatScreen } from "@/components/ChatScreen";
import { SetupScreen } from "@/components/SetupScreen";
import { primeNativePermissions } from "@/lib/native";
import { createThread, loadProfile, loadThreads, type Profile } from "@/lib/profile";

const queryClient = new QueryClient();

const rootRoute = createRootRoute({
  component: () => (
    <QueryClientProvider client={queryClient}>
      <Outlet />
    </QueryClientProvider>
  ),
});

function Home() {
  const navigate = useNavigate();
  const [profile] = useState<Profile | null>(() => loadProfile());
  const go = () => {
    const thread = loadThreads()[0] ?? createThread();
    void navigate({ to: "/c/$threadId", params: { threadId: thread.id }, replace: true });
  };
  useEffect(() => {
    void primeNativePermissions();
    if (profile) go();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  if (profile) return <div className="min-h-[100dvh] bg-background" />;
  return <SetupScreen onDone={() => go()} />;
}

function Thread() {
  const { threadId } = useParams({ strict: false }) as { threadId: string };
  const [profile, setProfile] = useState<Profile | null>(() => loadProfile());
  if (!profile) return <SetupScreen onDone={setProfile} />;
  return <ChatScreen key={threadId} profile={profile} threadId={threadId} />;
}

const routeTree = rootRoute.addChildren([
  createRoute({ getParentRoute: () => rootRoute, path: "/", component: Home }),
  createRoute({ getParentRoute: () => rootRoute, path: "/c/$threadId", component: Thread }),
]);

const router = createRouter({ routeTree, history: createHashHistory() });

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
);
