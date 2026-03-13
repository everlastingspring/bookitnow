export type TourEvent = {
  id: string;
  slug: string;
  city: string;
  venue: string;
  date: string;
  time: string;
  seatMap: string[];
  priceLabel: string;
  priceAmount: number;
  heroTag: string;
  accent: string;
  availability: string;
};

export type UserRequest = {
  email: string;
  password: string;
  fullName: string;
  phone: string;
};

export type UpdateUserRequest = {
  email: string;
  fullName: string;
  phone: string;
};

export type UserResponse = {
  id: string;
  email: string;
  fullName: string;
  phone: string;
  createdAt: string;
};

export type AuthRequest = {
  email: string;
  password: string;
};

export type AuthResponse = {
  accessToken: string;
  tokenType: string;
  user: UserResponse;
};

export type BookingRequest = {
  eventId: string;
  seatNumber: string;
};

export type BookingResponse = {
  bookingId?: string;
  userId?: string;
  eventId?: string;
  seatNumber?: string;
  status: string;
  createdAt?: string;
  message?: string | null;
};

export type CreatePaymentOrderRequest = {
  bookingId: string;
  amount: number;
  paymentMethod: string;
};

export type PaymentOrderResponse = {
  paymentId: string;
  bookingId: string;
  amount: number;
  currency: string;
  status: string;
  paymentMethod: string;
  providerName: string;
  providerOrderId: string;
  providerKeyId: string;
  checkoutName: string;
  checkoutDescription: string;
  createdAt: string;
};

export type VerifyPaymentRequest = {
  paymentId: string;
  providerOrderId: string;
  providerPaymentId: string;
  providerSignature: string;
};

export type PaymentFailureRequest = {
  paymentId: string;
  providerOrderId: string;
  providerPaymentId?: string;
  failureReason: string;
};

export type PaymentResponse = {
  paymentId: string;
  bookingId: string;
  userId: string;
  amount: number;
  status: string;
  providerName: string;
  providerOrderId: string;
  providerPaymentId?: string | null;
  paymentMethod: string;
  currencyCode?: string | null;
  failureReason?: string | null;
  createdAt: string;
};
