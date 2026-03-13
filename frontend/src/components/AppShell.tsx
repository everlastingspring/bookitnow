import { Link, NavLink, useLocation } from "react-router-dom";
import type { CSSProperties, PropsWithChildren } from "react";
import { useSession } from "../context/SessionContext";

const socialLinks = [
  { label: "Instagram", href: "https://instagram.com", icon: "instagram", color: "#E4405F" },
  { label: "Facebook", href: "https://facebook.com", icon: "facebook", color: "#1877F2" },
  { label: "YouTube", href: "https://youtube.com", icon: "youtube", color: "#FF0000" },
  { label: "X", href: "https://x.com", icon: "x", color: "#111111" },
  { label: "Spotify", href: "https://spotify.com", icon: "spotify", color: "#1DB954" },
  { label: "Apple Music", href: "https://music.apple.com", icon: "apple-music", color: "#FA243C" }
];

function SocialIcon({ icon }: { icon: string }) {
  switch (icon) {
    case "instagram":
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M7.75 2h8.5A5.75 5.75 0 0 1 22 7.75v8.5A5.75 5.75 0 0 1 16.25 22h-8.5A5.75 5.75 0 0 1 2 16.25v-8.5A5.75 5.75 0 0 1 7.75 2Zm0 1.8A3.95 3.95 0 0 0 3.8 7.75v8.5a3.95 3.95 0 0 0 3.95 3.95h8.5a3.95 3.95 0 0 0 3.95-3.95v-8.5a3.95 3.95 0 0 0-3.95-3.95Zm8.93 1.35a1.17 1.17 0 1 1 0 2.34 1.17 1.17 0 0 1 0-2.34ZM12 6.85A5.15 5.15 0 1 1 6.85 12 5.16 5.16 0 0 1 12 6.85Zm0 1.8A3.35 3.35 0 1 0 15.35 12 3.35 3.35 0 0 0 12 8.65Z" />
        </svg>
      );
    case "facebook":
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M13.2 21v-7.46h2.5l.39-2.9H13.2V8.79c0-.84.23-1.42 1.45-1.42h1.55V4.78c-.74-.08-1.49-.11-2.24-.1-2.22 0-3.74 1.35-3.74 3.85v2.11H7.7v2.9h2.52V21Z" />
        </svg>
      );
    case "youtube":
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M21.58 7.19a2.98 2.98 0 0 0-2.09-2.11C17.63 4.6 12 4.6 12 4.6s-5.63 0-7.49.48A2.98 2.98 0 0 0 2.42 7.2C1.94 9.08 1.94 12 1.94 12s0 2.92.48 4.8a2.98 2.98 0 0 0 2.09 2.11c1.86.48 7.49.48 7.49.48s5.63 0 7.49-.48a2.98 2.98 0 0 0 2.09-2.11c.48-1.88.48-4.8.48-4.8s0-2.92-.48-4.8ZM10.2 15.14V8.86L15.42 12Z" />
        </svg>
      );
    case "x":
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M18.9 2h3.06l-6.68 7.63L23.14 22h-6.15l-4.82-6.32L6.64 22H3.57l7.14-8.17L1.14 2h6.3l4.36 5.76Zm-1.08 18.14h1.7L6.52 3.77H4.7Z" />
        </svg>
      );
    case "spotify":
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 2.1a9.9 9.9 0 1 0 9.9 9.9A9.9 9.9 0 0 0 12 2.1Zm4.54 14.27a.79.79 0 0 1-1.08.26c-2.97-1.82-6.71-2.23-11.13-1.22a.79.79 0 0 1-.35-1.54c4.84-1.1 8.98-.63 12.31 1.41a.79.79 0 0 1 .25 1.09Zm1.54-3.42a1 1 0 0 1-1.37.33c-3.4-2.09-8.57-2.69-12.6-1.47a1 1 0 0 1-.58-1.92c4.62-1.4 10.37-.72 14.23 1.65a1 1 0 0 1 .32 1.41Zm.13-3.56C14.14 6.98 7.42 6.75 3.57 7.93a1.2 1.2 0 1 1-.7-2.3c4.42-1.34 11.78-1.08 16.56 1.74a1.2 1.2 0 0 1-1.22 2.02Z" />
        </svg>
      );
    case "apple-music":
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M15.78 3.8v10.02a2.92 2.92 0 1 1-1.64-2.63V7.82l-5.32 1.07v6.65a2.92 2.92 0 1 1-1.64-2.63V5.91Z" />
        </svg>
      );
    default:
      return null;
  }
}

export function AppShell({ children }: PropsWithChildren) {
  const location = useLocation();
  const { user, setSession } = useSession();
  const accountLabel = user ? "Account" : "Join";

  return (
    <div className="app-shell">
      <div className="site-frame">
        <header className="site-header">
          <div className="header-spacer" aria-hidden="true" />
          <Link className="brand-mark" to="/">
            BookItNow
          </Link>
          <div className="nav-actions">
            <nav className="site-nav" aria-label="Primary">
              {user ? (
                <NavLink
                  className={({ isActive }) => (isActive ? "active" : "")}
                  to="/my-tickets"
                >
                  Bookings
                </NavLink>
              ) : null}
              <NavLink
                className={({ isActive }) => (isActive ? "active" : "")}
                to="/account"
              >
                {accountLabel}
              </NavLink>
            </nav>
            {user ? (
              <button type="button" className="ghost-action" onClick={() => setSession(null)}>
                Sign out
              </button>
            ) : null}
          </div>
        </header>
        <main className="site-main">{children}</main>
        <footer className="site-footer">
          <div className="footer-top">
            <div className="footer-intro">
              <span className="brand-overline">BookItNow</span>
              <h2>Direct ticketing for artists, tours, and live nights that need to feel official.</h2>
            </div>
            <div className="footer-follow">
              <h3>Follow</h3>
              <div className="social-strip social-strip--icons">
                {socialLinks.map((link) => (
                  <a
                    key={link.label}
                    href={link.href}
                    target="_blank"
                    rel="noreferrer"
                    aria-label={link.label}
                    title={link.label}
                    style={{ "--social-brand": link.color } as CSSProperties}
                  >
                    <span className="social-mark" aria-hidden="true">
                      <SocialIcon icon={link.icon} />
                    </span>
                  </a>
                ))}
              </div>
            </div>
          </div>
          <div className="footer-grid">
            <div>
              <h3>Contact</h3>
              <p>support@bookitnow.live</p>
            </div>
            <div>
              <h3>Legal</h3>
              <div className="footer-links">
                <Link to="/terms">Terms & Conditions</Link>
                <Link to="/privacy">Privacy Policy</Link>
              </div>
            </div>
            <div>
              <h3>Bookings</h3>
              <p>Mobile tickets, live seat holds, and direct checkout in one flow.</p>
            </div>
          </div>
          <p className="footer-legal">© 2026 BookItNow. All rights reserved.</p>
        </footer>
      </div>
    </div>
  );
}
