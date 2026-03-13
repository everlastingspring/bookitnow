import type { TourEvent } from "../types";

export const artist = {
  name: "Aster Vale",
  tourName: "Midnight Atlas",
  tagline: "A cinematic night run across six cities.",
  blurb:
    "An official direct-ticketing experience for Aster Vale's 2026 arena tour, built for fast seat holds, payment confirmation, and instant fan notifications."
};

export const tourEvents: TourEvent[] = [
  {
    id: "event-midnight-atlas-bengaluru",
    slug: "bengaluru-orion-dome",
    city: "Bengaluru",
    venue: "Orion Dome",
    date: "June 14, 2026",
    time: "7:30 PM",
    seatMap: ["A1", "A2", "A3", "A4", "A5", "A6", "B1", "B2", "B3", "B4"],
    priceLabel: "From Rs 1,499",
    priceAmount: 1499,
    heroTag: "Opening night with full visual set",
    accent: "var(--accent-ember)",
    availability: "Limited floor seats"
  },
  {
    id: "event-midnight-atlas-mumbai",
    slug: "mumbai-harbour-stage",
    city: "Mumbai",
    venue: "Harbour Stage",
    date: "June 21, 2026",
    time: "8:00 PM",
    seatMap: ["A1", "A2", "A3", "A4", "C1", "C2", "C3", "C4"],
    priceLabel: "From Rs 1,799",
    priceAmount: 1799,
    heroTag: "Waterfront arena production",
    accent: "var(--accent-gold)",
    availability: "Fast-selling premium bowl"
  },
  {
    id: "event-midnight-atlas-delhi",
    slug: "delhi-lunar-grounds",
    city: "Delhi",
    venue: "Lunar Grounds",
    date: "June 28, 2026",
    time: "7:00 PM",
    seatMap: ["P1", "P2", "P3", "P4", "S1", "S2", "S3", "S4"],
    priceLabel: "From Rs 1,299",
    priceAmount: 1299,
    heroTag: "Final India headline date",
    accent: "var(--accent-ice)",
    availability: "General bowl available"
  }
];
