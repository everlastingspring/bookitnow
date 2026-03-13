import { Link } from "react-router-dom";
import { useSession } from "../context/SessionContext";
import { cancelBooking, getMyBookings } from "../lib/api";
import type { BookingResponse } from "../types";
import { useEffect, useMemo, useState } from "react";
import { tourEvents } from "../data/tourData";

function formatBookingDate(createdAt?: string) {
  if (!createdAt) {
    return "Just now";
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

export function MyTicketsPage() {
  const { user } = useSession();
  const [bookings, setBookings] = useState<BookingResponse[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const [status, setStatus] = useState("");

  useEffect(() => {
    async function loadBookings() {
      if (!user) {
        setBookings([]);
        return;
      }

      try {
        setIsLoading(true);
        const data = await getMyBookings();
        setBookings(data);
      } finally {
        setIsLoading(false);
      }
    }

    void loadBookings();
  }, [user]);

  async function handleCancelBooking(bookingId?: string) {
    if (!bookingId) {
      return;
    }

    try {
      const updated = await cancelBooking(bookingId);
      setBookings((current) =>
        current.map((booking) => (booking.bookingId === bookingId ? updated : booking))
      );
      setStatus("Booking cancelled.");
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Unable to cancel booking.");
    }
  }

  const currentBookings = useMemo(
    () => bookings.filter((booking) => booking.status === "PENDING" || booking.status === "CONFIRMED"),
    [bookings]
  );
  const pastBookings = useMemo(
    () => bookings.filter((booking) => booking.status !== "PENDING" && booking.status !== "CONFIRMED"),
    [bookings]
  );

  return (
    <section className="content-section page-stack">
      <div className="section-heading">
        <h1>Your bookings</h1>
      </div>

      {!user ? (
        <p className="inline-link-row">
          <Link to="/account">Sign in</Link> to view your bookings.
        </p>
      ) : null}
      {status ? <p className="status-banner">{status}</p> : null}

      <div className="ticket-columns">
        <section className="ticket-column">
          <div className="ticket-column__heading">
            <h3>Active</h3>
          </div>
          <div className="ticket-list">
            {currentBookings.map((booking) => {
              const event = tourEvents.find((tourEvent) => tourEvent.id === booking.eventId);

              return (
                <article key={booking.bookingId} className="ticket-card">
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
                    {event ? `${event.city} · ${event.date} · ${event.time}` : "Booking"}
                  </p>
                  <dl>
                    <div>
                      <dt>Booking ID</dt>
                      <dd>{booking.bookingId}</dd>
                    </div>
                    <div>
                      <dt>Seat</dt>
                      <dd>{booking.seatNumber}</dd>
                    </div>
                    <div>
                      <dt>Created</dt>
                      <dd>{formatBookingDate(booking.createdAt)}</dd>
                    </div>
                  </dl>
                  {booking.status === "PENDING" || booking.status === "CONFIRMED" ? (
                    <div className="ticket-card__actions">
                      <button
                        type="button"
                        className="secondary-link button-reset"
                        onClick={() => handleCancelBooking(booking.bookingId)}
                      >
                        Cancel booking
                      </button>
                    </div>
                  ) : null}
                </article>
              );
            })}
            {currentBookings.length === 0 ? (
              <article className="ticket-card ticket-card--empty">
                <h2>No current bookings</h2>
              </article>
            ) : null}
          </div>
        </section>

        <section className="ticket-column">
          <div className="ticket-column__heading">
            <h3>History</h3>
          </div>
          <div className="ticket-list">
            {pastBookings.map((booking) => {
              const event = tourEvents.find((tourEvent) => tourEvent.id === booking.eventId);

              return (
                <article key={booking.bookingId} className="ticket-card">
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
                    {event ? `${event.city} · ${event.date} · ${event.time}` : "Booking"}
                  </p>
                  <dl>
                    <div>
                      <dt>Booking ID</dt>
                      <dd>{booking.bookingId}</dd>
                    </div>
                    <div>
                      <dt>Seat</dt>
                      <dd>{booking.seatNumber}</dd>
                    </div>
                    <div>
                      <dt>Created</dt>
                      <dd>{formatBookingDate(booking.createdAt)}</dd>
                    </div>
                  </dl>
                </article>
              );
            })}
            {pastBookings.length === 0 ? (
              <article className="ticket-card ticket-card--empty">
                <h2>No past bookings</h2>
              </article>
            ) : null}
          </div>
        </section>
      </div>
    </section>
  );
}
