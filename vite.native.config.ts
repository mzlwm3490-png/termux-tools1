// Builds the interface as plain local files for the Android app (no server needed to open it).
import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { fileURLToPath } from "node:url";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: { alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) } },
  base: "./",
  build: {
    outDir: "dist-native",
    emptyOutDir: true,
    rollupOptions: { input: fileURLToPath(new URL("./native.html", import.meta.url)) },
  },
});
