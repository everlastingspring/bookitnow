import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { EventCard } from "../components/EventCard";
import { artist, tourEvents } from "../data/tourData";
import { useSession } from "../context/SessionContext";
import { useRevealOnScroll } from "../hooks/useRevealOnScroll";
import { getMyBookings } from "../lib/api";
import type { BookingResponse } from "../types";

function formatBookingDate(createdAt?: string) {
  if (!createdAt) {
    return "Just locked in";
  }

  const value = new Date(createdAt);
  if (Number.isNaN(value.getTime())) {
    return createdAt;
  }

  return value.toLocaleString("en-IN", {
    dateStyle: "medium",
    timeStyle: "short"
  });
}

export function HomePage() {
  const { user } = useSession();
  const bookingsRef = useRevealOnScroll<HTMLElement>();
  const calendarRef = useRevealOnScroll<HTMLElement>();
  const atmosphereRef = useRevealOnScroll<HTMLElement>();
  const [bookings, setBookings] = useState<BookingResponse[]>([]);
  const [bookingStatus, setBookingStatus] = useState(
    user ? "Loading your bookings." : "Sign in to keep your bookings in view."
  );

  useEffect(() => {
    if (!user) {
      setBookings([]);
      setBookingStatus("Sign in to keep your bookings in view.");
      return;
    }

    let ignore = false;

    async function loadBookings() {
      try {
        const data = await getMyBookings();
        if (ignore) {
          return;
        }
        setBookings(data);
        setBookingStatus(data.length === 0 ? "No bookings yet. Pick a city to get started." : "Your current bookings are ready.");
      } catch (error) {
        if (!ignore) {
          setBookingStatus(error instanceof Error ? error.message : "Unable to load your bookings.");
        }
      }
    }

    void loadBookings();
    return () => {
      ignore = true;
    };
  }, [user]);

  const currentBookings = useMemo(
    () => bookings.filter((booking) => booking.status === "PENDING" || booking.status === "CONFIRMED"),
    [bookings]
  );

  return (
    <div className="page-stack">
      {user ? (
        <section ref={bookingsRef} className="content-section reveal-on-scroll">
          <div className="section-heading">
            <h1>Your next nights out</h1>
            <p>{bookingStatus}</p>
          </div>

          <div className="ticket-list">
            {currentBookings.length === 0 ? (
              <article className="ticket-card ticket-card--spotlight ticket-card--empty">
                <h2>No current bookings</h2>
                <p>Your next reservation will appear here.</p>
                <div className="ticket-card__actions">
                  <Link className="secondary-link" to="/my-tickets">
                    View bookings
                  </Link>
                </div>
              </article>
            ) : (
              currentBookings.map((booking) => {
                const event = tourEvents.find((tourEvent) => tourEvent.id === booking.eventId);

                return (
                  <article key={booking.bookingId} className="ticket-card ticket-card--spotlight">
                    <div className="ticket-card__header">
                      <div>
                        <span className="ticket-card__label">Booking</span>
                        <h2>{event?.venue ?? booking.eventId}</h2>
                      </div>
                      <span className={`ticket-status ticket-status--${booking.status.toLowerCase()}`}>
                        {booking.status}
                      </span>
                    </div>
                    <p className="ticket-card__subcopy">
                      {event ? `${event.city} · ${event.date} · ${event.time}` : "Current booking"}
                    </p>
                    <dl>
                      <div>
                        <dt>Seat</dt>
                        <dd>{booking.seatNumber}</dd>
                      </div>
                      <div>
                        <dt>Locked in</dt>
                        <dd>{formatBookingDate(booking.createdAt)}</dd>
                      </div>
                    </dl>
                  </article>
                );
              })
            )}
          </div>
        </section>
      ) : null}

      <section ref={calendarRef} className="content-section reveal-on-scroll">
        <div className="section-heading">
          <h1>Choose your city</h1>
          <p>
            {artist.name}'s {artist.tourName} starts here. Pick a featured night and head straight to seats and checkout.
          </p>
        </div>
        <div className="event-grid">
          {tourEvents.slice(0, 2).map((event) => (
            <EventCard key={event.id} event={event} />
          ))}
        </div>
      </section>

      <section ref={atmosphereRef} className="content-section showline-band reveal-on-scroll">
        <div className="showline-copy">
          <h2>Everything you need before the show</h2>
          <p>
            Quick tickets, clear venue details, and easy follow links.
          </p>
        </div>
        <div className="showline-grid">
          <article className="showline-item">
            <span>01</span>
            <h3>Fast mobile tickets</h3>
            <p>Reserve, pay, and keep your booking easy to find.</p>
          </article>
          <article className="showline-item">
            <span>02</span>
            <h3>Clear venue details</h3>
            <p>City, time, and seat status stay upfront.</p>
          </article>
          <article className="showline-item">
            <span>03</span>
            <h3>Stay connected</h3>
            <p>Social and streaming links stay close by.</p>
          </article>
        </div>
      </section>
    </div>
  );
}
