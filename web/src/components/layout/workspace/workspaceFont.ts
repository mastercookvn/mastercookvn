import { Google_Sans } from "next/font/google";

export const workspaceFont = Google_Sans({
  variable: "--font-workspace",
  subsets: ["latin", "vietnamese"],
  weight: ["400", "500", "600", "700"],
  // Next.js has no fallback metrics for this font and warns on every build.
  adjustFontFallback: false,
});
