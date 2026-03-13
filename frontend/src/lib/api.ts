import type {
  AuthRequest,
  AuthResponse,
  BookingRequest,
  BookingResponse,
  CreatePaymentOrderRequest,
  PaymentFailureRequest,
  PaymentOrderResponse,
  PaymentResponse,
  VerifyPaymentRequest,
  UpdateUserRequest,
  UserRequest,
  UserResponse
} from "../types";

const headers = {
  "Content-Type": "application/json"
};

const sessionStorageKey = "bookitnow.current-session";

function getAuthHeaders() {
  const savedSession = window.localStorage.getItem(sessionStorageKey);
  if (!savedSession) {
    return headers;
  }

  const session = JSON.parse(savedSession) as { token: string };
  return {
    ...headers,
    Authorization: `Bearer ${session.token}`
  };
}

async function readJson<T>(response: Response): Promise<T> {
  if (!response.ok) {
    const payload = await response.json().catch(() => null);
    const message =
      payload?.message ?? payload?.error ?? "Request failed. Please try again.";
    throw new Error(message);
  }

  return response.json() as Promise<T>;
}

export async function createBooking(
  request: BookingRequest
): Promise<BookingResponse> {
  const response = await fetch("/api/bookings", {
    method: "POST",
    headers: getAuthHeaders(),
    body: JSON.stringify(request)
  });

  return readJson<BookingResponse>(response);
}

export async function getMyBookings(): Promise<BookingResponse[]> {
  const response = await fetch("/api/bookings/me", {
    headers: getAuthHeaders()
  });

  return readJson<BookingResponse[]>(response);
}

export async function cancelBooking(bookingId: string): Promise<BookingResponse> {
  const response = await fetch(`/api/bookings/${bookingId}/cancel`, {
    method: "PUT",
    headers: getAuthHeaders()
  });

  return readJson<BookingResponse>(response);
}

export async function registerUser(
  request: UserRequest
): Promise<UserResponse> {
  const response = await fetch("/api/users/register", {
    method: "POST",
    headers,
    body: JSON.stringify(request)
  });

  return readJson<UserResponse>(response);
}

export async function loginUser(
  request: AuthRequest
): Promise<AuthResponse> {
  const response = await fetch("/api/users/login", {
    method: "POST",
    headers,
    body: JSON.stringify(request)
  });

  return readJson<AuthResponse>(response);
}

export async function createPaymentOrder(
  request: CreatePaymentOrderRequest
): Promise<PaymentOrderResponse> {
  const response = await fetch("/api/payments/orders", {
    method: "POST",
    headers: getAuthHeaders(),
    body: JSON.stringify(request)
  });

  return readJson<PaymentOrderResponse>(response);
}

export async function verifyPayment(
  request: VerifyPaymentRequest
): Promise<PaymentResponse> {
  const response = await fetch("/api/payments/verify", {
    method: "POST",
    headers: getAuthHeaders(),
    body: JSON.stringify(request)
  });

  return readJson<PaymentResponse>(response);
}

export async function markPaymentFailed(
  request: PaymentFailureRequest
): Promise<PaymentResponse> {
  const response = await fetch("/api/payments/failed", {
    method: "POST",
    headers: getAuthHeaders(),
    body: JSON.stringify(request)
  });

  return readJson<PaymentResponse>(response);
}

export async function getCurrentUser(): Promise<UserResponse> {
  const response = await fetch("/api/users/me", {
    headers: getAuthHeaders()
  });

  return readJson<UserResponse>(response);
}

export async function updateCurrentUser(
  request: UpdateUserRequest
): Promise<UserResponse> {
  const response = await fetch("/api/users/me", {
    method: "PUT",
    headers: getAuthHeaders(),
    body: JSON.stringify(request)
  });

  return readJson<UserResponse>(response);
}
