import { Component, OnInit, OnDestroy } from '@angular/core';
import { ReservationApiService } from '../../../services/reservation.service';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { EmployeeService } from '../../../services/employee.service';
import { ServicesApiService } from '../../../services/service.service';

import { ReservationDto } from '../../../models/reservation.model';
import { SalonHoursDto } from '../../../models/salon-hours.model';
import { Employee } from '../../../models/employee.model';
import { SalonService } from '../../../models/service.model';
import { Client, Gender } from '../../../models/client.model';
import { ClientsService } from '../../../services/client.service';

type Block = {
  reservation: ReservationDto;
  employeeId: number;
  colIndex: number;
  rowStart: number;
  rowSpan: number;
  labelTop: string;
  labelBottom: string;

  laneIndex: number;
  laneCount: number;
};

@Component({
  selector: 'app-reservations-board',
  templateUrl: './reservation-board.html',
  styleUrls: ['./reservation-board.css'],
  standalone: false
})
export class ReservationBoard implements OnInit, OnDestroy {
  loading = false;

  date = this.today();
  hours?: SalonHoursDto;

  // grid na 15min
  slotMinutes = 15;
  slots: string[] = [];

  employees: Employee[] = [];
  reservations: ReservationDto[] = [];
  blocks: Block[] = [];

  clients: Client[] = [];
  services: SalonService[] = [];

  // modal state
  formOpen = false;
  editId?: number;

  employeeId?: number;
  clientId?: number;
  serviceId?: number;

  startIso = '';
  endIso = '';
  durationMin = 15;
  note = '';

  // klient: existing/new
  clientMode: 'EXISTING' | 'NEW' = 'EXISTING';

  // ✅ gender je obavezan u Client modelu -> moramo ga imati
  newClient: Partial<Client> = {
    name: '',
    lastName: '',
    phoneNumber: '',
    gender: Gender.ZENSKI
  };

  genders = Object.values(Gender); // za dropdown u HTML-u (MUSKI/ZENSKI)

  // now line
  nowLineTopPx: number | null = null;
  private nowTimer?: any;

  constructor(
    private reservationApi: ReservationApiService,
    private salonHoursApi: SalonHoursApiService,
    private employeeService: EmployeeService,
    private servicesApi: ServicesApiService,
    private clientService: ClientsService
  ) {}

  ngOnInit(): void {
    this.loadAll();

    this.updateNowLine();
    this.nowTimer = setInterval(() => this.updateNowLine(), 30_000);
  }

  ngOnDestroy(): void {
    if (this.nowTimer) clearInterval(this.nowTimer);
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
        this.updateNowLine();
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
                    this.updateNowLine();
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

  // ===== UI =====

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
    this.newClient = { name: '', lastName: '', phoneNumber: '', gender: Gender.ZENSKI };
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

    this.durationMin = Math.max(15, this.diffMinutes(this.startIso, this.endIso));
    this.clientMode = 'EXISTING';
    this.newClient = { name: '', lastName: '', phoneNumber: '', gender: Gender.ZENSKI };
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

    this.clientMode = 'EXISTING';
    this.newClient = { name: '', lastName: '', phoneNumber: '', gender: Gender.ZENSKI };
  }

  setClientMode(mode: 'EXISTING' | 'NEW') {
    this.clientMode = mode;
    if (mode === 'EXISTING') {
      this.newClient = { name: '', lastName: '', phoneNumber: '', gender: Gender.ZENSKI };
    } else {
      this.clientId = undefined;
    }
  }

  onServiceChange(value: string) {
    const id = Number(value);
    this.serviceId = isNaN(id) ? undefined : id;

    const svc = this.services.find(s => s.id === this.serviceId);
    const durRaw = svc?.duration ?? 15;

    const dur = this.snapToStep(durRaw, 15);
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

  onDurationSlider(value: string) {
    if (!this.startIso) return;
    const v = Number(value);
    if (isNaN(v) || v < 15) return;

    const snapped = this.snapToStep(v, 15);
    this.durationMin = snapped;
    this.endIso = this.addMinutes(this.startIso, snapped);
  }

  save() {
    if (!this.employeeId || !this.serviceId || !this.startIso) {
      alert('Popuni radnika, uslugu i vreme.');
      return;
    }

    this.durationMin = this.snapToStep(this.durationMin || 15, 15);
    this.endIso = this.addMinutes(this.startIso, this.durationMin);

    const doSaveWithClient = (finalClientId: number) => {
      const dto: ReservationDto = {
        employeeId: this.employeeId!,
        clientId: finalClientId,
        serviceId: this.serviceId!,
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
    };

    if (this.clientMode === 'EXISTING') {
      if (!this.clientId) {
        alert('Izaberi klijenta ili pređi na "Novi".');
        return;
      }
      doSaveWithClient(this.clientId);
      return;
    }

    // NEW client
    const name = (this.newClient.name || '').trim();
    const lastName = (this.newClient.lastName || '').trim();
    const phone = (this.newClient.phoneNumber || '').trim();
    const gender = this.newClient.gender as Gender | undefined;

    if (!name || !lastName || !phone || !gender) {
      alert('Popuni ime, prezime, telefon i pol za novog klijenta.');
      return;
    }

    // ⚠️ ClientsService.create mora da postoji
    this.clientService.create({
      name,
      lastName,
      phoneNumber: phone,
      gender
    }).subscribe({
      next: (created: any) => {
        const newId = created?.id;
        if (!newId) {
          alert('Klijent je kreiran, ali nije vraćen id.');
          return;
        }

        // osveži listu klijenata da se pojavi u dropdown-u
        this.clientService.getAll().subscribe({
          next: (cls) => (this.clients = cls ?? [])
        });

        this.clientMode = 'EXISTING';
        this.clientId = newId;
        doSaveWithClient(newId);
      },
      error: (err) => alert(err?.error?.message ?? 'Greška pri kreiranju klijenta')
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
        this.updateNowLine();
      }
    });
  }

  // ===== Blocks with overlap lanes =====

  private computeBlocks(): Block[] {
    const empIndex = new Map<number, number>();
    this.employees.forEach((e, idx) => empIndex.set(e.id!, idx));

    const byEmp = new Map<number, ReservationDto[]>();
    for (const r of this.reservations) {
      if (!byEmp.has(r.employeeId)) byEmp.set(r.employeeId, []);
      byEmp.get(r.employeeId)!.push(r);
    }

    const allBlocks: Block[] = [];

    for (const [employeeId, list] of byEmp.entries()) {
      const col = empIndex.get(employeeId);
      if (col === undefined) continue;

      const sorted = [...list].sort((a, b) => a.startTime.localeCompare(b.startTime));

      type Lane = { endIso: string };
      const lanes: Lane[] = [];

      let groupBlocks: Block[] = [];
      let groupMaxEnd = '';

      const flushGroup = () => {
        if (groupBlocks.length === 0) return;
        const laneCount = Math.max(...groupBlocks.map(b => b.laneIndex)) + 1;
        for (const b of groupBlocks) b.laneCount = laneCount;
        allBlocks.push(...groupBlocks);
        groupBlocks = [];
        groupMaxEnd = '';
      };

      for (const r of sorted) {
        const start = r.startTime;
        const end = r.endTime;

        const startHHmm = start.substring(11, 16);
        const rowStart0 = this.slots.indexOf(startHHmm);
        if (rowStart0 < 0) continue;

        const span = Math.max(1, Math.round(this.diffMinutes(start, end) / this.slotMinutes));

        let laneIndex = -1;
        for (let i = 0; i < lanes.length; i++) {
          if (start >= lanes[i].endIso) { laneIndex = i; break; }
        }
        if (laneIndex === -1) {
          lanes.push({ endIso: end });
          laneIndex = lanes.length - 1;
        } else {
          lanes[laneIndex].endIso = end;
        }

        const b: Block = {
          reservation: r,
          employeeId,
          colIndex: col,
          rowStart: rowStart0 + 1,
          rowSpan: span,
          labelTop: r.clientName ?? `Klijent #${r.clientId}`,
          labelBottom: r.serviceName ?? `Usluga #${r.serviceId}`,
          laneIndex,
          laneCount: 1
        };

        if (!groupMaxEnd) {
          groupMaxEnd = end;
          groupBlocks.push(b);
        } else {
          if (start >= groupMaxEnd) {
            flushGroup();
            groupMaxEnd = end;
            groupBlocks.push(b);
          } else {
            groupBlocks.push(b);
            if (end > groupMaxEnd) groupMaxEnd = end;
          }
        }
      }

      flushGroup();
    }

    return allBlocks;
  }

  blockStyle(b: Block) {
    const baseCol = b.colIndex + 2;

    const gapPx = 6;
    const laneCount = b.laneCount || 1;
    const widthPct = 100 / laneCount;
    const leftPct = b.laneIndex * widthPct;

    return {
      'grid-column': String(baseCol),
      'grid-row': `${b.rowStart} / span ${b.rowSpan}`,
      'width': `calc(${widthPct}% - ${gapPx}px)`,
      'left': `calc(${leftPct}% + ${gapPx / 2}px)`
    };
  }

  // ===== Now line =====

  private updateNowLine() {
    if (!this.hours?.open || !this.hours.startTime || !this.hours.endTime) {
      this.nowLineTopPx = null;
      return;
    }

    if (this.date !== this.today()) {
      this.nowLineTopPx = null;
      return;
    }

    const startM = this.timeToMinutes(this.hours.startTime);
    const endM = this.timeToMinutes(this.hours.endTime);

    const now = new Date();
    const nowM = now.getHours() * 60 + now.getMinutes();

    if (nowM < startM || nowM > endM) {
      this.nowLineTopPx = null;
      return;
    }

    // 1 row = 22px (15min)
    const minutesFromStart = nowM - startM;
    const pxPerMinute = 22 / this.slotMinutes;
    this.nowLineTopPx = minutesFromStart * pxPerMinute;
  }

  // ===== Time helpers =====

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

  private snapToStep(minutes: number, step: number): number {
    if (minutes <= 0) return step;
    const snapped = Math.round(minutes / step) * step;
    return Math.max(step, snapped);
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
}
