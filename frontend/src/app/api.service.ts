import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface AuthResponse { token: string; userId: number; displayName: string; email: string; role: string; }
export interface EventResponse { id: number; name: string; venue: string; city: string; startsAt: string; description: string; totalSeats: number; availableSeats: number; }
export interface SeatResponse { id: number; eventId: number; rowLabel: string; seatNumber: number; label: string; price: number; status: string; }
export interface HoldResponse { reservationId: number; eventId: number; seatId: number; seatLabel: string; status: string; lockToken: string; expiresAt: string; totalAmount: number; }
export interface PaymentResponse { paymentId: number; reservationId: number; seatLabel: string; paymentStatus: string; reservationStatus: string; amount: number; currency: string; replayed: boolean; }

@Injectable({ providedIn: 'root' })
export class ApiService {
  readonly baseUrl = window.location.hostname === 'localhost' ? 'http://localhost:8083/api' : '/api';
  readonly wsUrl = window.location.hostname === 'localhost' ? 'ws://localhost:8083/ws' : `wss://${window.location.host}/ws`;

  constructor(private http: HttpClient) {}

  get token(): string | null { return localStorage.getItem('ticketstream-token'); }
  setSession(auth: AuthResponse): void {
    localStorage.setItem('ticketstream-token', auth.token);
    localStorage.setItem('ticketstream-user', JSON.stringify(auth));
  }
  session(): AuthResponse | null {
    const raw = localStorage.getItem('ticketstream-user');
    return raw ? JSON.parse(raw) as AuthResponse : null;
  }
  logout(): void {
    localStorage.removeItem('ticketstream-token');
    localStorage.removeItem('ticketstream-user');
  }
  private headers(extra: Record<string, string> = {}): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${this.token ?? ''}`, ...extra });
  }
  register(payload: any): Observable<AuthResponse> { return this.http.post<AuthResponse>(`${this.baseUrl}/auth/register`, payload); }
  login(payload: any): Observable<AuthResponse> { return this.http.post<AuthResponse>(`${this.baseUrl}/auth/login`, payload); }
  events(): Observable<EventResponse[]> { return this.http.get<EventResponse[]>(`${this.baseUrl}/events`); }
  seats(eventId: number): Observable<SeatResponse[]> { return this.http.get<SeatResponse[]>(`${this.baseUrl}/events/${eventId}/seats`); }
  hold(eventId: number, seatId: number): Observable<HoldResponse> {
    return this.http.post<HoldResponse>(`${this.baseUrl}/events/${eventId}/seats/${seatId}/hold`, {}, { headers: this.headers() });
  }
  release(reservationId: number): Observable<HoldResponse> {
    return this.http.post<HoldResponse>(`${this.baseUrl}/reservations/${reservationId}/release`, {}, { headers: this.headers() });
  }
  confirm(hold: HoldResponse): Observable<PaymentResponse> {
    const key = `ticketstream-${hold.reservationId}-${hold.lockToken}`;
    return this.http.post<PaymentResponse>(
      `${this.baseUrl}/reservations/${hold.reservationId}/confirm`,
      { lockToken: hold.lockToken, paymentMethodToken: 'demo_success' },
      { headers: this.headers({ 'Idempotency-Key': key }) });
  }
  myReservations(): Observable<HoldResponse[]> {
    return this.http.get<HoldResponse[]>(`${this.baseUrl}/reservations/me`, { headers: this.headers() });
  }
}
