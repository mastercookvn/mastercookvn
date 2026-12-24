import type { Metadata, Viewport } from "next";
import { Geist, Merriweather } from "next/font/google";

import { ErrorNotices } from "@/components/ui/ErrorNotices";
import { siteConfig } from "@/config/site";

import "./globals.css";

const geist = Geist({
  variable: "--font-geist",
  subsets: ["latin", "vietnamese"],
});

const merriweather = Merriweather({
  variable: "--font-merriweather",
  subsets: ["latin", "vietnamese"],
  axes: ["opsz"],
});

// Runs before paint. Without JS no hidden reveal state applies.
const MOTION_SCRIPT = `document.documentElement.classList.add(matchMedia("(prefers-reduced-motion: reduce)").matches?"motion-still":"motion-live")`;

export const metadata: Metadata = {
  metadataBase: new URL(siteConfig.url),
  title: {
    default: siteConfig.name,
    template: `%s | ${siteConfig.name}`,
  },
  description: siteConfig.description,
  openGraph: {
    type: "website",
    siteName: siteConfig.name,
    locale: siteConfig.locale,
  },
};

export const viewport: Viewport = {
  themeColor: siteConfig.themeColor,
  viewportFit: "cover",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html
      lang="vi"
      className={`${geist.variable} ${merriweather.variable} h-full`}
      suppressHydrationWarning
    >
      <head>
        <script dangerouslySetInnerHTML={{ __html: MOTION_SCRIPT }} />
      </head>
      <body className="min-h-full antialiased">
        {children}
        <ErrorNotices />
      </body>
    </html>
  );
}
