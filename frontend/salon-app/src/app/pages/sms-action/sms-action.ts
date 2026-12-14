import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { HttpClient } from '@angular/common/http';

interface AppointmentPublic {
  salonName?: string;
  clientName: string;
  employeeName: string;
  serviceName: string;
  startTime: string;
  endTime: string;
  totalDurationMinutes: number;
  status: string;
}

@Component({
  selector: 'app-sms-action',
  standalone: false,
  templateUrl: './sms-action.html',
  styleUrl: './sms-action.css'
})
export class SmsActionComponent implements OnInit {
  token = '';
  action: 'confirm' | 'cancel' = 'confirm';
  appointment: AppointmentPublic | null = null;

  loading = true;
  actionLoading = false;
  done = false;
  error = '';
  showModal = false;

  constructor(private route: ActivatedRoute, private http: HttpClient) {}

  ngOnInit() {
    this.token = this.route.snapshot.paramMap.get('token') || '';
    this.action = this.route.snapshot.data['action'] || 'confirm';

    this.http.get<AppointmentPublic>(`/api/appointments/token/${this.token}`)
      .subscribe({
        next: (appt) => {
          this.appointment = appt;
          this.loading = false;
        },
        error: () => {
          this.error = 'Termin nije pronađen ili link nije validan.';
          this.loading = false;
        }
      });
  }

  get isAlreadyHandled(): boolean {
    if (!this.appointment) return false;
    if (this.action === 'confirm') {
      return this.appointment.status === 'CONFIRMED';
    }
    return this.appointment.status === 'CANCELLED';
  }

  get isClosed(): boolean {
    if (!this.appointment) return false;
    const s = this.appointment.status;
    return s === 'COMPLETED' || s === 'CANCELLED' || s === 'NO_SHOW';
  }

  openModal() {
    this.showModal = true;
  }

  closeModal() {
    this.showModal = false;
  }

  performAction() {
    this.actionLoading = true;
    this.showModal = false;

    const url = this.action === 'confirm'
      ? `/api/appointments/confirm/${this.token}`
      : `/api/appointments/cancel/${this.token}`;

    this.http.post<AppointmentPublic>(url, {}).subscribe({
      next: (appt) => {
        this.appointment = appt;
        this.done = true;
        this.actionLoading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Došlo je do greške. Pokušajte ponovo.';
        this.actionLoading = false;
      }
    });
  }

  formatDate(iso: string): string {
    const d = new Date(iso);
    return d.toLocaleDateString('sr-Latn-RS', {
      weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'
    });
  }

  formatTime(iso: string): string {
    const d = new Date(iso);
    return d.toLocaleTimeString('sr-Latn-RS', { hour: '2-digit', minute: '2-digit' });
  }
}
