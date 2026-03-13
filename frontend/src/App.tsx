import { Route, Routes } from "react-router-dom";
import { AppShell } from "./components/AppShell";
import { EventDetailPage } from "./pages/EventDetailPage";
import { HomePage } from "./pages/HomePage";
import { MyTicketsPage } from "./pages/MyTicketsPage";
import { AccountPage } from "./pages/AccountPage";
import { CheckoutPage } from "./pages/CheckoutPage";
import { TermsPage } from "./pages/TermsPage";
import { PrivacyPage } from "./pages/PrivacyPage";

export default function App() {
  return (
    <AppShell>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/account" element={<AccountPage />} />
        <Route path="/checkout/:bookingId" element={<CheckoutPage />} />
        <Route path="/events/:eventSlug" element={<EventDetailPage />} />
        <Route path="/my-tickets" element={<MyTicketsPage />} />
        <Route path="/terms" element={<TermsPage />} />
        <Route path="/privacy" element={<PrivacyPage />} />
      </Routes>
    </AppShell>
  );
}
