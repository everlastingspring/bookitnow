import { FormEvent, useMemo, useState } from "react";
import type { CSSProperties } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { useSession } from "../context/SessionContext";
import { createBooking } from "../lib/api";
import { tourEvents } from "../data/tourData";

export function EventDetailPage() {
  const navigate = useNavigate();
  const { user } = useSession();
  const { eventSlug } = useParams();
  const event = useMemo(
    () => tourEvents.find((tourEvent) => tourEvent.slug === eventSlug),
    [eventSlug]
  );
  const [selectedSeat, setSelectedSeat] = useState<string>("");
  const [status, setStatus] = useState<string>("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  if (!event) {
    return (
      <section className="content-section">
        <div className="empty-state">
          <h2>Event not found</h2>
          <p>The requested date is not part of the active tour list.</p>
          <Link to="/">Return to tour</Link>
        </div>
      </section>
    );
  }

  const currentEvent = event;

  async function handleReserveSeat(formEvent: FormEvent<HTMLFormElement>) {
    formEvent.preventDefault();

    if (!selectedSeat) {
      setStatus("Pick a seat before starting a booking.");
      return;
    }

    if (!user) {
      setStatus("Create your account first so the seat can be reserved under your profile.");
      return;
    }

    try {
      setIsSubmitting(true);
      setStatus("");
      const response = await createBooking({
        eventId: currentEvent.id,
        seatNumber: selectedSeat
      });
      if (response.bookingId) {
        navigate(`/checkout/${response.bookingId}`, {
          state: {
            event: currentEvent,
            seatNumber: selectedSeat
          }
        });
        return;
      }

      setStatus(response.message ?? `Seat ${selectedSeat} is now reserved.`);
    } catch (error) {
      setStatus(
        error instanceof Error ? error.message : "Booking failed. Please try another seat."
      );
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="page-stack">
      <section className="event-hero" style={{ "--hero-accent": event.accent } as CSSProperties}>
        <div className="event-hero__copy">
          <h1>{currentEvent.venue}</h1>
          <p>
            {currentEvent.city} · {currentEvent.date} · {currentEvent.time}
          </p>
          <div className="event-hero__facts">
            <span>Doors open 6:00 PM</span>
            <span>Mobile ticket only</span>
            <span>Fast-entry lane available</span>
          </div>
        </div>
        <div className="event-hero__side">
          <div className="event-pill">
            <strong>{currentEvent.priceLabel}</strong>
            <span>{currentEvent.availability}</span>
          </div>
          <div className="event-side-note">
            <p>
              Pick your section, hold it live for 10 minutes, then continue directly into checkout.
            </p>
          </div>
        </div>
      </section>

      <section className="content-section detail-layout">
        <div className="seat-map-panel">
          <div className="section-heading">
            <h2>Select your spot</h2>
            <p>
              Two blocks are open right now. Select any live seat below to begin the reservation flow.
            </p>
          </div>
          <div className="seat-stage">Stage</div>
          <div className="seat-grid" role="list" aria-label="Available seats">
            {currentEvent.seatMap.map((seat) => (
              <button
                key={seat}
                type="button"
                className={`seat-chip${selectedSeat === seat ? " seat-chip--selected" : ""}`}
                onClick={() => setSelectedSeat(seat)}
              >
                {seat}
              </button>
            ))}
          </div>
        </div>

        <form className="booking-panel" onSubmit={handleReserveSeat}>
          <div className="section-heading">
            <h2>Start your 10-minute hold</h2>
            <p>
              Your selected seat stays attached to your signed-in profile so checkout and confirmation stay clean.
            </p>
          </div>
          <label className="form-field">
            <span>Selected seat</span>
            <input value={selectedSeat} readOnly placeholder="Choose a seat from the map" />
          </label>
          <label className="form-field">
            <span>Account</span>
            <input
              value={user ? `${user.fullName} · ${user.email}` : "No account connected"}
              readOnly
            />
          </label>
          <button type="submit" className="primary-link button-reset" disabled={isSubmitting}>
            {isSubmitting ? "Reserving..." : "Reserve seat"}
          </button>
          <div className="inline-info-grid">
            <div>
              <strong>Live seat hold</strong>
              <span>Reservation is written straight into the booking service.</span>
            </div>
            <div>
              <strong>Fast continuation</strong>
              <span>Successful holds move directly into the payment step.</span>
            </div>
          </div>
          {!user ? (
            <p className="inline-link-row">
              <Link to="/account">Create your fan account</Link> before starting checkout.
            </p>
          ) : null}
          {status ? <p className="status-banner">{status}</p> : null}
        </form>
      </section>
    </div>
  );
}
