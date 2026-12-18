import {Component, OnInit, OnDestroy, HostListener, ChangeDetectionStrategy, ChangeDetectorRef} from '@angular/core';
import { ReservationApiService, BookingRequest, UpdateRequest } from '../../../services/reservation.service';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { EmployeeService } from '../../../services/employee.service';
import { ServicesApiService } from '../../../services/service.service';
import { ClientsService } from '../../../services/client.service';
import { AdminShiftService, EmployeeShiftInfoDto } from '../../../services/admin-shift.service';

import { ReservationDto } from '../../../models/reservation.model';
import { SalonHoursDto } from '../../../models/salon-hours.model';
import { Employee, EmployeeRole } from '../../../models/employee.model';
import { SalonService } from '../../../models/service.model';
import { Client, Gender } from '../../../models/client.model';
import { genderLabel } from '../../../shared/label-maps';

import { ProductService } from '../../../services/product.service';
import { CheckoutService, CheckoutRequest } from '../../../services/checkout.service';
import { Product } from '../../../models/product.model';
import { forkJoin } from 'rxjs';

type Block = {
  reservation: ReservationDto;
  employeeId: string;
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

  /* ===== BASIC STATE ===== */
  loading = false;
  date = this.today();
  hours?: SalonHoursDto;
  editStatus: any = 'SCHEDULED';

  slotMinutes = 15;
  rowHeightPx = 22; // 15min = 22px (po CSS-u)

  readonly defaultBoardStart = '07:00';
  readonly defaultBoardEnd = '20:00';

  boardStart = '07:00';
  boardEnd = '20:00';
  salonOpenTime: string | null = null;
  salonCloseTime: string | null = null;

  slots: string[] = [];

  employees: Employee[] = [];
  reservations: ReservationDto[] = [];
  blocks: Block[] = [];

  employeeShiftInfoMap = new Map<string, EmployeeShiftInfoDto>();

  employeeRangeMap = new Map<string, { start: string; end: string }>(); // "HH:mm"
  employeeOffMap = new Map<string, boolean>();

  services: SalonService[] = [];
  clients: Client[] = [];
  currentReservation?: ReservationDto;

  /* ===== MODAL STATE ===== */
  formOpen = false;
  editId?: string;

  employeeId?: string;
  clientId?: string;
  serviceId?: string;

  startIso = '';
  endIso = '';
  durationMin = 15;
  note = '';

  clientMode: 'EXISTING' | 'NEW' = 'EXISTING';
  newClient: Partial<Client> = {
    firstName: '',
    lastName: '',
    phoneNumber: '',
    gender: undefined
  };

  genders = Object.values(Gender);
  genderLabel = genderLabel;

  /* ===== INLINE VALIDATION ===== */
  formError = '';
  newClientErrors: Record<string, string> = {};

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
  productPickId?: string;

  cart: { productId: string; name: string; unitPrice: number; qty: number; stock: number }[] = [];

  payMethod: 'CASH' | 'CARD' = 'CASH';

  /* ===== NOW LINE ===== */
  nowLineTopPx: number | null = null;
  private nowTimer?: any;

  /* ===== DRAG & DROP ===== */
  draggingId?: string;

  /* ===== RESIZE STATE ===== */
  resizingId?: string;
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
    private checkoutService: CheckoutService,
    private adminShiftService: AdminShiftService,
    private cdr: ChangeDetectorRef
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

  private normalizeHHmm(t: string | null | undefined): string | null {
    if (!t) return null;
    return t.substring(0, 5);
  }

  private salonStart(): string | null {
    if (!this.hours?.open) return null;
    return this.salonOpenTime
      ?? this.normalizeHHmm(this.hours.firstShiftStart)
      ?? this.normalizeHHmm(this.hours.secondShiftStart)
      ?? this.defaultBoardStart;
  }

  private salonEnd(): string | null {
    if (!this.hours?.open) return null;
    return this.salonCloseTime
      ?? this.normalizeHHmm(this.hours.secondShiftEnd)
      ?? this.normalizeHHmm(this.hours.firstShiftEnd)
      ?? this.defaultBoardEnd;
  }

  private recomputeBoardSlots(): void {
    if (!this.hours?.open) {
      this.boardStart = this.defaultBoardStart;
      this.boardEnd = this.defaultBoardEnd;
      this.slots = [];
      return;
    }

    let minM = this.timeToMin(this.defaultBoardStart); // 07:00
    let maxM = this.timeToMin(this.defaultBoardEnd);   // 20:00

    const considerStart = (hhmm: string | null | undefined) => {
      const n = this.normalizeHHmm(hhmm);
      if (!n) return;
      const m = this.timeToMin(n);
      if (m < minM) minM = Math.floor(m / 60) * 60;
    };
    const considerEnd = (hhmm: string | null | undefined) => {
      const n = this.normalizeHHmm(hhmm);
      if (!n) return;
      const m = this.timeToMin(n);
      if (m > maxM) maxM = Math.min(24 * 60, Math.ceil(m / 60) * 60);
    };

    considerStart(this.salonOpenTime);
    considerEnd(this.salonCloseTime);

    for (const r of this._pendingRanges.values()) {
      considerStart(r.start);
      considerEnd(r.end);
    }

    for (const res of this.reservations) {
      if (res.status === 'CANCELLED') continue;
      considerStart(res.startTime?.substring(11, 16));
      considerEnd(res.endTime?.substring(11, 16));
    }

    this.boardStart = this.minToHHmm(minM);
    this.boardEnd = this.minToHHmm(maxM);
    this.slots = this.buildSlots(this.boardStart, this.boardEnd, this.slotMinutes);
  }

  /* ========================= LOAD ========================= */

  loadAll() {
    this.loading = true;
    this.reservations = [];
    this.blocks = [];

    this.adminShiftService.getDayView(this.date).subscribe({
      next: (dayView) => {
        this.salonOpenTime = this.normalizeHHmm(dayView.salonOpenTime)
          ?? this.normalizeHHmm(dayView.firstShiftStart)
          ?? this.normalizeHHmm(dayView.secondShiftStart);
        this.salonCloseTime = this.normalizeHHmm(dayView.salonCloseTime)
          ?? this.normalizeHHmm(dayView.secondShiftEnd)
          ?? this.normalizeHHmm(dayView.firstShiftEnd);

        // Build SalonHoursDto from day view
        this.hours = {
          open: dayView.salonOpen,
          firstShiftStart:  this.normalizeHHmm(dayView.firstShiftStart),
          firstShiftEnd:    this.normalizeHHmm(dayView.firstShiftEnd),
          secondShiftStart: this.normalizeHHmm(dayView.secondShiftStart),
          secondShiftEnd:   this.normalizeHHmm(dayView.secondShiftEnd),
          override: dayView.overridden,
          date: this.date
        };

        // Build employee shift info & exact working ranges from flexible shift DTO
        this.employeeShiftInfoMap.clear();
        this.employeeOffMap.clear();
        this.employeeRangeMap.clear();
        this._pendingRanges.clear();

        for (const es of dayView.employeeShifts ?? []) {
          this.employeeShiftInfoMap.set(es.employeeId, es);
          if (es.shiftType === 'NOT_WORKING') continue;

          let start = this.normalizeHHmm(es.startTime);
          let end = this.normalizeHHmm(es.endTime);

          if (!start || !end) {
            if (es.shiftType === 'FIRST_SHIFT') {
              start = this.normalizeHHmm(dayView.firstShiftStart) ?? '08:00';
              end   = this.normalizeHHmm(dayView.firstShiftEnd)   ?? '14:00';
            } else if (es.shiftType === 'SECOND_SHIFT') {
              start = this.normalizeHHmm(dayView.secondShiftStart) ?? '14:00';
              end   = this.normalizeHHmm(dayView.secondShiftEnd)   ?? '20:00';
            } else {
              start = this.salonOpenTime  ?? '08:00';
              end   = this.salonCloseTime ?? '20:00';
            }
          }
          this._pendingRanges.set(es.employeeId, { start, end });
        }

        this.recomputeBoardSlots();

        this.loadDeps((dayView.employeeShifts ?? [])
          .filter(e => e.shiftType !== 'NOT_WORKING')
          .map(e => e.employeeId));

        this.updateNowLine();
      },
      error: () => {
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  private _pendingRanges = new Map<string, { start: string; end: string }>();

  private loadDeps(workingEmpIds: string[]) {
    forkJoin({
      emps: this.employeeService.getAll(),
      svcs: this.servicesApi.getAll(),
      cls: this.clientService.getAll(),
      res: this.reservationApi.getDay(this.date)
    }).subscribe({
      next: ({ emps, svcs, cls, res }) => {
        const workingSet = new Set(workingEmpIds);
        this.employees = (emps ?? []).filter(e => workingSet.has(String(e.id)) && e.role !== EmployeeRole.ADMINISTRATOR);

        // Apply ranges to the map that the grid uses
        this.employeeRangeMap.clear();
        this.employeeOffMap.clear();
        for (const emp of this.employees) {
          const range = this._pendingRanges.get(String(emp.id));
          if (range && emp.id != null) {
            this.employeeRangeMap.set(emp.id, range);
            this.employeeOffMap.set(emp.id, false);
          }
        }

        this.services = svcs ?? [];
        this.clients = cls ?? [];
        this.reservations = res ?? [];
        this.recomputeBoardSlots();
        this.blocks = this.computeBlocks();
        this.loading = false;
        this.cdr.markForCheck();
        setTimeout(() => this.updateNowLine(), 0);
      },
      error: () => {
        this.loading = false;
        this.cdr.markForCheck();
      }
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
    this.newClient = { firstName: '', lastName: '', phoneNumber: '', gender: undefined };
    this.formError = '';
    this.newClientErrors = {};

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
    this.durationMin = Math.max(15, r.totalDurationMinutes ?? this.diffMinutes(r.startTime, r.endTime));

    this.note = r.note ?? '';
    this.clientMode = 'EXISTING';
    this.currentReservation = b.reservation;
    this.editStatus = b.reservation.status ?? 'SCHEDULED';
    this.formError = '';
    this.newClientErrors = {};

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
    this.formError = '';
    this.newClientErrors = {};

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
      this.newClient = { firstName: '', lastName: '', phoneNumber: '', gender: undefined };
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
        const text = `${c.firstName} ${c.lastName} ${c.phoneNumber ?? ''}`.toLowerCase();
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
    this.clientQuery = `${c.firstName} ${c.lastName} (${c.phoneNumber ?? ''})`;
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
    return `${c.firstName} ${c.lastName} (${c.phoneNumber ?? ''})`;
  }

  /* ========================= ✅ SERVICE SEARCH (single) ========================= */

  onServiceQueryChange() {
    const q = (this.serviceQuery || '').trim().toLowerCase();

    this.filteredServices = (this.services ?? [])
      .filter(s => {
        if (!q) return true;
        const text = `${s.name} ${s.baseDurationMinutes} ${s.price}`.toLowerCase();
        return text.includes(q);
      })
      .slice(0, 10);

    this.showServiceDropdown = true;
  }

  onServiceFocus() {
    this.showServiceDropdown = true;
    this.onServiceQueryChange();
  }

  onServiceBlur() {
    setTimeout(() => {
      this.showServiceDropdown = false;
      this.cdr.markForCheck();
    }, 120);
  }

  pickService(s: SalonService) {
    this.serviceId = s.id;

    // label u inputu
    this.serviceQuery = `${s.name} (${s.baseDurationMinutes} min)`;

    // isto ponašanje kao stari select
    const dur = this.snapToStep(s.baseDurationMinutes ?? 15, 15);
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
    return `${s.name} (${s.baseDurationMinutes} min)`;
  }

  /* ========================= SERVICE / DURATION ========================= */

  onServiceChange(value: string) {
    const id = value;
    this.serviceId = id ? id : undefined;

    const svc = this.services.find(s => s.id === this.serviceId);
    const dur = this.snapToStep(svc?.baseDurationMinutes ?? 15, 15);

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

  onNewClientPhoneInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    input.value = input.value.replace(/[^0-9+]/g, '');
    this.newClient.phoneNumber = input.value;
  }

  private capitalizeWord(value: string): string {
    if (!value) return value;
    return value.replace(/(^|[\s-])(\S)/g, (_, sep, ch) => sep + ch.toUpperCase());
  }

  save() {
    this.formError = '';
    this.newClientErrors = {};

    if (!this.serviceId) {
      this.formError = 'Izaberi uslugu.';
      this.cdr.markForCheck();
      return;
    }

    if (!this.employeeId || !this.startIso) {
      this.formError = 'Nedostaju podaci (zaposleni ili vreme).';
      this.cdr.markForCheck();
      return;
    }

    const doSave = (finalClientId: string) => {
      if (this.editId) {
        const updateReq: UpdateRequest = {
          clientId: finalClientId,
          employeeId: this.employeeId!,
          serviceId: this.serviceId!,
          startTime: this.startIso,
          durationMinutes: this.durationMin,
          note: this.note?.trim() || undefined
        };

        this.reservationApi.update(this.editId, updateReq).subscribe({
          next: () => this.reloadDay(),
          error: (err) => {
            this.formError = err?.error?.message ?? 'Greška pri čuvanju termina';
            this.cdr.markForCheck();
          }
        });
      } else {
        const bookingReq: BookingRequest = {
          clientId: finalClientId,
          employeeId: this.employeeId!,
          serviceId: this.serviceId!,
          startTime: this.startIso,
          note: this.note?.trim() || undefined
        };

        this.reservationApi.create(bookingReq).subscribe({
          next: (created) => {
            const baseDur = created?.baseDurationMinutes ?? this.durationMin;
            const delta = this.durationMin - baseDur;
            if (created?.id && delta !== 0) {
              this.reservationApi.adjustDuration(created.id, delta).subscribe({
                next: () => this.reloadDay(),
                error: () => this.reloadDay()
              });
            } else {
              this.reloadDay();
            }
          },
          error: (err) => {
            this.formError = err?.error?.message ?? 'Greška pri čuvanju termina';
            this.cdr.markForCheck();
          }
        });
      }
    };

    if (this.clientMode === 'EXISTING') {
      if (!this.clientId) {
        this.formError = 'Izaberi klijenta.';
        this.cdr.markForCheck();
        return;
      }
      doSave(this.clientId);
      return;
    }

    // NEW client — validate fields
    const firstName = this.capitalizeWord((this.newClient.firstName || '').trim());
    const lastName = this.capitalizeWord((this.newClient.lastName || '').trim());
    const phone = (this.newClient.phoneNumber || '').trim();
    const gender = this.newClient.gender;

    let hasError = false;
    if (!firstName || firstName.length < 2) { this.newClientErrors['firstName'] = 'Ime je obavezno (min 2).'; hasError = true; }
    if (!lastName || lastName.length < 2) { this.newClientErrors['lastName'] = 'Prezime je obavezno (min 2).'; hasError = true; }
    if (!phone) { this.newClientErrors['phoneNumber'] = 'Telefon je obavezan.'; hasError = true; }
    else if (!/^\+?[0-9]{6,15}$/.test(phone)) { this.newClientErrors['phoneNumber'] = 'Format: +381xx..., 06x..., 011...'; hasError = true; }
    if (!gender) { this.newClientErrors['gender'] = 'Izaberi pol.'; hasError = true; }

    if (hasError) {
      this.cdr.markForCheck();
      return;
    }

    this.newClient.firstName = firstName;
    this.newClient.lastName = lastName;

    this.clientService.create({ firstName, lastName, phoneNumber: phone, gender: gender! }).subscribe({
      next: (created: any) => {
        const id = created?.id;
        if (!id) {
          this.formError = 'Klijent kreiran, ali nema id.';
          this.cdr.markForCheck();
          return;
        }
        this.clientMode = 'EXISTING';
        this.clientId = id;

        // ✅ set label
        this.clientQuery = this.selectedClientLabel();

        doSave(id);
      },
      error: (err) => {
        this.formError = err?.error?.message ?? 'Greška pri kreiranju klijenta';
        this.cdr.markForCheck();
      }
    });
  }

  remove() {
    if (!this.editId) return;
    if (!confirm('Obrisati termin?')) return;

    this.reservationApi.cancel(this.editId).subscribe({
      next: () => this.reloadDay(),
      error: (err) => alert(err?.error?.message ?? 'Greška pri brisanju')
    });
  }

  private reloadDay() {
    this.closeForm();
    this.reservationApi.getDay(this.date).subscribe({
      next: (res) => {
        this.reservations = res ?? [];
        this.recomputeBoardSlots();
        this.blocks = this.computeBlocks();
        this.cdr.markForCheck();
        setTimeout(() => this.updateNowLine(), 0);
      }
    });
  }

  /* ========================= DRAG & DROP ========================= */

  onDragStart(b: Block, ev: DragEvent) {
    if (this.resizingId) return;

    ev.dataTransfer?.setData('text/plain', String(b.reservation.id));
    if (ev.dataTransfer) ev.dataTransfer.effectAllowed = 'move';

    // Delay hiding so the browser captures the drag ghost image first
    setTimeout(() => {
      this.draggingId = b.reservation.id;
      this.cdr.markForCheck();
    });
  }

  onDragEnd() {
    this.draggingId = undefined;
    this.cdr.markForCheck();
  }

  allowDrop(ev: DragEvent) {
    ev.preventDefault();
    if (ev.dataTransfer) ev.dataTransfer.dropEffect = 'move';
  }

  onDropToSlot(emp: Employee, slotHHmm: string, ev: DragEvent) {
    ev.preventDefault();

    const id = ev.dataTransfer?.getData('text/plain');
    if (!id) return;

    const r = this.reservations.find(x => x.id === id);
    if (!r) return;

    const newStart = `${this.date}T${slotHHmm}:00`;

    this.reservationApi.reassign(id, emp.id!, newStart).subscribe({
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
    this.cdr.markForCheck();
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

    const origDur = this.diffMinutes(this.resizeOrigStartIso, this.resizeOrigEndIso);
    const newDur = this.diffMinutes(r.startTime, newEnd);
    const minutesDelta = newDur - origDur;

    this.reservationApi.adjustDuration(id, minutesDelta).subscribe({
      next: () => {
        this.resizingId = undefined;
        this.reloadDay();
      },
      error: (err) => {
        blk.reservation.endTime = this.resizeOrigEndIso;
        blk.rowSpan = this.resizeOrigRowSpan;
        this.resizingId = undefined;
        this.cdr.markForCheck();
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

  getEmployeeShiftInfo(emp: Employee): EmployeeShiftInfoDto | undefined {
    if (!emp.id) return undefined;
    return this.employeeShiftInfoMap.get(String(emp.id));
  }

  getEmployeeShiftLabel(emp: Employee): string {
    const info = this.getEmployeeShiftInfo(emp);
    const range = emp.id ? this.employeeRangeMap.get(emp.id) : undefined;
    const timeStr = range ? `${range.start}–${range.end}` : '';
    if (!info) return timeStr;
    if (info.customTime) {
      return timeStr ? `Prilagođeno · ${timeStr}` : (info.shiftName || 'Prilagođeno');
    }
    if (info.shiftName && timeStr) {
      return `${info.shiftName} · ${timeStr}`;
    }
    return info.shiftName || timeStr;
  }

  getEmployeeShiftColor(emp: Employee): string {
    return this.getEmployeeShiftInfo(emp)?.shiftColor || '#3b82f6';
  }

  private computeBlocks(): Block[] {
    if (this.slots.length === 0) return [];

    const empIndex = new Map<string, number>();
    this.employees.forEach((e, i) => empIndex.set(e.id!, i));

    const boardStartM = this.timeToMin(this.boardStart);

    // Group active reservations by employee
    const byEmp = new Map<string, ReservationDto[]>();
    for (const r of this.reservations) {
      if (r.status === 'CANCELLED') continue;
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
        const startM = this.timeToMin(startHHmm);
        const row = Math.floor((startM - boardStartM) / this.slotMinutes);
        if (row < 0 || row >= this.slots.length) continue;

        const rawSpan = Math.max(1, Math.round(this.diffMinutes(r.startTime, r.endTime) / this.slotMinutes));
        const span = Math.min(rawSpan, this.slots.length - row);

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

    const gapPx = 2; // Reduced gap to avoid clicking the empty slots beneath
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
    this.nowLineTopPx = null;

    if (!this.hours?.open || this.date !== this.today() || this.slots.length === 0) return;

    const nowM = this.getNowMinutesInTZ('Europe/Belgrade');
    const startM = this.timeToMin(this.boardStart);
    const endM = this.timeToMin(this.boardEnd);

    if (nowM >= startM && nowM <= endM) {
      const minutesFromStart = nowM - startM;
      const pxPerMinute = this.rowHeightPx / this.slotMinutes;
      this.nowLineTopPx = minutesFromStart * pxPerMinute;
    }
    this.cdr.markForCheck();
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

  get isPastDate(): boolean {
    return this.date < this.today();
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
    const en = this.boardEnd || this.salonEnd();

    if (!en) return endIso;

    const maxEnd = `${this.date}T${en}:00`;

    if (new Date(endIso).getTime() <= new Date(startIso).getTime()) {
      return this.addMinutes(startIso, 15);
    }

    if (new Date(endIso).getTime() > new Date(maxEnd).getTime()) {
      return maxEnd;
    }

    return endIso;
  }

  /* ========================= UI LABELS / ACTIONS ========================= */

  getSelectedEmployeeName(): string {
    if (!this.employeeId) return '';
    const emp = this.employees.find(e => e.id === this.employeeId);
    return emp ? `${emp.firstName} ${emp.lastName}` : '';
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

    // If already PENDING_PAYMENT (e.g. payment modal was closed earlier), reopen checkout directly
    if (this.currentReservation?.status === 'PENDING_PAYMENT') {
      const target = this.currentReservation;
      this.closeForm();
      this.openPaymentModal(target);
      this.cdr.markForCheck();
      return;
    }

    this.reservationApi.complete(this.editId).subscribe({
      next: (updated) => {
        this.closeForm();
        this.openPaymentModal(updated);
        this.cdr.markForCheck();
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
      next: (ps) => {
        this.allProducts = ps ?? [];
        this.cdr.markForCheck();
      },
      error: () => {
        this.allProducts = [];
        this.cdr.markForCheck();
      }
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

    if (p.stockQuantity <= 0) {
      alert('Proizvod nije na stanju.');
      return;
    }

    this.cart.push({
      productId: p.id!,
      name: p.name,
      unitPrice: p.price,
      qty: 1,
      stock: p.stockQuantity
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
    return Number(this.paymentReservation?.servicePriceAtBooking ?? 0);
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
      appointmentId: this.paymentReservation.id,
      paymentMethod: this.payMethod === 'CARD' ? 'CREDIT_CARD' : 'CASH',
      products: this.cart.map(x => ({ productId: x.productId, quantity: x.qty }))
    };

    this.checkoutService.checkout(req).subscribe({
      next: (resp) => {
        alert(`Naplata uspešna. Račun #${resp.invoiceNumber} | Ukupno: ${resp.totalAmount}`);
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

  // ✅ samo range-evi (BOTH fix) — legacy, kept for compatibility
  private reloadEmployeeRanges(): Promise<void> {
    return Promise.resolve();
  }


  refreshShiftsOnly() {
    this.loadAll();
  }

  @HostListener('window:focus')
  onWindowFocus() {
    if (this.employees?.length) {
      this.loadAll();
    }
  }


}
