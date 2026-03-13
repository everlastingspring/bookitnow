export function PrivacyPage() {
  return (
    <section className="content-section legal-page">
      <div className="section-heading">
        <span>Legal</span>
        <h1>Privacy Policy</h1>
        <p>
          BookItNow uses account, booking, and payment-related data to operate ticketing flows and provide fan support.
        </p>
      </div>

      <div className="legal-copy">
        <h2>1. Information collected</h2>
        <p>
          We collect account details you provide directly, booking details generated through reservations, and payment transaction metadata needed to complete ticket purchases.
        </p>

        <h2>2. How data is used</h2>
        <p>
          Data is used to authenticate your account, manage seat reservations, process payments, and deliver ticket-related communication.
        </p>

        <h2>3. Communications</h2>
        <p>
          Contact details may be used for booking confirmations, operational notices, and service-related updates connected to your purchase.
        </p>

        <h2>4. Data sharing</h2>
        <p>
          Information may be shared with service providers involved in payment, messaging, infrastructure, and ticket fulfillment only as needed to operate the platform.
        </p>

        <h2>5. Retention and access</h2>
        <p>
          Booking and payment records may be retained for operational, support, compliance, and reconciliation purposes. Contact support for privacy-related requests.
        </p>
      </div>
    </section>
  );
}
