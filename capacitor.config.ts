import type { CapacitorConfig } from "@capacitor/cli";

const config: CapacitorConfig = {
  appId: "com.abumazloum.assistant",
  appName: "مساعد أبو مظلوم",
  webDir: "dist-native",
  android: { allowMixedContent: true },
  plugins: {
    SplashScreen: { launchShowDuration: 800, backgroundColor: "#070b16" },
    LocalNotifications: { smallIcon: "ic_launcher_foreground", iconColor: "#39ff9c" },
  },
};

export default config;
