import { Link } from "react-router-dom";
import type { CSSProperties } from "react";
import type { TourEvent } from "../types";

type EventCardProps = {
  event: TourEvent;
};

export function EventCard({ event }: EventCardProps) {
  return (
    <article className="event-card" style={{ "--card-accent": event.accent } as CSSProperties}>
      <Link to={`/events/${event.slug}`} className="event-card__link">
        <div className="event-card__meta">
          <span>{event.city}</span>
          <span>{event.priceLabel}</span>
        </div>
        <h3>{event.venue}</h3>
        <p>{event.heroTag}</p>
        <div className="event-card__footer">
          <div>
            <strong>{event.date}</strong>
            <span>{event.time}</span>
          </div>
          <span className="event-card__cta">Choose seats</span>
        </div>
      </Link>
    </article>
  );
}
