import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { forkJoin } from 'rxjs';
import { EmployeeService } from '../../../services/employee.service';
import { Employee, EmployeeRole } from '../../../models/employee.model';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { SalonWorkingHours, SalonSpecialDay } from '../../../models/salon-hours.model';
import { ShiftOverridesApiService } from '../../../services/shift-overrides.service';
import { ShiftOverrideDto, ShiftType } from '../../../models/shift-override.model';
import { ShiftsApiService } from '../../../services/shifts.service';
import { DayOfWeek, ShiftAssignmentDto } from '../../../models/shift.model';
import { SalonSettingsService, ShiftCapacityConfig } from '../../../services/salon-settings.service';
import { ReservationApiService } from '../../../services/reservation.service';
import { AppointmentResponse } from '../../../models/reservation.model';

type Cell = {
  date: Date;
  inMonth: boolean;
  iso: string;
};

type DayStatus = 'BOTH' | 'FIRST_ONLY' | 'SECOND_ONLY' | 'NOT_WORKING';

type DayOverview = {
  status: DayStatus;
  workers: Record<string, ShiftType>; // employeeId -> shift
  shift1Count: number;
  shift2Count: number;
  hasSpecialDay: boolean;
  specialDayId?: string;
};

@Component({
  selector: 'app-salon-monthly-overview',
  templateUrl: './salon-monthly-overview.html',
  styleUrls: ['./salon-monthly-overview.css'],
  standalone: false
})
export class SalonMonthlyOverview implements OnInit {

  view = new Date();
  weeks: Cell[][] = [];
  employees: Employee[] = [];

  loading = false;
  saving = false;

  /* weekly defaults */
  weeklyHours: Record<string, SalonWorkingHours> = {};
  weeklyShifts: Record<string, Record<string, ShiftType>> = {}; // empId -> dow -> shift

  /* per-date data */
  dayData: Record<string, DayOverview> = {};

  /* date-specific overrides from backend */
  specialDays: Record<string, SalonSpecialDay> = {};

  /* per-employee overrides for the month */
  employeeOverrides: Record<string, Record<string, ShiftOverrideDto>> = {}; // empId -> iso -> override

  /* capacity config */
  capacity: ShiftCapacityConfig = { maxWorkersShift1: 3, maxWorkersShift2: 3 };

  /* modal state */
  modalOpen = false;
  modalDateIso = '';
  modalDayStatus: DayStatus = 'BOTH';
  modalWorkers: Record<string, ShiftType> = {};
  modalConflicts: Record<string, AppointmentResponse[]> = {}; // empId -> conflicting appointments

  private static DOW_MAP: string[] = ['SUNDAY','MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY'];

  shiftOptions: { value: ShiftType; label: string }[] = [
    { value: 'FIRST_SHIFT', label: 'Prva smena' },
    { value: 'SECOND_SHIFT', label: 'Druga smena' },
    { value: 'BOTH_SHIFT', label: 'Obe smene' },
    { value: 'NOT_WORKING', label: 'Ne radi' },
  ];

  dayStatusOptions: { value: DayStatus; label: string }[] = [
    { value: 'BOTH', label: 'Obe smene' },
    { value: 'FIRST_ONLY', label: 'Samo prva smena' },
    { value: 'SECOND_ONLY', label: 'Samo druga smena' },
    { value: 'NOT_WORKING', label: 'Ne radi (zatvoreno)' },
  ];

  constructor(
    private employeeService: EmployeeService,
    private salonHoursApi: SalonHoursApiService,
    private overridesApi: ShiftOverridesApiService,
    private shiftsApi: ShiftsApiService,
    private settingsService: SalonSettingsService,
    private reservationApi: ReservationApiService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.capacity = this.settingsService.getCapacity();
    this.loadAll();
  }

  /* ===== NAVIGATION ===== */

  prevMonth(): void {
    this.view = new Date(this.view.getFullYear(), this.view.getMonth() - 1, 1);
    this.loadAll();
  }

  nextMonth(): void {
    this.view = new Date(this.view.getFullYear(), this.view.getMonth() + 1, 1);
    this.loadAll();
  }

  monthLabel(): string {
    return this.view.toLocaleDateString('sr-RS', { month: 'long', year: 'numeric' });
  }

  /* ===== LOAD ALL DATA ===== */

  loadAll(): void {
    this.loading = true;
    this.buildCalendar();

    forkJoin([
      this.salonHoursApi.getAll(),
      this.salonHoursApi.getSpecialDays(),
      this.employeeService.getAll()
    ]).subscribe({
      next: ([hours, specials, emps]) => {
        // Store weekly hours
        this.weeklyHours = {};
        (hours ?? []).forEach(h => this.weeklyHours[h.dayOfWeek] = h);

        // Store special days
        this.specialDays = {};
        (specials ?? []).forEach(s => this.specialDays[s.date] = s);

        // Filter to hairdressers
        this.employees = (emps ?? []).filter(e =>
          e.role === EmployeeRole.HAIRDRESSER || e.role === EmployeeRole.ASSISTANT_HAIRDRESSER
        );

        // Load weekly shift assignments for all employees
        this.loadWeeklyShifts().then(() => {
          this.loadMonthOverrides().then(() => {
            this.computeAllDays();
            this.loading = false;
            this.cdr.markForCheck();
          });
        });
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  private loadWeeklyShifts(): Promise<void> {
    this.weeklyShifts = {};

    const calls = this.employees
      .filter(e => !!e.id)
      .map(e => this.shiftsApi.getForEmployee(e.id!));

    if (calls.length === 0) return Promise.resolve();

    return new Promise(resolve => {
      forkJoin(calls).subscribe({
        next: (results) => {
          results.forEach((list, idx) => {
            const emp = this.employees.filter(e => !!e.id)[idx];
            if (!emp?.id) return;
            this.weeklyShifts[emp.id] = {};
            (list ?? []).forEach(sa => {
              this.weeklyShifts[emp.id!][sa.dayOfWeek] = sa.shiftType;
            });
          });
          resolve();
        },
        error: () => resolve()
      });
    });
  }

  private loadMonthOverrides(): Promise<void> {
    this.employeeOverrides = {};
    const { from, to } = this.monthRange();

    const calls = this.employees
      .filter(e => !!e.id)
      .map(e => this.overridesApi.list(e.id!, from, to));

    if (calls.length === 0) return Promise.resolve();

    return new Promise(resolve => {
      forkJoin(calls).subscribe({
        next: (results) => {
          results.forEach((list, idx) => {
            const emp = this.employees.filter(e => !!e.id)[idx];
            if (!emp?.id) return;
            this.employeeOverrides[emp.id] = {};
            (list ?? []).forEach(o => {
              this.employeeOverrides[emp.id!][o.date] = o;
            });
          });
          resolve();
        },
        error: () => resolve()
      });
    });
  }

  /* ===== COMPUTE DAY DATA ===== */

  private computeAllDays(): void {
    this.dayData = {};

    for (const week of this.weeks) {
      for (const cell of week) {
        if (!cell.inMonth) continue;
        this.dayData[cell.iso] = this.computeDay(cell.iso);
      }
    }
  }

  private computeDay(iso: string): DayOverview {
    const dow = this.isoDow(iso);
    const weeklyH = this.weeklyHours[dow];
    const special = this.specialDays[iso];

    // Determine salon status
    let status: DayStatus = 'BOTH';
    if (special) {
      if (!special.open) {
        status = 'NOT_WORKING';
      } else if (special.firstShiftStart && !special.secondShiftStart) {
        status = 'FIRST_ONLY';
      } else if (!special.firstShiftStart && special.secondShiftStart) {
        status = 'SECOND_ONLY';
      } else {
        status = 'BOTH';
      }
    } else if (weeklyH) {
      if (!weeklyH.open) {
        status = 'NOT_WORKING';
      }
    }

    // Compute worker shifts
    const workers: Record<string, ShiftType> = {};
    let shift1Count = 0;
    let shift2Count = 0;

    for (const emp of this.employees) {
      if (!emp.id) continue;

      // Check override first, then weekly template
      const override = this.employeeOverrides[emp.id]?.[iso];
      const weeklyShift = this.weeklyShifts[emp.id]?.[dow] ?? 'NOT_WORKING';
      const effectiveShift: ShiftType = override ? override.shiftType : (weeklyShift as ShiftType);

      workers[emp.id] = effectiveShift;

      if (effectiveShift === 'FIRST_SHIFT' || effectiveShift === 'BOTH_SHIFT') shift1Count++;
      if (effectiveShift === 'SECOND_SHIFT' || effectiveShift === 'BOTH_SHIFT') shift2Count++;
    }

    return {
      status,
      workers,
      shift1Count,
      shift2Count,
      hasSpecialDay: !!special,
      specialDayId: special?.id
    };
  }

  /* ===== CALENDAR BUILD ===== */

  private buildCalendar(): void {
    const year = this.view.getFullYear();
    const month = this.view.getMonth();
    const first = new Date(year, month, 1);
    const start = this.startOfWeekMonday(first);

    const weeks: Cell[][] = [];
    let cur = new Date(start);

    for (let w = 0; w < 6; w++) {
      const row: Cell[] = [];
      for (let d = 0; d < 7; d++) {
        row.push({
          date: new Date(cur),
          inMonth: cur.getMonth() === month,
          iso: this.toIsoDate(cur)
        });
        cur.setDate(cur.getDate() + 1);
      }
      weeks.push(row);
    }

    this.weeks = weeks;
  }

  /* ===== CELL DISPLAY HELPERS ===== */

  getDayData(iso: string): DayOverview | null {
    return this.dayData[iso] ?? null;
  }

  dayNumber(iso: string): string {
    return String(Number(iso.slice(8, 10)));
  }

  isClosedDay(iso: string): boolean {
    const d = this.dayData[iso];
    return d?.status === 'NOT_WORKING';
  }

  isOverriddenDay(iso: string): boolean {
    return this.dayData[iso]?.hasSpecialDay === true ||
      this.employees.some(e => e.id && this.employeeOverrides[e.id]?.[iso]);
  }

  getStatusLabel(status: DayStatus): string {
    switch (status) {
      case 'BOTH': return 'Obe smene';
      case 'FIRST_ONLY': return 'Samo 1.';
      case 'SECOND_ONLY': return 'Samo 2.';
      case 'NOT_WORKING': return 'Zatvoreno';
    }
  }

  getShift1Class(iso: string): string {
    const d = this.dayData[iso];
    if (!d) return '';
    if (d.shift1Count > this.capacity.maxWorkersShift1) return 'cap-over';
    if (d.shift1Count < this.capacity.maxWorkersShift1) return 'cap-under';
    return 'cap-ok';
  }

  getShift2Class(iso: string): string {
    const d = this.dayData[iso];
    if (!d) return '';
    if (d.shift2Count > this.capacity.maxWorkersShift2) return 'cap-over';
    if (d.shift2Count < this.capacity.maxWorkersShift2) return 'cap-under';
    return 'cap-ok';
  }

  getWorkersForCell(iso: string): { name: string; shift: string }[] {
    const d = this.dayData[iso];
    if (!d) return [];
    return this.employees
      .filter(e => e.id && d.workers[e.id] && d.workers[e.id] !== 'NOT_WORKING')
      .map(e => ({
        name: e.firstName,
        shift: d.workers[e.id!] === 'FIRST_SHIFT' ? 'S1'
          : d.workers[e.id!] === 'SECOND_SHIFT' ? 'S2'
          : 'S1+S2'
      }));
  }

  /* ===== MODAL: OPEN DAY DETAIL ===== */

  openDay(cell: Cell): void {
    if (!cell.inMonth) return;

    this.modalDateIso = cell.iso;
    const d = this.dayData[cell.iso];

    this.modalDayStatus = d?.status ?? 'BOTH';
    this.modalWorkers = {};
    this.modalConflicts = {};

    for (const emp of this.employees) {
      if (!emp.id) continue;
      this.modalWorkers[emp.id] = d?.workers[emp.id] ?? 'NOT_WORKING';
    }

    this.modalOpen = true;
    this.cdr.markForCheck();
  }

  closeModal(): void {
    this.modalOpen = false;
    this.modalDateIso = '';
    this.modalConflicts = {};
  }

  onModalStatusChange(): void {
    // When day status changes, adjust workers accordingly
    if (this.modalDayStatus === 'NOT_WORKING') {
      for (const emp of this.employees) {
        if (!emp.id) continue;
        this.modalWorkers[emp.id] = 'NOT_WORKING';
      }
    }
  }

  onModalWorkerChange(empId: string, newShift: ShiftType): void {
    const oldShift = this.modalWorkers[empId];
    this.modalWorkers[empId] = newShift;

    // Check for conflicts if removing from a shift
    if (this.isRemovingFromShift(oldShift, newShift)) {
      this.checkConflicts(empId);
    } else {
      delete this.modalConflicts[empId];
    }
  }

  private isRemovingFromShift(old: ShiftType, newS: ShiftType): boolean {
    if (old === 'NOT_WORKING') return false;
    if (newS === 'NOT_WORKING') return true;
    if (old === 'BOTH_SHIFT' && (newS === 'FIRST_SHIFT' || newS === 'SECOND_SHIFT')) return true;
    if (old === 'FIRST_SHIFT' && newS === 'SECOND_SHIFT') return true;
    if (old === 'SECOND_SHIFT' && newS === 'FIRST_SHIFT') return true;
    return false;
  }

  private checkConflicts(empId: string): void {
    this.reservationApi.getByEmployee(empId, this.modalDateIso).subscribe({
      next: (appts) => {
        const active = (appts ?? []).filter(a =>
          a.status === 'SCHEDULED' || a.status === 'PENDING_PAYMENT'
        );
        if (active.length > 0) {
          this.modalConflicts[empId] = active;
        } else {
          delete this.modalConflicts[empId];
        }
        this.cdr.markForCheck();
      }
    });
  }

  getModalShift1Count(): number {
    return Object.values(this.modalWorkers).filter(s =>
      s === 'FIRST_SHIFT' || s === 'BOTH_SHIFT'
    ).length;
  }

  getModalShift2Count(): number {
    return Object.values(this.modalWorkers).filter(s =>
      s === 'SECOND_SHIFT' || s === 'BOTH_SHIFT'
    ).length;
  }

  getModalShift1Class(): string {
    const c = this.getModalShift1Count();
    if (c > this.capacity.maxWorkersShift1) return 'cap-over';
    if (c < this.capacity.maxWorkersShift1) return 'cap-under';
    return 'cap-ok';
  }

  getModalShift2Class(): string {
    const c = this.getModalShift2Count();
    if (c > this.capacity.maxWorkersShift2) return 'cap-over';
    if (c < this.capacity.maxWorkersShift2) return 'cap-under';
    return 'cap-ok';
  }

  hasConflicts(empId: string): boolean {
    return (this.modalConflicts[empId]?.length ?? 0) > 0;
  }

  hasAnyConflicts(): boolean {
    return Object.keys(this.modalConflicts).some(k => this.modalConflicts[k]?.length > 0);
  }

  /* ===== SAVE MODAL ===== */

  saveModal(): void {
    this.saving = true;

    const saveOps: Promise<void>[] = [];

    // 1) Save salon special day if day status changed
    const iso = this.modalDateIso;
    const dow = this.isoDow(iso);
    const weeklyH = this.weeklyHours[dow];

    // Determine shift times from weekly defaults or existing special day
    const existing = this.specialDays[iso];
    const fss = existing?.firstShiftStart ?? weeklyH?.firstShiftStart ?? '08:00';
    const fse = existing?.firstShiftEnd ?? weeklyH?.firstShiftEnd ?? '14:00';
    const sss = existing?.secondShiftStart ?? weeklyH?.secondShiftStart ?? '14:00';
    const sse = existing?.secondShiftEnd ?? weeklyH?.secondShiftEnd ?? '20:00';

    let specialDay: SalonSpecialDay;

    if (this.modalDayStatus === 'NOT_WORKING') {
      specialDay = {
        id: existing?.id, date: iso, open: false,
        firstShiftStart: null, firstShiftEnd: null,
        secondShiftStart: null, secondShiftEnd: null
      };
    } else if (this.modalDayStatus === 'FIRST_ONLY') {
      specialDay = {
        id: existing?.id, date: iso, open: true,
        firstShiftStart: fss, firstShiftEnd: fse,
        secondShiftStart: null, secondShiftEnd: null
      };
    } else if (this.modalDayStatus === 'SECOND_ONLY') {
      specialDay = {
        id: existing?.id, date: iso, open: true,
        firstShiftStart: null, firstShiftEnd: null,
        secondShiftStart: sss, secondShiftEnd: sse
      };
    } else {
      specialDay = {
        id: existing?.id, date: iso, open: true,
        firstShiftStart: fss, firstShiftEnd: fse,
        secondShiftStart: sss, secondShiftEnd: sse
      };
    }

    saveOps.push(new Promise<void>((resolve) => {
      this.salonHoursApi.saveSpecialDay(specialDay).subscribe({
        next: (saved) => {
          this.specialDays[iso] = saved;
          resolve();
        },
        error: () => resolve()
      });
    }));

    // 2) Save per-employee overrides
    for (const emp of this.employees) {
      if (!emp.id) continue;

      const newShift = this.modalWorkers[emp.id];
      const baseShift = (this.weeklyShifts[emp.id]?.[dow] ?? 'NOT_WORKING') as ShiftType;
      const currentOverride = this.employeeOverrides[emp.id]?.[iso];

      if (newShift === baseShift) {
        // Remove override if exists (back to default)
        if (currentOverride?.id) {
          saveOps.push(new Promise<void>((resolve) => {
            this.overridesApi.delete(currentOverride.id!).subscribe({
              next: () => {
                delete this.employeeOverrides[emp.id!][iso];
                resolve();
              },
              error: () => resolve()
            });
          }));
        }
      } else {
        // Set or update override
        const dto: ShiftOverrideDto = {
          employeeId: emp.id,
          date: iso,
          shiftType: newShift
        };
        saveOps.push(new Promise<void>((resolve) => {
          this.overridesApi.set(dto).subscribe({
            next: (saved) => {
              if (!this.employeeOverrides[emp.id!]) this.employeeOverrides[emp.id!] = {};
              this.employeeOverrides[emp.id!][iso] = saved;
              resolve();
            },
            error: () => resolve()
          });
        }));
      }
    }

    Promise.all(saveOps).then(() => {
      this.computeAllDays();
      this.saving = false;
      this.modalOpen = false;
      this.cdr.markForCheck();
    });
  }

  /* ===== HELPERS ===== */

  private isoDow(iso: string): string {
    return SalonMonthlyOverview.DOW_MAP[new Date(iso + 'T00:00:00').getDay()];
  }

  private startOfWeekMonday(date: Date): Date {
    const d = new Date(date);
    const day = d.getDay();
    const diff = (day === 0 ? -6 : 1 - day);
    d.setDate(d.getDate() + diff);
    d.setHours(0, 0, 0, 0);
    return d;
  }

  private toIsoDate(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  private monthRange(): { from: string; to: string } {
    const y = this.view.getFullYear();
    const m = this.view.getMonth();
    return {
      from: this.toIsoDate(new Date(y, m, 1)),
      to: this.toIsoDate(new Date(y, m + 1, 0))
    };
  }
}
