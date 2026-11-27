import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "ResolveRail | Intelligent Railway Disruption Management",
  description: "AI-Assisted Railway Operations Control Center & Digital Twin Simulator",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className="dark">
      <body className="bg-slate-950 text-slate-100 antialiased selection:bg-cyan-500/30">
        {children}
      </body>
    </html>
  );
}
