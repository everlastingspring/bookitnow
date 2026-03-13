import { Link } from "react-router-dom";
import { artist, tourEvents } from "../data/tourData";
import { useRevealOnScroll } from "../hooks/useRevealOnScroll";

export function HeroSection() {
  const heroRef = useRevealOnScroll<HTMLElement>();

  return (
    <section ref={heroRef} className="hero-section reveal-on-scroll">
      <div className="hero-copy">
        <span className="eyebrow">2026 Global Tour</span>
        <h1>
          {artist.name}
          <span>{artist.tourName}</span>
        </h1>
        <p>{artist.blurb}</p>
        <div className="hero-actions">
          <Link to={`/events/${tourEvents[0].slug}`} className="primary-link">
            Book opening night
          </Link>
          <Link to="/my-tickets" className="secondary-link">
            View my tickets
          </Link>
        </div>
        <div className="hero-marquee">
          <span>Immersive stage design</span>
          <span>Priority floor access</span>
          <span>Fast digital ticketing</span>
        </div>
      </div>
      <div className="hero-visual" aria-hidden="true">
        <div className="hero-photo hero-photo--main" />
        <div className="hero-photo hero-photo--crowd" />
        <div className="hero-ticket-chip">
          <strong>Live from the floor</strong>
          <span>City lights, crowd energy, instant access</span>
        </div>
      </div>
      <aside className="hero-panel">
        <span className="hero-panel__label">Tonight's pulse</span>
        <ul>
          <li>3 cities live</li>
          <li>10-minute seat holds</li>
          <li>Instant booking confirmation</li>
        </ul>
      </aside>
    </section>
  );
}
