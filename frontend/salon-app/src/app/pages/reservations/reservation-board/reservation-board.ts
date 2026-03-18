import {Component, OnInit, OnDestroy, ElementRef, ViewChild, HostListener, ChangeDetectionStrategy, ChangeDetectorRef} from '@angular/core';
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

import { ProductService } from '../../../services/product.service';
import { CheckoutService, CheckoutRequest } from '../../../services/checkout.service';
import { Product } from '../../../models/product.model';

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
  changeDetection: ChangeDetectionStrategy.OnPush,
  standalone: false
})
export class ReservationBoard implements OnInit, OnDestroy {

  @ViewChild('gridBody') gridBodyRef?: ElementRef<HTMLDivElement>;

  /* ===== BASIC STATE ===== */
  loading = false;
  date = this.today();
  hours?: SalonHoursDto;
  editStatus: any = 'SCHEDULED';

  slotMinutes = 15;
  rowHeightPx = 22; // 15min = 22px (po CSS-u)

  slots: string[] = [];

  employees: Employee[] = [];
  reservations: ReservationDto[] = [];
  blocks: Block[] = [];

  employeeRangeMap = new Map<number, { start: string; end: string }>(); // "HH:mm"
  employeeOffMap = new Map<number, boolean>();

  services: SalonService[] = [];
  clients: Client[] = [];
  currentReservation?: ReservationDto;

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

  /* ✅ SEARCH: CLIENT */
  clientQuery = '';
  filteredClients: Client[] = [];
  showClientDropdown = false;

  /* ✅ SEARCH: SERVICE (single) */
  serviceQuery = '';
  filteredServices: SalonService[] = [];
  showServiceDropdown = false;

  /* ===== PAYMENT MODAL ===== */
  paymentOpen = false;
  paymentReservation?: ReservationDto;

  allProducts: Product[] = [];
  productPickId?: number;

  cart: { productId: number; name: string; unitPrice: number; qty: number; stock: number }[] = [];

  payMethod: 'CASH' | 'CARD' = 'CASH';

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
  private onWinUpBound = (_e: MouseEvent) => this.onResizeEnd();

  constructor(
    private reservationApi: ReservationApiService,
    private salonHoursApi: SalonHoursApiService,
    private employeeService: EmployeeService,
    private servicesApi: ServicesApiService,
    private clientService: ClientsService,
    private productService: ProductService,
    private checkoutService: CheckoutService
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

  /* ========================= SALON RANGE HELPERS (NEW DTO) ========================= */

  private salonStart(): string | null {
    if (!this.hours?.open) return null;
    return this.hours.firstShiftStart ?? null;
  }

  private salonEnd(): string | null {
    if (!this.hours?.open) return null;
    return this.hours.secondShiftEnd ?? null;
  }

  /* ========================= LOAD ========================= */

  loadAll() {
    this.loading = true;

    // this.salonHoursApi.getForDate(this.date).subscribe({
    //   next: (h) => {
    //     this.hours = h;
    //
    //     const st = this.salonStart();
    //     const en = this.salonEnd();
    //
    //     this.slots = (h.open && st && en) ? this.buildSlots(st, en, this.slotMinutes) : [];
    //     this.loadDeps();
    //     this.updateNowLine();
    //   },
    //   error: () => (this.loading = false)
    // });

    this.salonHoursApi.getForDate(this.date).subscribe({
      next: (h) => {
        console.log('HOURS for', this.date, h);
        this.hours = h;

        const st = this.salonStart();
        const en = this.salonEnd();

        console.log('GRID RANGE', st, '->', en);

        this.slots = (h.open && st && en) ? this.buildSlots(st, en, this.slotMinutes) : [];
        this.loadDeps();
        this.updateNowLine();
      },
      error: () => (this.loading = false)
    });

  }

  private loadDeps() {
    this.employeeService.getAll().subscribe(emps => {
      this.employees = emps ?? [];

      this.employeeOffMap.clear();

      // Ako je salon zatvoren, svi zaposleni su OFF i nema potrebe za API pozivima
      if (!this.hours?.open) {
        for (const e of this.employees) {
          this.employeeOffMap.set(e.id!, true);
        }
        
        this.servicesApi.getAll().subscribe(svcs => {
          this.services = svcs ?? [];
          this.clientService.getAll().subscribe(cls => {
            this.clients = cls ?? [];
            this.reservationApi.getDay(this.date).subscribe(res => {
              this.reservations = res ?? [];
              this.blocks = this.computeBlocks();
              this.loading = false;
              setTimeout(() => this.updateNowLine(), 0);
            });
          });
        });
        return;
      }

    // ✅ 1) odredi ko je OFF za izabrani datum
    const checks = (this.employees ?? []).map(e => {
      const id = e.id!;
      return new Promise<void>((resolve) => {
        this.reservationApi.getEmployeeRange(id, this.date).subscribe({
          next: (range: any) => {
            const shift = String(range?.shift ?? range?.type ?? '').toUpperCase();
            if (shift === 'OFF') {
              this.employeeOffMap.set(id, true);
              this.employeeRangeMap.delete(id);
            } else {
              this.employeeRangeMap.set(id, { start: range.start, end: range.end });
              this.employeeOffMap.set(id, false);
            }
            resolve();
          },
          error: (err) => {
            const msg = err?.error?.message ?? err?.message ?? err;
            console.warn(`Employee ${id} range unavailable for ${this.date}:`, msg);
            this.employeeOffMap.set(id, true);
            this.employeeRangeMap.delete(id);
            resolve();
          }
        });
      });
    });

      // ✅ 2) tek kad završimo OFF check, učitaj ostalo
      Promise.all(checks).then(() => {
        this.servicesApi.getAll().subscribe(svcs => {
          this.services = svcs ?? [];

          this.clientService.getAll().subscribe(cls => {
            this.clients = cls ?? [];

            this.reservationApi.getDay(this.date).subscribe(res => {
              this.reservations = res ?? [];
              this.blocks = this.computeBlocks();
              this.loading = false;

              setTimeout(() => this.updateNowLine(), 0);
            });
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

    // ✅ reset search state
    this.clientQuery = '';
    this.filteredClients = [];
    this.showClientDropdown = false;

    this.serviceQuery = '';
    this.filteredServices = [];
    this.showServiceDropdown = false;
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
    this.currentReservation = b.reservation;
    this.editStatus = b.reservation.status ?? 'SCHEDULED';

    // ✅ sync search labels
    this.clientQuery = this.selectedClientLabel();
    this.filteredClients = [];
    this.showClientDropdown = false;

    this.serviceQuery = this.selectedServiceLabel();
    this.filteredServices = [];
    this.showServiceDropdown = false;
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
    this.currentReservation = undefined;

    // ✅ reset search state
    this.clientQuery = '';
    this.filteredClients = [];
    this.showClientDropdown = false;

    this.serviceQuery = '';
    this.filteredServices = [];
    this.showServiceDropdown = false;
  }

  setClientMode(mode: 'EXISTING' | 'NEW') {
    this.clientMode = mode;
    if (mode === 'EXISTING') {
      this.newClient = { name: '', lastName: '', phoneNumber: '', gender: undefined };
    } else {
      this.clientId = undefined;

      // ✅ clear picked existing
      this.clientQuery = '';
      this.filteredClients = [];
      this.showClientDropdown = false;
    }
  }

  /* ========================= ✅ CLIENT SEARCH ========================= */

  onClientQueryChange() {
    const q = (this.clientQuery || '').trim().toLowerCase();

    if (!q) {
      this.filteredClients = (this.clients ?? []).slice(0, 10);
      this.showClientDropdown = true;
      return;
    }

    this.filteredClients = (this.clients ?? [])
      .filter(c => {
        const text = `${c.name} ${c.lastName} ${c.phoneNumber ?? ''}`.toLowerCase();
        return text.includes(q);
      })
      .slice(0, 10);

    this.showClientDropdown = true;
  }

  onClientFocus() {
    this.showClientDropdown = true;
    this.onClientQueryChange();
  }

  onClientBlur() {
    setTimeout(() => (this.showClientDropdown = false), 120);
  }

  pickClient(c: Client) {
    this.clientId = c.id!;
    this.clientQuery = `${c.name} ${c.lastName} (${c.phoneNumber ?? ''})`;
    this.showClientDropdown = false;
    this.filteredClients = [];
  }

  clearClient() {
    this.clientId = undefined;
    this.clientQuery = '';
    this.filteredClients = [];
    this.showClientDropdown = false;
  }

  selectedClientLabel(): string {
    if (!this.clientId) return '';
    const c = this.clients.find(x => x.id === this.clientId);
    if (!c) return '';
    return `${c.name} ${c.lastName} (${c.phoneNumber ?? ''})`;
  }

  /* ========================= ✅ SERVICE SEARCH (single) ========================= */

  onServiceQueryChange() {
    const q = (this.serviceQuery || '').trim().toLowerCase();

    this.filteredServices = (this.services ?? [])
      .filter(s => {
        if (!q) return true;
        const text = `${s.name} ${s.duration} ${s.price}`.toLowerCase();
        return text.includes(q);
      })
      .slice(0, 10);

    this.showServiceDropdown = true;
  }

  onServiceBlur() {
    setTimeout(() => (this.showServiceDropdown = false), 120);
  }

  pickService(s: SalonService) {
    this.serviceId = s.id;

    // label u inputu
    this.serviceQuery = `${s.name} (${s.duration} min)`;

    // isto ponašanje kao stari select
    const dur = this.snapToStep(s.duration ?? 15, 15);
    this.durationMin = dur;
    this.endIso = this.addMinutes(this.startIso, dur);

    this.showServiceDropdown = false;
    this.filteredServices = [];
  }

  clearService() {
    this.serviceId = undefined;
    this.serviceQuery = '';
    this.filteredServices = [];
    this.showServiceDropdown = false;

    this.durationMin = 15;
    if (this.startIso) this.endIso = this.addMinutes(this.startIso, 15);
  }

  selectedServiceLabel(): string {
    if (!this.serviceId) return '';
    const s = this.services.find(x => x.id === this.serviceId);
    if (!s) return '';
    return `${s.name} (${s.duration} min)`;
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
        status: this.editId ? (this.editStatus ?? 'SCHEDULED') : 'SCHEDULED',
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

    this.clientService.create({ name, lastName, phoneNumber: phone, gender }).subscribe({
      next: (created: any) => {
        const id = created?.id;
        if (!id) return alert('Klijent kreiran, ali nema id.');
        this.clientMode = 'EXISTING';
        this.clientId = id;

        // ✅ set label
        this.clientQuery = this.selectedClientLabel();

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
        setTimeout(() => this.updateNowLine(), 0);
      }
    });
  }

  /* ========================= DRAG & DROP ========================= */

  onDragStart(b: Block, ev: DragEvent) {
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

    const deltaSteps = Math.round(dy / this.rowHeightPx);
    const deltaMin = deltaSteps * this.slotMinutes;

    const origDur = Math.max(15, this.diffMinutes(this.resizeOrigStartIso, this.resizeOrigEndIso));
    const newDur = Math.max(15, this.snapToStep(origDur + deltaMin, 15));

    const newEnd = this.addMinutes(this.resizeOrigStartIso, newDur);
    const clampedEnd = this.clampEndToSalon(this.resizeOrigStartIso, newEnd);

    const blk = this.blocks.find(x => x.reservation.id === this.resizingId);
    if (!blk) return;

    blk.reservation.endTime = clampedEnd;

    const span = Math.max(1, Math.round(this.diffMinutes(blk.reservation.startTime, blk.reservation.endTime) / this.slotMinutes));
    blk.rowSpan = span;
  }

  private onResizeEnd() {
    if (!this.resizingId) return;

    const id = this.resizingId;
    this.detachResizeListeners();

    const r = this.reservations.find(x => x.id === id);
    const blk = this.blocks.find(x => x.reservation.id === id);

    if (!r || !blk) {
      this.resizingId = undefined;
      return;
    }

    const newEnd = blk.reservation.endTime;
    if (newEnd === this.resizeOrigEndIso) {
      this.resizingId = undefined;
      return;
    }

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
          laneCount: 1
        });
      }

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
    const st = this.salonStart();
    const en = this.salonEnd();

    if (!this.hours?.open || !st || !en) {
      this.nowLineTopPx = null;
      return;
    }
    if (this.date !== this.today()) {
      this.nowLineTopPx = null;
      return;
    }

    const startM = this.timeToMin(st);
    const endM = this.timeToMin(en);
    const nowM = this.getNowMinutesInTZ('Europe/Belgrade');

    if (nowM < startM || nowM > endM) {
      this.nowLineTopPx = null;
      return;
    }

    const bodyEl = this.gridBodyRef?.nativeElement;
    if (!bodyEl || !this.slots?.length) {
      const minutesFromStart = nowM - startM;
      const pxPerMinute = this.rowHeightPx / this.slotMinutes;
      this.nowLineTopPx = minutesFromStart * pxPerMinute;
      return;
    }

    const bodyRect = bodyEl.getBoundingClientRect();
    const rowH = bodyRect.height / this.slots.length;
    const minutesFromStart = nowM - startM;
    const slotsFromStart = minutesFromStart / this.slotMinutes;

    this.nowLineTopPx = slotsFromStart * rowH;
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
    const st = this.salonStart();
    const en = this.salonEnd();

    if (!st || !en) return endIso;

    const salonEnd = `${this.date}T${en}:00`;

    if (new Date(endIso).getTime() <= new Date(startIso).getTime()) {
      return this.addMinutes(startIso, 15);
    }

    if (new Date(endIso).getTime() > new Date(salonEnd).getTime()) {
      return salonEnd;
    }

    return endIso;
  }

  /* ========================= UI LABELS / ACTIONS ========================= */

  getSelectedEmployeeName(): string {
    if (!this.employeeId) return '';
    const emp = this.employees.find(e => e.id === this.employeeId);
    return emp ? `${emp.name} ${emp.lastName}` : '';
  }

  getTimeRangeLabel(): string {
    if (!this.startIso || !this.endIso) return '';
    return `${this.startIso.substring(11,16)} → ${this.endIso.substring(11,16)}`;
  }

  cancelReservation() {
    if (!this.editId) return;

    if (!confirm('Da li sigurno želiš da otkažeš termin?')) return;

    this.reservationApi.cancel(this.editId).subscribe({
      next: () => {
        this.closeForm();
        this.reloadDay();
      },
      error: (err) => alert(err?.error?.message || 'Greška pri otkazivanju.')
    });
  }

  completeAndPay() {
    if (!this.editId) return;

    this.reservationApi.complete(this.editId).subscribe({
      next: (updated) => {
        this.closeForm();
        this.openPaymentModal(updated);
      },
      error: (err) => alert(err?.error?.message || 'Greška pri završavanju termina.')
    });
  }

  openPaymentModal(res: ReservationDto) {
    this.paymentReservation = res;
    this.paymentOpen = true;
    this.payMethod = 'CASH';
    this.cart = [];
    this.productPickId = undefined;

    this.productService.getAll().subscribe({
      next: (ps) => (this.allProducts = ps ?? []),
      error: () => (this.allProducts = [])
    });
  }

  closePayment() {
    this.paymentOpen = false;
    this.paymentReservation = undefined;
    this.cart = [];
    this.allProducts = [];
    this.productPickId = undefined;
    this.payMethod = 'CASH';
  }

  addProductToCart() {
    if (!this.productPickId) return;

    const p = this.allProducts.find(x => x.id === this.productPickId);
    if (!p) return;

    const existing = this.cart.find(x => x.productId === p.id);
    if (existing) {
      if (existing.qty + 1 > existing.stock) {
        alert('Nema dovoljno na stanju.');
        return;
      }
      existing.qty += 1;
      return;
    }

    if (p.quantity <= 0) {
      alert('Proizvod nije na stanju.');
      return;
    }

    this.cart.push({
      productId: p.id!,
      name: p.name,
      unitPrice: p.price,
      qty: 1,
      stock: p.quantity
    });
  }

  incQty(i: number) {
    const line = this.cart[i];
    if (!line) return;
    if (line.qty + 1 > line.stock) return alert('Nema dovoljno na stanju.');
    line.qty += 1;
  }

  decQty(i: number) {
    const line = this.cart[i];
    if (!line) return;
    line.qty = Math.max(1, line.qty - 1);
  }

  removeLine(i: number) {
    this.cart.splice(i, 1);
  }

  serviceAmount(): number {
    return Number(this.paymentReservation?.servicePrice ?? 0);
  }

  productsAmount(): number {
    return this.cart.reduce((sum, x) => sum + x.qty * x.unitPrice, 0);
  }

  totalAmount(): number {
    return this.serviceAmount() + this.productsAmount();
  }

  confirmPayment() {
    if (!this.paymentReservation?.id) return;

    const req: CheckoutRequest = {
      reservationId: this.paymentReservation.id,
      paymentMethod: this.payMethod,
      products: this.cart.map(x => ({ productId: x.productId, qty: x.qty }))
    };

    this.checkoutService.checkout(req).subscribe({
      next: (resp) => {
        alert(`Naplata uspešna. Račun #${resp.invoiceId} | Ukupno: ${resp.total}`);
        this.closePayment();
        this.reloadDay();
      },
      error: (err) => alert(err?.error?.message || 'Greška pri naplati.')
    });
  }

  prevDay() {
    this.shiftDate(-1);
  }

  nextDay() {
    this.shiftDate(1);
  }

  private shiftDate(deltaDays: number) {
    const d = new Date(this.date + 'T00:00:00');
    d.setDate(d.getDate() + deltaDays);
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    const next = `${yyyy}-${mm}-${dd}`;
    this.onDateChange(next);
  }

  private hhmmToMin(hhmm: string): number {
    const [h, m] = hhmm.split(':').map(Number);
    return h * 60 + m;
  }

  isEmployeeOff(emp: Employee): boolean {
    return emp.id != null && this.employeeOffMap.get(emp.id) === true;
  }

  isSlotInShift(emp: Employee, slotHHmm: string): boolean {
    if (emp.id == null) return false;
    if (this.isEmployeeOff(emp)) return false;

    const r = this.employeeRangeMap.get(emp.id);
    if (!r?.start || !r?.end) return true;

    const t = this.hhmmToMin(slotHHmm);
    const s = this.hhmmToMin(r.start);
    const e = this.hhmmToMin(r.end);

    return t >= s && t < e;
  }

  isSlotDisabled(emp: Employee, slotHHmm: string): boolean {
    return !this.isSlotInShift(emp, slotHHmm);
  }

  // ✅ samo range-evi (BOTH fix)
  private reloadEmployeeRanges(): Promise<void> {
    this.employeeOffMap.clear();
    this.employeeRangeMap.clear();

    const salonStart = this.hours?.firstShiftStart ?? '08:00';
    const salonEnd = this.hours?.secondShiftEnd ?? '20:00';

    const checks = (this.employees ?? []).map(e => {
      const id = e.id!;
      return new Promise<void>((resolve) => {
        this.reservationApi.getEmployeeRange(id, this.date).subscribe({
          next: (range: any) => {
            const salonStart = this.hours?.firstShiftStart ?? '08:00';
            const salonEnd   = this.hours?.secondShiftEnd ?? '20:00';

            const shift = String(range?.shift ?? range?.type ?? '').toUpperCase();

            // uzmi šta backend šalje, ali ako nema -> fallback
            let start = (range?.start ?? '').toString();
            let end   = (range?.end ?? '').toString();

            const missing = !start || !end;
            const isBoth  = shift === 'BOTH';

            // OFF = ne radi
            if (shift === 'OFF') {
              this.employeeOffMap.set(id, true);
              this.employeeRangeMap.delete(id);
              resolve();
              return;
            }

            // BOTH ili missing => ceo salon raspon
            if (isBoth || missing) {
              start = salonStart;
              end = salonEnd;
            }

            // ✅ ovde su start/end SIGURNO string
            this.employeeRangeMap.set(id, { start, end });
            this.employeeOffMap.set(id, false);
            resolve();
          },
        });
      });
    });

    return Promise.all(checks).then(() => void 0);
  }

  refreshShiftsOnly() {
    // samo smene/range, bez ponovnog učitavanja svega
    this.loading = true;
    this.reloadEmployeeRanges().then(() => {
      this.blocks = this.computeBlocks(); // da se layout uskladi ako treba
      this.loading = false;
    });
  }

  @HostListener('window:focus')
  onWindowFocus() {
    // kad se vratiš sa ShiftCalendar na tab gde je ReservationBoard
    if (this.employees?.length) {
      this.refreshShiftsOnly();
    }
  }


}
