import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { ApiService, AuthResponse, EventResponse, HoldResponse, SeatResponse } from './api.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App implements OnInit, OnDestroy {
  user: AuthResponse | null = null;
  mode: 'login' | 'register' = 'login';
  authForm = {
    displayName: 'Demo Customer',
    email: window.location.hostname === 'localhost' ? '' : 'demo@tickets.davidepinna.dev',
    password: window.location.hostname === 'localhost' ? '' : 'ticketstream-demo-2027',
    role: 'CUSTOMER'
  };
  events: EventResponse[] = [];
  selectedEvent: EventResponse | null = null;
  seats: SeatResponse[] = [];
  hold: HoldResponse | null = null;
  reservations: HoldResponse[] = [];
  secondsLeft = 0;
  message = '';
  error = '';
  loading = false;
  private timer: any;
  private stomp: Client | null = null;

  constructor(private api: ApiService) {}

  ngOnInit(): void {
    this.user = this.api.session();
    this.loadEvents();
    if (this.user) this.loadReservations();
  }

  ngOnDestroy(): void {
    clearInterval(this.timer);
    this.stomp?.deactivate();
  }

  submitAuth(): void {
    this.loading = true;
    this.error = '';
    const request = this.mode === 'register'
      ? this.api.register(this.authForm)
      : this.api.login({ email: this.authForm.email, password: this.authForm.password });
    request.subscribe({
      next: auth => {
        this.api.setSession(auth);
        this.user = auth;
        this.loading = false;
        this.message = `Welcome, ${auth.displayName}`;
        this.loadReservations();
      },
      error: err => {
        this.loading = false;
        this.error = err.error?.message ?? 'Authentication failed';
      }
    });
  }

  logout(): void {
    this.api.logout();
    this.user = null;
    this.hold = null;
    this.reservations = [];
  }

  loadEvents(): void {
    this.api.events().subscribe({
      next: events => {
        this.events = events;
        if (events.length) this.selectEvent(events[0]);
      },
      error: () => this.error = 'Could not load events. The demo backend may be waking up.'
    });
  }

  selectEvent(event: EventResponse): void {
    this.selectedEvent = event;
    this.loadSeats();
    this.connectWebSocket(event.id);
  }

  loadSeats(): void {
    if (!this.selectedEvent) return;
    this.api.seats(this.selectedEvent.id).subscribe({
      next: seats => this.seats = seats,
      error: () => this.error = 'Could not load seats'
    });
  }

  rows(): { label: string; seats: SeatResponse[] }[] {
    const grouped = new Map<string, SeatResponse[]>();
    for (const seat of this.seats) {
      grouped.set(seat.rowLabel, [...(grouped.get(seat.rowLabel) ?? []), seat]);
    }
    return [...grouped.entries()].map(([label, seats]) => ({ label, seats }));
  }

  chooseSeat(seat: SeatResponse): void {
    if (!this.user) {
      this.error = 'Login first to hold a seat';
      return;
    }
    if (seat.status !== 'AVAILABLE' || this.hold) return;
    this.loading = true;
    this.api.hold(seat.eventId, seat.id).subscribe({
      next: hold => {
        this.loading = false;
        this.hold = hold;
        this.message = `Seat ${hold.seatLabel} held for you`;
        this.startCountdown(hold.expiresAt);
        this.loadSeats();
      },
      error: err => {
        this.loading = false;
        this.error = err.error?.message ?? 'Seat could not be held';
        this.loadSeats();
      }
    });
  }

  confirm(): void {
    if (!this.hold) return;
    this.loading = true;
    this.api.confirm(this.hold).subscribe({
      next: payment => {
        this.loading = false;
        this.message = `Seat ${payment.seatLabel} confirmed · CHF ${payment.amount}`;
        this.hold = null;
        clearInterval(this.timer);
        this.loadSeats();
        this.loadEvents();
        this.loadReservations();
      },
      error: err => {
        this.loading = false;
        this.error = err.error?.message ?? 'Payment failed';
      }
    });
  }

  release(): void {
    if (!this.hold) return;
    this.api.release(this.hold.reservationId).subscribe({
      next: () => {
        this.message = 'Seat released';
        this.hold = null;
        clearInterval(this.timer);
        this.loadSeats();
      },
      error: err => this.error = err.error?.message ?? 'Release failed'
    });
  }

  loadReservations(): void {
    this.api.myReservations().subscribe({
      next: reservations => this.reservations = reservations,
      error: () => {}
    });
  }

  count(status: string): number {
    return this.seats.filter(seat => seat.status === status).length;
  }

  private startCountdown(expiresAt: string): void {
    clearInterval(this.timer);
    const update = () => {
      this.secondsLeft = Math.max(0, Math.floor((new Date(expiresAt).getTime() - Date.now()) / 1000));
      if (this.secondsLeft === 0) {
        clearInterval(this.timer);
        this.hold = null;
        this.message = 'Hold expired, seat released';
        this.loadSeats();
      }
    };
    update();
    this.timer = setInterval(update, 1000);
  }

  private connectWebSocket(eventId: number): void {
    this.stomp?.deactivate();
    this.stomp = new Client({
      webSocketFactory: () => new SockJS(this.api.wsUrl),
      reconnectDelay: 5000,
      onConnect: () => {
        this.stomp?.subscribe(`/topic/events/${eventId}/seats`, message => {
          const update = JSON.parse(message.body);
          const seat = this.seats.find(candidate => candidate.id === update.seatId);
          if (seat) seat.status = update.status;
        });
      }
    });
    this.stomp.activate();
  }
}
