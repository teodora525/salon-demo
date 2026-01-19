import { Component, OnInit, OnDestroy } from '@angular/core';
import { ReservationApiService } from '../../../services/reservation.service';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { EmployeeService } from '../../../services/employee.service';
import { ServicesApiService } from '../../../services/service.service';
import { ClientsService } from '../../../services/client.service';

import { ReservationDto } from '../../../models/reservation.model';
import { SalonHoursDto } from '../../../models/salon-hours.model';
import { Employee } from '../../../models/employee.model';
import { SalonService } from '../../../models/service.model';
import { Client, Gender } from '../../../models/client.model';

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

  /* ===== BASIC STATE ===== */
  loading = false;
  date = this.today();
  hours?: SalonHoursDto;

  slotMinutes = 15;
  rowHeightPx = 22; // 15min = 22px (po CSS-u)

  slots: string[] = [];

  employees: Employee[] = [];
  reservations: ReservationDto[] = [];
  blocks: Block[] = [];

  services: SalonService[] = [];
  clients: Client[] = [];

  /* ===== MODAL STATE ===== */
  formOpen = false;
  editId?: number;

  employeeId?: number;
  clientId?: number;
  serviceId?: number;

  startIso = '';
  endIso = '';
  durationMin = 15;
  note = '';

  clientMode: 'EXISTING' | 'NEW' = 'EXISTING';
  newClient: Partial<Client> = {
    name: '',
    lastName: '',
    phoneNumber: '',
    gender: undefined
  };

  genders = Object.values(Gender);

  /* ===== NOW LINE ===== */
  nowLineTopPx: number | null = null;
  private nowTimer?: any;

  /* ===== DRAG & DROP ===== */
  draggingId?: number;

  /* ===== RESIZE STATE ===== */
  resizingId?: number;
  private resizeStartY = 0;
  private resizeOrigStartIso = '';
  private resizeOrigEndIso = '';
  private resizeOrigRowSpan = 0;

  private onWinMoveBound = (e: MouseEvent) => this.onResizeMove(e);
  private onWinUpBound = (e: MouseEvent) => this.onResizeEnd(e);

  constructor(
    private reservationApi: ReservationApiService,
    private salonHoursApi: SalonHoursApiService,
    private employeeService: EmployeeService,
    private servicesApi: ServicesApiService,
    private clientService: ClientsService
  ) {}

  /* ========================= INIT ========================= */

  ngOnInit(): void {
    this.loadAll();
    this.updateNowLine();
    this.nowTimer = setInterval(() => this.updateNowLine(), 30_000);
  }

  ngOnDestroy(): void {
    if (this.nowTimer) clearInterval(this.nowTimer);
    this.detachResizeListeners();
  }

  onDateChange(value: string) {
    this.date = value;
    this.closeForm();
    this.loadAll();
  }

  /* ========================= LOAD ========================= */

  loadAll() {
    this.loading = true;

    this.salonHoursApi.getForDate(this.date).subscribe({
      next: h => {
        this.hours = h;
        this.slots = h.open ? this.buildSlots(h.startTime, h.endTime, this.slotMinutes) : [];
        this.loadDeps();
        this.updateNowLine();
      },
      error: () => this.loading = false
    });
  }

  private loadDeps() {
    this.employeeService.getAll().subscribe(emps => {
      this.employees = emps ?? [];

      this.servicesApi.getAll().subscribe(svcs => {
        this.services = svcs ?? [];

        this.clientService.getAll().subscribe(cls => {
          this.clients = cls ?? [];

          this.reservationApi.getDay(this.date).subscribe(res => {
            this.reservations = res ?? [];
            this.blocks = this.computeBlocks();
            this.loading = false;
          });
        });
      });
    });
  }

  /* ========================= CREATE / EDIT ========================= */

  openCreate(emp: Employee, slotHHmm: string) {
    if (!this.hours?.open) return;

    this.formOpen = true;
    this.editId = undefined;

    this.employeeId = emp.id!;
    this.clientId = undefined;
    this.serviceId = undefined;

    this.startIso = `${this.date}T${slotHHmm}:00`;
    this.durationMin = 15;
    this.endIso = this.addMinutes(this.startIso, 15);

    this.note = '';
    this.clientMode = 'EXISTING';
    this.newClient = { name: '', lastName: '', phoneNumber: '', gender: undefined };
  }

  openEdit(b: Block) {
    const r = b.reservation;

    this.formOpen = true;
    this.editId = r.id;

    this.employeeId = r.employeeId;
    this.clientId = r.clientId;
    this.serviceId = r.serviceId;

    this.startIso = r.startTime;
    this.endIso = r.endTime;
    this.durationMin = Math.max(15, this.diffMinutes(r.startTime, r.endTime));

    this.note = r.note ?? '';
    this.clientMode = 'EXISTING';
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

  setClientMode(mode: 'EXISTING' | 'NEW') {
    this.clientMode = mode;
    if (mode === 'EXISTING') {
      this.newClient = { name: '', lastName: '', phoneNumber: '', gender: undefined };
    } else {
      this.clientId = undefined;
    }
  }

  /* ========================= SERVICE / DURATION ========================= */

  onServiceChange(value: string) {
    const id = Number(value);
    this.serviceId = isNaN(id) ? undefined : id;

    const svc = this.services.find(s => s.id === this.serviceId);
    const dur = this.snapToStep(svc?.duration ?? 15, 15);

    this.durationMin = dur;
    this.endIso = this.addMinutes(this.startIso, dur);
  }

  incDuration() {
    if (!this.startIso) return;
    const next = this.durationMin + 15;
    this.durationMin = next;
    this.endIso = this.addMinutes(this.startIso, next);
  }

  decDuration() {
    if (!this.startIso) return;
    const next = Math.max(15, this.durationMin - 15);
    this.durationMin = next;
    this.endIso = this.addMinutes(this.startIso, next);
  }

  onDurationSlider(value: string) {
    if (!this.startIso) return;
    const v = this.snapToStep(Number(value), 15);
    this.durationMin = v;
    this.endIso = this.addMinutes(this.startIso, v);
  }

  /* ========================= SAVE ========================= */

  save() {
    if (!this.employeeId || !this.serviceId || !this.startIso) {
      alert('Nedostaju podaci.');
      return;
    }

    const doSave = (finalClientId: number) => {
      const dto: ReservationDto = {
        employeeId: this.employeeId!,
        clientId: finalClientId,
        serviceId: this.serviceId!,
        startTime: this.startIso,
        endTime: this.endIso,
        status: 'SCHEDULED',
        note: this.note?.trim() || undefined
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
      if (!this.clientId) return alert('Izaberi klijenta.');
      doSave(this.clientId);
      return;
    }

    // NEW client
    const name = (this.newClient.name || '').trim();
    const lastName = (this.newClient.lastName || '').trim();
    const phone = (this.newClient.phoneNumber || '').trim();
    const gender = this.newClient.gender;

    if (!name || !lastName || !phone || !gender) {
      return alert('Popuni ime, prezime, telefon i pol za novog klijenta.');
    }

    // ClientsService mora imati create(dto)
    this.clientService.create({ name, lastName, phoneNumber: phone, gender }).subscribe({
      next: (created: any) => {
        const id = created?.id;
        if (!id) return alert('Klijent kreiran, ali nema id.');
        this.clientMode = 'EXISTING';
        this.clientId = id;
        doSave(id);
      },
      error: (err) => alert(err?.error?.message ?? 'Greška pri kreiranju klijenta')
    });
  }

  remove() {
    if (!this.editId) return;
    if (!confirm('Obrisati termin?')) return;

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

  /* ========================= DRAG & DROP ========================= */

  onDragStart(b: Block, ev: DragEvent) {
    // ako resize aktivan, ne draguj
    if (this.resizingId) return;

    this.draggingId = b.reservation.id;
    ev.dataTransfer?.setData('text/plain', String(b.reservation.id));
    if (ev.dataTransfer) ev.dataTransfer.effectAllowed = 'move';
  }

  onDragEnd() {
    this.draggingId = undefined;
  }

  allowDrop(ev: DragEvent) {
    ev.preventDefault();
    if (ev.dataTransfer) ev.dataTransfer.dropEffect = 'move';
  }

  onDropToSlot(emp: Employee, slotHHmm: string, ev: DragEvent) {
    ev.preventDefault();

    const id = Number(ev.dataTransfer?.getData('text/plain'));
    if (!id) return;

    const r = this.reservations.find(x => x.id === id);
    if (!r) return;

    const newStart = `${this.date}T${slotHHmm}:00`;
    const dur = Math.max(15, this.diffMinutes(r.startTime, r.endTime));
    const newEnd = this.addMinutes(newStart, dur);

    const dto: ReservationDto = {
      employeeId: emp.id!,
      clientId: r.clientId,
      serviceId: r.serviceId,
      startTime: newStart,
      endTime: this.clampEndToSalon(newStart, newEnd),
      status: r.status ?? 'SCHEDULED',
      note: r.note ?? undefined
    };

    this.reservationApi.update(id, dto).subscribe({
      next: () => this.reloadDay(),
      error: (err) => alert(err?.error?.message ?? 'Greška pri premeštanju termina')
    });
  }

  /* ========================= RESIZE (drag handle) ========================= */

  startResize(b: Block, ev: MouseEvent) {
    ev.preventDefault();
    ev.stopPropagation();

    this.resizingId = b.reservation.id;
    this.resizeStartY = ev.clientY;

    this.resizeOrigStartIso = b.reservation.startTime;
    this.resizeOrigEndIso = b.reservation.endTime;
    this.resizeOrigRowSpan = b.rowSpan;

    this.attachResizeListeners();
  }

  private onResizeMove(ev: MouseEvent) {
    if (!this.resizingId) return;

    const dy = ev.clientY - this.resizeStartY;

    // koliko 15-min koraka je pomereno (zaokruži)
    const deltaSteps = Math.round(dy / this.rowHeightPx);
    const deltaMin = deltaSteps * this.slotMinutes;

    const origDur = Math.max(15, this.diffMinutes(this.resizeOrigStartIso, this.resizeOrigEndIso));
    const newDur = Math.max(15, this.snapToStep(origDur + deltaMin, 15));

    const newEnd = this.addMinutes(this.resizeOrigStartIso, newDur);
    const clampedEnd = this.clampEndToSalon(this.resizeOrigStartIso, newEnd);

    // live update bloka u UI (bez API poziva dok ne pusti miš)
    const blk = this.blocks.find(x => x.reservation.id === this.resizingId);
    if (!blk) return;

    blk.reservation.endTime = clampedEnd;

    const span = Math.max(1, Math.round(this.diffMinutes(blk.reservation.startTime, blk.reservation.endTime) / this.slotMinutes));
    blk.rowSpan = span;
  }

  private onResizeEnd(_: MouseEvent) {
    if (!this.resizingId) return;

    const id = this.resizingId;
    this.detachResizeListeners();

    const r = this.reservations.find(x => x.id === id);
    const blk = this.blocks.find(x => x.reservation.id === id);

    if (!r || !blk) {
      this.resizingId = undefined;
      return;
    }

    // ako se end nije promenio, ništa
    const newEnd = blk.reservation.endTime;
    if (newEnd === this.resizeOrigEndIso) {
      this.resizingId = undefined;
      return;
    }

    // pošalji update (samo endTime menjamo)
    const dto: ReservationDto = {
      employeeId: r.employeeId,
      clientId: r.clientId,
      serviceId: r.serviceId,
      startTime: r.startTime,
      endTime: newEnd,
      status: r.status ?? 'SCHEDULED',
      note: r.note ?? undefined
    };

    this.reservationApi.update(id, dto).subscribe({
      next: () => {
        this.resizingId = undefined;
        this.reloadDay();
      },
      error: (err) => {
        // rollback UI
        blk.reservation.endTime = this.resizeOrigEndIso;
        blk.rowSpan = this.resizeOrigRowSpan;
        this.resizingId = undefined;
        alert(err?.error?.message ?? 'Greška pri promeni trajanja');
      }
    });
  }

  private attachResizeListeners() {
    window.addEventListener('mousemove', this.onWinMoveBound);
    window.addEventListener('mouseup', this.onWinUpBound);
  }

  private detachResizeListeners() {
    window.removeEventListener('mousemove', this.onWinMoveBound);
    window.removeEventListener('mouseup', this.onWinUpBound);
  }

  /* ========================= BLOCK LAYOUT (lanes) ========================= */

  private computeBlocks(): Block[] {
    const empIndex = new Map<number, number>();
    this.employees.forEach((e, i) => empIndex.set(e.id!, i));

    const byEmp = new Map<number, ReservationDto[]>();
    for (const r of this.reservations) {
      if (!byEmp.has(r.employeeId)) byEmp.set(r.employeeId, []);
      byEmp.get(r.employeeId)!.push(r);
    }

    const result: Block[] = [];

    for (const [empId, list] of byEmp) {
      const col = empIndex.get(empId);
      if (col === undefined) continue;

      const lanes: { endIso: string }[] = [];
      list.sort((a, b) => a.startTime.localeCompare(b.startTime));

      for (const r of list) {
        const startHHmm = r.startTime.substring(11, 16);
        const row = this.slots.indexOf(startHHmm);
        if (row < 0) continue;

        const span = Math.max(1, Math.round(this.diffMinutes(r.startTime, r.endTime) / this.slotMinutes));

        let laneIndex = -1;
        for (let i = 0; i < lanes.length; i++) {
          if (r.startTime >= lanes[i].endIso) { laneIndex = i; break; }
        }
        if (laneIndex === -1) {
          lanes.push({ endIso: r.endTime });
          laneIndex = lanes.length - 1;
        } else {
          lanes[laneIndex].endIso = r.endTime;
        }

        result.push({
          reservation: r,
          employeeId: empId,
          colIndex: col,
          rowStart: row + 1,
          rowSpan: span,
          labelTop: r.clientName ?? `Klijent #${r.clientId}`,
          labelBottom: r.serviceName ?? `Usluga #${r.serviceId}`,
          laneIndex,
          laneCount: 1 // popunimo ispod
        });
      }

      // postavi laneCount po overlap grupama “google style”
      // (jednostavno: maksimalan broj lane-ova koji se koristi kod tog radnika u ovom renderu)
      const maxLane = Math.max(1, ...result.filter(x => x.employeeId === empId).map(x => x.laneIndex + 1));
      for (const b of result) {
        if (b.employeeId === empId) b.laneCount = maxLane;
      }
    }

    return result;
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

  /* ========================= NOW LINE ========================= */

  private updateNowLine() {
    if (!this.hours?.open || !this.hours.startTime || !this.hours.endTime) {
      this.nowLineTopPx = null;
      return;
    }
    if (this.date !== this.today()) {
      this.nowLineTopPx = null;
      return;
    }

    const startM = this.timeToMin(this.hours.startTime);
    const endM = this.timeToMin(this.hours.endTime);

    const nowM = this.getNowMinutesInTZ('Europe/Belgrade');


    if (nowM < startM || nowM > endM) {
      this.nowLineTopPx = null;
      return;
    }

    const minutesFromStart = nowM - startM;
    const pxPerMinute = this.rowHeightPx / this.slotMinutes;
    this.nowLineTopPx = minutesFromStart * pxPerMinute;
  }

  /* ========================= TIME HELPERS ========================= */

  private buildSlots(start: string, end: string, step: number): string[] {
    const s = this.timeToMin(start);
    const e = this.timeToMin(end);
    const out: string[] = [];
    for (let t = s; t < e; t += step) out.push(this.minToHHmm(t));
    return out;
  }

  private timeToMin(t: string): number {
    const [h, m] = t.split(':').map(Number);
    return h * 60 + m;
  }

  private minToHHmm(m: number): string {
    const hh = String(Math.floor(m / 60)).padStart(2, '0');
    const mm = String(m % 60).padStart(2, '0');
    return `${hh}:${mm}`;
  }

  private addMinutes(iso: string, m: number): string {
    const d = new Date(iso);
    d.setMinutes(d.getMinutes() + m);
    return this.toIso(d);
  }

  private diffMinutes(a: string, b: string): number {
    return Math.round((new Date(b).getTime() - new Date(a).getTime()) / 60000);
  }

  private snapToStep(v: number, step: number): number {
    if (!isFinite(v)) return step;
    return Math.max(step, Math.round(v / step) * step);
  }

  private toIso(d: Date): string {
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
  private getNowMinutesInTZ(timeZone: string): number {
    const parts = new Intl.DateTimeFormat('en-GB', {
      timeZone,
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    }).formatToParts(new Date());

    const hh = Number(parts.find(p => p.type === 'hour')?.value ?? '0');
    const mm = Number(parts.find(p => p.type === 'minute')?.value ?? '0');
    return hh * 60 + mm;
  }

  /* ========================= CLAMP to salon hours ========================= */

  private clampEndToSalon(startIso: string, endIso: string): string {
    // ako nema hours, ne diraj
    if (!this.hours?.startTime || !this.hours?.endTime) return endIso;

    const salonEnd = `${this.date}T${this.hours.endTime}:00`;

    // end ne sme pre start, i ne sme posle salonEnd
    if (new Date(endIso).getTime() <= new Date(startIso).getTime()) {
      return this.addMinutes(startIso, 15);
    }

    if (new Date(endIso).getTime() > new Date(salonEnd).getTime()) {
      return salonEnd;
    }

    return endIso;
  }

  getSelectedEmployeeName(): string {
    if (!this.employeeId) return '';
    const emp = this.employees.find(e => e.id === this.employeeId);
    return emp ? `${emp.name} ${emp.lastName}` : '';
  }

  getTimeRangeLabel(): string {
    if (!this.startIso || !this.endIso) return '';
    return `${this.startIso.substring(11,16)} → ${this.endIso.substring(11,16)}`;
  }
}
