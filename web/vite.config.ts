import { defineConfig } from "vite";

export default defineConfig({
  // Aset memakai path relatif supaya zip rilis bisa di-host di subdirektori.
  base: "./",
  server: {
    fs: {
      // Paket core dihubungkan lewat `link:` ke luar folder web/.
      allow: [".."],
    },
  },
  build: {
    target: "es2022",
    outDir: "dist",
    emptyOutDir: true,
  },
});
