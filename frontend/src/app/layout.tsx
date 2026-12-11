import type { Metadata } from "next";
import "./globals.css";
import { VisitTracker } from "@/components/VisitTracker";

export const metadata: Metadata = {
  title: "Voix du judo algérien",
  description: "Événements et directs de Voix du judo algérien.",
  openGraph: {
    title: "Voix du judo algérien",
    description: "Suivez l’actualité et les directs du judo algérien.",
    siteName: "Voix du judo algérien",
    type: "website"
  }
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="fr">
      <body>
        <VisitTracker />
        {children}
      </body>
    </html>
  );
}
