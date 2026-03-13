import { useEffect, useMemo, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { useSession } from "../context/SessionContext";
import { tourEvents } from "../data/tourData";
import {
  createPaymentOrder,
  markPaymentFailed,
  verifyPayment
} from "../lib/api";

const paymentOptions = ["UPI", "CARD", "NETBANKING"];

type CheckoutLocationState = {
  event?: {
    id: string;
    slug: string;
    city: string;
    venue: string;
    date: string;
    time: string;
    priceAmount: number;
    priceLabel: string;
  };
  seatNumber?: string;
};

type RazorpayHandlerResponse = {
  razorpay_payment_id: string;
  razorpay_order_id: string;
  razorpay_signature: string;
};

type RazorpayFailureResponse = {
  error?: {
    description?: string;
    reason?: string;
    source?: string;
    step?: string;
    metadata?: {
      payment_id?: string;
      order_id?: string;
    };
  };
};

type RazorpayCheckoutOptions = {
  key: string;
  amount: number;
  currency: string;
  name: string;
  description: string;
  order_id: string;
  prefill: {
    name: string;
    email: string;
    contact: string;
  };
  theme: {
    color: string;
  };
  modal: {
    ondismiss: () => void;
  };
  handler: (response: RazorpayHandlerResponse) => Promise<void>;
};

declare global {
  interface Window {
    Razorpay?: new (options: RazorpayCheckoutOptions) => {
      open: () => void;
      on: (eventName: "payment.failed", handler: (response: RazorpayFailureResponse) => void) => void;
    };
  }
}

export function CheckoutPage() {
  const navigate = useNavigate();
  const { bookingId } = useParams();
  const { state } = useLocation();
  const { user } = useSession();
  const checkoutState = (state ?? {}) as CheckoutLocationState;
  const fallbackEvent = useMemo(
    () =>
      checkoutState.event
        ? tourEvents.find((event) => event.id === checkoutState.event?.id) ?? checkoutState.event
        : undefined,
    [checkoutState.event]
  );
  const [paymentMethod, setPaymentMethod] = useState("UPI");
  const [status, setStatus] = useState("Ready to launch secure checkout.");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isGatewayReady, setIsGatewayReady] = useState(false);

  useEffect(() => {
    const existingScript = document.querySelector<HTMLScriptElement>(
      'script[data-razorpay-checkout="true"]'
    );
    if (existingScript) {
      setIsGatewayReady(true);
      return;
    }

    const script = document.createElement("script");
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.async = true;
    script.dataset.razorpayCheckout = "true";
    script.onload = () => setIsGatewayReady(true);
    script.onerror = () =>
      setStatus("Checkout could not be loaded. Refresh and try again.");
    document.body.appendChild(script);
  }, []);

  if (!bookingId || !fallbackEvent || !checkoutState.seatNumber) {
    return (
      <section className="content-section">
        <div className="empty-state">
          <h2>Checkout needs a live booking</h2>
          <p>Reserve a seat from an event page first so checkout has the booking context.</p>
          <Link to="/">Return to tour</Link>
        </div>
      </section>
    );
  }

  const currentBookingId = bookingId;
  const currentEvent = fallbackEvent;
  const currentSeatNumber = checkoutState.seatNumber;

  async function launchCheckout() {
    if (!user) {
      setStatus("Sign in before starting payment.");
      return;
    }
    if (!window.Razorpay || !isGatewayReady) {
      setStatus("Checkout is still loading.");
      return;
    }

    setIsSubmitting(true);
    setStatus("Creating a live payment order...");

    try {
      const order = await createPaymentOrder({
        bookingId: currentBookingId,
        amount: currentEvent.priceAmount,
        paymentMethod
      });

      const razorpay = new window.Razorpay({
        key: order.providerKeyId,
        amount: Math.round(order.amount * 100),
        currency: order.currency,
        name: order.checkoutName,
        description: order.checkoutDescription,
        order_id: order.providerOrderId,
        prefill: {
          name: user.fullName,
          email: user.email,
          contact: user.phone
        },
        theme: {
          color: "#5bb7ff"
        },
        modal: {
          ondismiss: () => {
            setStatus("Checkout was closed before completion.");
            setIsSubmitting(false);
          }
        },
        handler: async (response) => {
          try {
            setStatus("Verifying payment...");
            const verified = await verifyPayment({
              paymentId: order.paymentId,
              providerOrderId: response.razorpay_order_id,
              providerPaymentId: response.razorpay_payment_id,
              providerSignature: response.razorpay_signature
            });
            setStatus(`Payment ${verified.status}. Your booking is being confirmed.`);
            navigate("/my-tickets");
          } catch (error) {
            setStatus(
              error instanceof Error ? error.message : "Payment verification failed."
            );
          } finally {
            setIsSubmitting(false);
          }
        }
      });

      razorpay.on("payment.failed", async (response) => {
        try {
          await markPaymentFailed({
            paymentId: order.paymentId,
            providerOrderId: order.providerOrderId,
            providerPaymentId: response.error?.metadata?.payment_id,
            failureReason:
              response.error?.description ??
              response.error?.reason ??
              "Payment was declined by the provider."
          });
        } catch (error) {
          setStatus(error instanceof Error ? error.message : "Payment failure could not be recorded.");
        } finally {
          setStatus(
            response.error?.description ??
              response.error?.reason ??
              "Payment did not complete."
          );
          setIsSubmitting(false);
        }
      });

      razorpay.open();
    } catch (error) {
      setStatus(error instanceof Error ? error.message : "Unable to start checkout.");
      setIsSubmitting(false);
    }
  }

  return (
    <div className="page-stack">
      <section className="event-hero event-hero--checkout">
        <div className="event-hero__copy">
          <h1>{currentEvent.venue}</h1>
          <p>
            {currentEvent.city} · {currentEvent.date} · {currentEvent.time}
          </p>
        </div>
        <div className="event-hero__side">
          <div className="event-pill">
            <strong>{currentEvent.priceLabel}</strong>
            <span>Seat {currentSeatNumber}</span>
          </div>
        </div>
      </section>

      <section className="content-section detail-layout">
        <article className="seat-map-panel">
          <div className="section-heading">
            <h1>Order summary</h1>
          </div>
          <div className="checkout-summary">
            <div>
              <dt>Booking ID</dt>
              <dd>{currentBookingId}</dd>
            </div>
            <div>
              <dt>Seat</dt>
              <dd>{currentSeatNumber}</dd>
            </div>
            <div>
              <dt>Ticket</dt>
              <dd>{currentEvent.priceLabel}</dd>
            </div>
            <div>
              <dt>Amount</dt>
              <dd>Rs {currentEvent.priceAmount}</dd>
            </div>
          </div>
          <div className="inline-info-grid">
            <div>
              <strong>Secure checkout</strong>
              <span>Payment starts with a provider order and is confirmed only after signature verification.</span>
            </div>
            <div>
              <strong>Booking state</strong>
              <span>Your seat remains held while the payment flow is in progress.</span>
            </div>
          </div>
        </article>

        <div className="booking-panel">
          <div className="section-heading">
            <h2>Pay now</h2>
          </div>
          <label className="form-field">
            <span>Purchaser</span>
            <input value={user ? `${user.fullName} · ${user.email}` : "No active account"} readOnly />
          </label>
          <label className="form-field">
            <span>Method</span>
            <select
              className="select-field"
              value={paymentMethod}
              onChange={(event) => setPaymentMethod(event.target.value)}
              disabled={isSubmitting}
            >
              {paymentOptions.map((option) => (
                <option key={option} value={option}>
                  {option}
                </option>
              ))}
            </select>
          </label>
          <button
            type="button"
            className="primary-link button-reset"
            disabled={isSubmitting || !isGatewayReady}
            onClick={launchCheckout}
          >
            {isSubmitting ? "Opening checkout..." : `Pay Rs ${currentEvent.priceAmount}`}
          </button>
          <p className="status-banner">{status}</p>
        </div>
      </section>
    </div>
  );
}
