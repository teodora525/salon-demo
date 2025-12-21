import { Component, OnInit } from '@angular/core';
import { ReservationApiService } from '../../../services/reservation.service';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { EmployeeService } from '../../../services/employee.service';
import { ServicesApiService } from '../../../services/service.service';

import { ReservationDto } from '../../../models/reservation.model';
import { SalonHoursDto } from '../../../models/salon-hours.model';
import { Employee } from '../../../models/employee.model';
import { SalonService } from '../../../models/service.model';
import { Client } from '../../../models/client.model';
import {ClientsService} from '../../../services/client.service';

type Block = {
  reservation: ReservationDto;
  employeeId: number;
  colIndex: number;      // 0..employees-1
  rowStart: number;      // 1-based grid row (posle headera)
  rowSpan: number;       // koliko slotova zauzima
  labelTop: string;
  labelBottom: string;
};

@Component({
  selector: 'app-reservations-board',
  templateUrl: './reservation-board.html',
  styleUrls: ['./reservation-board.css'],
  standalone: false
})
export class ReservationBoard implements OnInit {
  loading = false;

  date = this.today();
  hours?: SalonHoursDto;

  slotMinutes = 15;
  slots: string[] = [];          // 'HH:mm'
  employees: Employee[] = [];
  reservations: ReservationDto[] = [];
  blocks: Block[] = [];

  // data za formu
  clients: Client[] = [];
  services: SalonService[] = [];

  // inline panel state
  formOpen = false;
  editId?: number;

  employeeId?: number;
  clientId?: number;
  serviceId?: number;

  startIso = '';
  endIso = '';
  durationMin = 15;
  note = '';

  // novi klijent
  clientMode: 'EXISTING' | 'NEW' = 'EXISTING';

  newClient: Partial<Client> = {
    name: '',
    lastName: '',
    phoneNumber: ''
  };


  constructor(
    private reservationApi: ReservationApiService,
    private salonHoursApi: SalonHoursApiService,
    private employeeService: EmployeeService,
    private servicesApi: ServicesApiService,
    private clientService: ClientsService
  ) {}

  ngOnInit(): void {
    this.loadAll();
  }

  onDateChange(value: string) {
    this.date = value;
    this.closeForm();
    this.loadAll();
  }

  loadAll() {
    this.loading = true;

    this.salonHoursApi.getForDate(this.date).subscribe({
      next: (h) => {
        this.hours = h;
        this.slots = h.open ? this.buildSlots(h.startTime, h.endTime, this.slotMinutes) : [];
        this.loadDeps();
      },
      error: () => (this.loading = false)
    });
  }

  private loadDeps() {
    this.employeeService.getAll().subscribe({
      next: (emps) => {
        this.employees = emps ?? [];

        this.servicesApi.getAll().subscribe({
          next: (svcs) => {
            this.services = svcs ?? [];

            this.clientService.getAll().subscribe({
              next: (cls) => {
                this.clients = cls ?? [];

                this.reservationApi.getDay(this.date).subscribe({
                  next: (res) => {
                    this.reservations = res ?? [];
                    this.blocks = this.computeBlocks();
                    this.loading = false;
                  },
                  error: () => (this.loading = false)
                });
              },
              error: () => (this.loading = false)
            });
          },
          error: () => (this.loading = false)
        });
      },
      error: () => (this.loading = false)
    });
  }

  // ====== UI akcije ======

  openCreate(emp: Employee, slotHHmm: string) {
    if (!this.hours?.open) return;

    this.formOpen = true;
    this.editId = undefined;

    this.employeeId = emp.id!;
    this.clientId = undefined;
    this.serviceId = undefined;

    this.note = '';
    this.durationMin = 15;

    this.startIso = `${this.date}T${slotHHmm}:00`;
    this.endIso = this.addMinutes(this.startIso, this.durationMin);
    this.clientMode = 'EXISTING';
    this.newClient = { name: '', lastName: '', phoneNumber: '' };

  }

  openEdit(block: Block) {
    const r = block.reservation;

    this.formOpen = true;
    this.editId = r.id;

    this.employeeId = r.employeeId;
    this.clientId = r.clientId;
    this.serviceId = r.serviceId;

    this.note = r.note ?? '';

    this.startIso = r.startTime;
    this.endIso = r.endTime;

    this.durationMin = this.diffMinutes(this.startIso, this.endIso);
    this.clientMode = 'EXISTING'; // edit pretpostavljam uvek postojeći
    this.newClient = { name: '', lastName: '', phoneNumber: '' };

  }

  closeForm() {
    this.formOpen = false;
    this.editId = undefined;

    this.employeeId = undefined;
    this.clientId = undefined;
    this.serviceId = undefined;

    this.startIso = '';
    this.endIso = '';
    this.durationMin = 15;
    this.note = '';
  }

  onServiceChange(value: string) {
    const id = Number(value);
    this.serviceId = isNaN(id) ? undefined : id;

    const svc = this.services.find(s => s.id === this.serviceId);
    const dur = svc?.duration ?? 15;

    this.durationMin = dur;
    if (this.startIso) this.endIso = this.addMinutes(this.startIso, dur);
  }

  decDuration() {
    if (!this.startIso) return;
    const next = Math.max(15, (this.durationMin || 15) - 15);
    this.durationMin = next;
    this.endIso = this.addMinutes(this.startIso, next);
  }

  incDuration() {
    if (!this.startIso) return;
    const next = (this.durationMin || 15) + 15;
    this.durationMin = next;
    this.endIso = this.addMinutes(this.startIso, next);
  }

  save() {
    if (!this.employeeId || !this.clientId || !this.serviceId || !this.startIso || !this.endIso) {
      alert('Popuni radnika, klijenta, uslugu i vreme.');
      return;
    }

    const dto: ReservationDto = {
      employeeId: this.employeeId,
      clientId: this.clientId,
      serviceId: this.serviceId,
      startTime: this.startIso,
      endTime: this.endIso,
      status: 'SCHEDULED',
      note: this.note?.trim() ? this.note.trim() : undefined
    };

    const req = this.editId
      ? this.reservationApi.update(this.editId, dto)
      : this.reservationApi.create(dto);

    req.subscribe({
      next: () => this.reloadDay(),
      error: (err) => alert(err?.error?.message ?? 'Greška pri čuvanju termina')
    });
  }

  remove() {
    if (!this.editId) return;
    const ok = confirm('Obrisati ovaj termin?');
    if (!ok) return;

    this.reservationApi.delete(this.editId).subscribe({
      next: () => this.reloadDay(),
      error: (err) => alert(err?.error?.message ?? 'Greška pri brisanju')
    });
  }

  private reloadDay() {
    this.closeForm();
    this.reservationApi.getDay(this.date).subscribe({
      next: (res) => {
        this.reservations = res ?? [];
        this.blocks = this.computeBlocks();
      }
    });
  }

  // ====== grid helpers ======

  // grid position (kolone radnici, redovi slotovi)
  private computeBlocks(): Block[] {
    const empIndex = new Map<number, number>();
    this.employees.forEach((e, idx) => empIndex.set(e.id!, idx));

    const result: Block[] = [];

    for (const r of this.reservations) {
      const col = empIndex.get(r.employeeId);
      if (col === undefined) continue;

      const startHHmm = r.startTime.substring(11, 16);
      const endHHmm = r.endTime.substring(11, 16);

      const rowStart0 = this.slots.indexOf(startHHmm);
      if (rowStart0 < 0) continue;

      const span = Math.max(1, this.diffMinutes(r.startTime, r.endTime) / this.slotMinutes);

      result.push({
        reservation: r,
        employeeId: r.employeeId,
        colIndex: col,
        rowStart: rowStart0 + 1, // jer grid redovi slotova kreću od 1
        rowSpan: span,
        labelTop: r.clientName ?? `Klijent #${r.clientId}`,
        labelBottom: r.serviceName ?? `Usluga #${r.serviceId}`
      });
    }

    return result;
  }

  // ====== time helpers ======

  private buildSlots(start: string, end: string, stepMin: number): string[] {
    const s = this.timeToMinutes(start);
    const e = this.timeToMinutes(end);
    const out: string[] = [];
    for (let t = s; t < e; t += stepMin) out.push(this.minutesToHHmm(t));
    return out;
  }

  private timeToMinutes(t: string): number {
    const parts = t.split(':').map(x => Number(x));
    return parts[0] * 60 + parts[1];
  }

  private minutesToHHmm(m: number): string {
    const hh = Math.floor(m / 60).toString().padStart(2, '0');
    const mm = (m % 60).toString().padStart(2, '0');
    return `${hh}:${mm}`;
  }

  private addMinutes(startIso: string, minutes: number): string {
    const d = new Date(startIso);
    d.setMinutes(d.getMinutes() + minutes);
    return this.toLocalIso(d);
  }

  private diffMinutes(aIso: string, bIso: string): number {
    const a = new Date(aIso).getTime();
    const b = new Date(bIso).getTime();
    return Math.round((b - a) / 60000);
  }

  private toLocalIso(d: Date): string {
    const yyyy = d.getFullYear();
    const MM = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    const hh = String(d.getHours()).padStart(2, '0');
    const mm = String(d.getMinutes()).padStart(2, '0');
    return `${yyyy}-${MM}-${dd}T${hh}:${mm}:00`;
  }

  private today(): string {
    const d = new Date();
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  // CSS helper
  blockStyle(b: Block) {
    return {
      'grid-column': String(b.colIndex + 2), // +1 jer prva kolona je vreme, +1 jer grid start at 1
      'grid-row': `${b.rowStart} / span ${b.rowSpan}`
    };
  }

  setClientMode(mode: 'EXISTING' | 'NEW') {
    this.clientMode = mode;
    if (mode === 'EXISTING') {
      this.newClient = { name: '', lastName: '', phoneNumber: '' };
    } else {
      this.clientId = undefined; // brišemo izbor postojećeg
    }
  }

}
