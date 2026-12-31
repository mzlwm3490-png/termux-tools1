/**
 * Bridge between the web app and the real Android app (Capacitor).
 * Everything here degrades gracefully in a normal browser.
 */
import { Capacitor, registerPlugin } from "@capacitor/core";

/** Our own Android plugin (android/app/src/main/java/.../LinkAlarmPlugin.java). */
type LinkAlarmApi = {
  schedule(o: { id: number; url: string; at: number; note: string }): Promise<void>;
  cancel(o: { id: number }): Promise<void>;
  canOpenFromBackground(): Promise<{ allowed: boolean }>;
  requestOpenFromBackground(): Promise<void>;
};
const LinkAlarm = registerPlugin<LinkAlarmApi>("LinkAlarm");

export const isNative = () => {
  try {
    return Capacitor.isNativePlatform();
  } catch {
    return false;
  }
};

/** Where the brain (AI endpoints) lives when the UI runs inside the Android app. */
const REMOTE_BASE =
  (import.meta.env["VITE_API_BASE"] as string | undefined)?.replace(/\/$/, "") ||
  "https://learn-my-ai-friend.lovable.app";

export const apiUrl = (path: string) => (isNative() ? `${REMOTE_BASE}${path}` : path);

const normalize = (url: string) => (/^https?:\/\//i.test(url) ? url : `https://${url}`);

/** Opens a link: system browser on Android, new tab on the web. */
export async function openUrl(url: string) {
  const target = normalize(url);
  if (isNative()) {
    try {
      const { Browser } = await import("@capacitor/browser");
      await Browser.open({ url: target });
      return;
    } catch {
      /* fall through */
    }
  }
  window.open(target, "_blank", "noopener");
}

let notificationsReady = false;

async function notifications() {
  if (!isNative()) return null;
  try {
    const { LocalNotifications } = await import("@capacitor/local-notifications");
    if (!notificationsReady) {
      notificationsReady = true;
      const perm = await LocalNotifications.requestPermissions();
      if (perm.display !== "granted") return null;
      await LocalNotifications.addListener("localNotificationActionPerformed", (event) => {
        const url = (event.notification.extra as { url?: string } | null)?.url;
        if (url) void openUrl(url);
      });
    }
    return LocalNotifications;
  } catch {
    return null;
  }
}

/**
 * Real background scheduling on Android: the reminder fires even when the app is closed,
 * and tapping it opens the link.
 */
export async function scheduleNativeLink(task: { id: string; url: string; at: number; note?: string | null | undefined }) {
  if (!isNative()) return false;
  try {
    // Exact system alarm: opens the link itself at the time, even with the app closed.
    await LinkAlarm.schedule({
      id: Math.abs(hash(task.id)) % 2147483000,
      url: normalize(task.url),
      at: task.at,
      note: task.note?.trim() || "",
    });
    return true;
  } catch {
    /* fall back to a notification */
  }
  const api = await notifications();
  if (!api) return false;
  try {
    await api.schedule({
      notifications: [
        {
          id: Math.abs(hash(task.id)) % 2147483000,
          title: "مساعد أبو مظلوم",
          body: task.note?.trim() || `حان وقت فتح الرابط: ${task.url}`,
          schedule: { at: new Date(task.at), allowWhileIdle: true },
          extra: { url: normalize(task.url) },
        },
      ],
    });
    return true;
  } catch {
    return false;
  }
}

export async function cancelNativeLink(id: string) {
  try {
    await LinkAlarm.cancel({ id: Math.abs(hash(id)) % 2147483000 });
  } catch {
    /* ignore */
  }
  const api = await notifications();
  if (!api) return;
  try {
    await api.cancel({ notifications: [{ id: Math.abs(hash(id)) % 2147483000 }] });
  } catch {
    /* ignore */
  }
}

/** Ask for the notification permission once, so scheduling works later. */
export async function primeNativePermissions() {
  if (!isNative()) return;
  await notifications();
  try {
    const { allowed } = await LinkAlarm.canOpenFromBackground();
    if (!allowed) await LinkAlarm.requestOpenFromBackground();
  } catch {
    /* ignore */
  }
}

function hash(value: string) {
  let out = 0;
  for (let i = 0; i < value.length; i += 1) out = (out * 31 + value.charCodeAt(i)) | 0;
  return out;
}
