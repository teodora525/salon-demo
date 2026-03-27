import {
  Component, OnInit, ChangeDetectorRef, HostListener
} from '@angular/core';
import { Router } from '@angular/router';
import {
  AdminShiftService,
  MonthViewDayDto,
  ShiftType,
  EmployeeShiftInfoDto,
  DayOverrideRequest
} from '../../../services/admin-shift.service';

type Cell = { date: Date; inMonth: boolean; iso: string };

@Component({
  selector: 'app-salon-monthly-overview',
  templateUrl: './salon-monthly-overview.html',
  styleUrls: ['./salon-monthly-overview.css'],
  standalone: false
})
export class SalonMonthlyOverview implements OnInit {

  // ── Calendar state ─────────────────────────────────────────────────────────
  view = new Date();
  weeks: Cell[][] = [];
  dayData: Record<string, MonthViewDayDto> = {};
  loading = false;

  // ── Multi-select state ─────────────────────────────────────────────────────
  selectedDates: string[] = [];
  private isDragging = false;
  private dragAnchor: string | null = null;
  private dragMode: 'select' | 'deselect' = 'select';
  private selectionBeforeDrag: string[] = [];

  // ── Range picker state ────────────────────────────────────────────────────
  rangeFrom = '';
  rangeTo   = '';

  // ── Side panel state ───────────────────────────────────────────────────────
  panelSalonStatus: ShiftType | null = null;  // null = mixed / unset
  panelSalonMixed  = false;
  /** Per-employee effective shift in the panel. null = mixed across selection. */
  panelEmpShifts: Record<string, ShiftType | null> = {};
  /** Employees that the admin has explicitly changed this session. */
  panelEmpChanged = new Set<string>();
  panelIsReset = false;
  saving = false;

  // ── Conflict modal ─────────────────────────────────────────────────────────
  conflictModalOpen = false;
  conflictDates: string[] = [];

  private static DOW_MAP = ['SUNDAY','MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY'];

  readonly shiftOptions: { value: ShiftType; label: string }[] = [
    { value: 'BOTH_SHIFT',   label: 'Obe smene'     },
    { value: 'FIRST_SHIFT',  label: 'Samo prva'     },
    { value: 'SECOND_SHIFT', label: 'Samo druga'    },
    { value: 'NOT_WORKING',  label: 'Zatvoreno'     },
  ];

  readonly empShiftOptions: { value: ShiftType; label: string }[] = [
    { value: 'FIRST_SHIFT',  label: 'S1'     },
    { value: 'SECOND_SHIFT', label: 'S2'     },
    { value: 'BOTH_SHIFT',   label: 'Obe'    },
    { value: 'NOT_WORKING',  label: 'Ne radi'},
  ];

  constructor(
    private adminShiftService: AdminShiftService,
    private cdr: ChangeDetectorRef,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadMonth();
  }

  // ── Navigation ─────────────────────────────────────────────────────────────

  prevMonth(): void {
    this.view = new Date(this.view.getFullYear(), this.view.getMonth() - 1, 1);
    this.selectedDates = [];
    this.loadMonth();
  }

  nextMonth(): void {
    this.view = new Date(this.view.getFullYear(), this.view.getMonth() + 1, 1);
    this.selectedDates = [];
    this.loadMonth();
  }

  monthLabel(): string {
    return this.view.toLocaleDateString('sr-Latn-RS', { month: 'long', year: 'numeric' });
  }

  // ── Data loading ───────────────────────────────────────────────────────────

  loadMonth(): void {
    this.loading = true;
    this.buildCalendar();

    const y = this.view.getFullYear();
    const m = this.view.getMonth() + 1;

    this.adminShiftService.getMonthView(y, m).subscribe({
      next: (days) => {
        this.dayData = {};
        for (const d of days) this.dayData[d.date] = d;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => { this.loading = false; }
    });
  }

  private buildCalendar(): void {
    const y = this.view.getFullYear();
    const m = this.view.getMonth();
    let startOffset = new Date(y, m, 1).getDay() - 1;
    if (startOffset < 0) startOffset = 6;

    this.weeks = [];
    let d = new Date(y, m, 1 - startOffset);
    for (let row = 0; row < 6; row++) {
      const week: Cell[] = [];
      for (let col = 0; col < 7; col++) {
        week.push({ date: new Date(d), inMonth: d.getMonth() === m, iso: this.toIso(d) });
        d.setDate(d.getDate() + 1);
      }
      this.weeks.push(week);
      if (d.getMonth() > m && row > 3) break;
    }
  }

  // ── Multi-select: mouse events ────────────────────────────────────────────

  onCellMousedown(iso: string, event: MouseEvent): void {
    event.preventDefault();
    this.isDragging = true;
    this.dragAnchor = iso;

    if (event.ctrlKey || event.metaKey) {
      this.dragMode = 'select';
      this.toggleDate(iso);
    } else if (this.selectedDates.length === 1 && this.selectedDates[0] === iso) {
      this.dragMode = 'deselect';
      this.selectionBeforeDrag = [...this.selectedDates];
      this.selectedDates = [];
    } else if (this.selectedDates.length > 1 && this.selectedDates.includes(iso)) {
      this.dragMode = 'select';
      this.selectedDates = [iso];
    } else {
      this.dragMode = 'select';
      this.selectedDates = [iso];
    }
    this.computePanel();
    this.cdr.detectChanges();
  }

  onCellMouseenter(iso: string): void {
    if (!this.isDragging || !this.dragAnchor) return;
    const range = this.getRangeDates(this.dragAnchor, iso);
    if (this.dragMode === 'deselect') {
      this.selectedDates = this.selectionBeforeDrag.filter(d => !range.includes(d));
    } else {
      this.selectedDates = range;
    }
    this.computePanel();
    this.cdr.detectChanges();
  }

  @HostListener('document:mouseup')
  onDocMouseup(): void {
    this.isDragging = false;
    this.dragAnchor = null;
  }

  private toggleDate(iso: string): void {
    const idx = this.selectedDates.indexOf(iso);
    if (idx >= 0) {
      this.selectedDates = this.selectedDates.filter((_, i) => i !== idx);
    } else {
      this.selectedDates = [...this.selectedDates, iso];
    }
  }

  private getRangeDates(from: string, to: string): string[] {
    const all = this.weeks.flat().map(c => c.iso);
    const a = all.indexOf(from), b = all.indexOf(to);
    const [lo, hi] = a <= b ? [a, b] : [b, a];
    return all.slice(lo, hi + 1);
  }

  // ── Panel computation ──────────────────────────────────────────────────────

  computePanel(): void {
    this.panelIsReset    = false;
    this.panelEmpChanged = new Set();

    if (this.selectedDates.length === 0) return;

    // ── Salon status ──
    const statuses = this.selectedDates
      .map(iso => this.dayData[iso]?.activeShifts)
      .filter(Boolean) as ShiftType[];
    const allSame = statuses.every(s => s === statuses[0]);
    if (allSame && statuses.length > 0) {
      this.panelSalonStatus = statuses[0];
      this.panelSalonMixed  = false;
    } else {
      this.panelSalonStatus = null;
      this.panelSalonMixed  = true;
    }

    // ── Employee shifts ──
    this.panelEmpShifts = {};
    const allEmployeeIds = this.getAllEmployeeIds();

    for (const empId of allEmployeeIds) {
      const shifts = this.selectedDates.map(iso => {
        const emp = this.dayData[iso]?.employeeShifts?.find(e => e.employeeId === empId);
        return emp?.shiftType ?? 'NOT_WORKING';
      });
      const uniformShift = shifts.every(s => s === shifts[0]) ? shifts[0] : null;
      this.panelEmpShifts[empId] = uniformShift;
    }
  }

  getAllEmployeeIds(): string[] {
    const ids = new Set<string>();
    for (const iso of this.selectedDates) {
      for (const e of this.dayData[iso]?.employeeShifts ?? []) {
        ids.add(e.employeeId);
      }
    }
    return [...ids];
  }

  /** Returns all employees (deduplicated) across all selected dates. */
  getPanelEmployees(): EmployeeShiftInfoDto[] {
    const seen = new Set<string>();
    const result: EmployeeShiftInfoDto[] = [];
    for (const iso of this.selectedDates) {
      for (const e of this.dayData[iso]?.employeeShifts ?? []) {
        if (!seen.has(e.employeeId)) {
          seen.add(e.employeeId);
          result.push(e);
        }
      }
    }
    return result;
  }

  setEmpShift(empId: string, shift: ShiftType): void {
    this.panelEmpShifts[empId] = shift;
    this.panelEmpChanged.add(empId);
  }

  isEmpShiftMixed(empId: string): boolean {
    return this.panelEmpShifts[empId] === null && !this.panelEmpChanged.has(empId);
  }

  setSalonStatus(s: ShiftType): void {
    this.panelSalonStatus = s;
    this.panelSalonMixed  = false;
    this.panelIsReset     = false;
  }

  setReset(): void {
    this.panelIsReset     = true;
    this.panelSalonStatus = null;
    this.panelSalonMixed  = false;
  }

  clearSelection(): void {
    this.selectedDates = [];
    this.panelEmpChanged = new Set();
  }

  applyRange(): void {
    if (!this.rangeFrom || !this.rangeTo) return;
    const from = this.rangeFrom <= this.rangeTo ? this.rangeFrom : this.rangeTo;
    const to   = this.rangeFrom <= this.rangeTo ? this.rangeTo   : this.rangeFrom;
    const dates: string[] = [];
    const cur = new Date(from);
    const end = new Date(to);
    while (cur <= end) {
      dates.push(this.toIso(cur));
      cur.setDate(cur.getDate() + 1);
    }
    this.selectedDates = dates;
    this.computePanel();
    this.cdr.detectChanges();
  }

  // ── Save ───────────────────────────────────────────────────────────────────

  save(): void {
    if (this.selectedDates.length === 0) return;

    if (this.panelIsReset) {
      this.doReset();
      return;
    }

    const isClosing = this.panelSalonStatus === 'NOT_WORKING';
    if (isClosing) {
      this.adminShiftService.checkConflicts(this.selectedDates).subscribe(conflicts => {
        if (conflicts.length > 0) {
          this.conflictDates = conflicts;
          this.conflictModalOpen = true;
        } else {
          this.doSave();
        }
      });
    } else {
      this.doSave();
    }
  }

  private doSave(): void {
    this.saving = true;
    const req: DayOverrideRequest = {
      dates: this.selectedDates,
      salonStatus: this.panelIsReset ? null : (this.panelSalonStatus ?? undefined),
    };

    const changedEmps = [...this.panelEmpChanged].map(id => ({
      employeeId: id,
      shiftType: this.panelEmpShifts[id] as ShiftType
    }));
    if (changedEmps.length > 0) req.employeeShifts = changedEmps;

    this.adminShiftService.applyOverride(req).subscribe({
      next: () => { this.saving = false; this.clearSelection(); this.loadMonth(); },
      error: () => { this.saving = false; }
    });
  }

  private doReset(): void {
    this.saving = true;
    this.adminShiftService.resetDays(this.selectedDates).subscribe({
      next: () => { this.saving = false; this.clearSelection(); this.loadMonth(); },
      error: () => { this.saving = false; }
    });
  }

  // ── Conflict modal ─────────────────────────────────────────────────────────

  proceedDespiteConflicts(): void {
    this.conflictModalOpen = false;
    this.doSave();
  }

  goToReservations(): void {
    this.conflictModalOpen = false;
    this.router.navigate(['/reservations']);
  }

  closeConflictModal(): void {
    this.conflictModalOpen = false;
  }

  // ── Cell helpers ───────────────────────────────────────────────────────────

  dayNumber(iso: string): string { return iso.split('-')[2]; }

  isSelected(iso: string): boolean { return this.selectedDates.includes(iso); }

  cellClass(c: Cell): string {
    if (!c.inMonth) return 'cell muted';
    const d = this.dayData[c.iso];
    if (!d) return 'cell';
    const parts = ['cell'];
    if (!d.salonOpen) parts.push('day-closed');
    if (d.overridden) parts.push('day-overridden');
    if (d.salonOpen && this.isUnderstaffed(d)) parts.push('day-understaffed');
    if (d.salonOpen && this.isOverstaffed(d))  parts.push('day-overstaffed');
    if (this.isSelected(c.iso)) parts.push('day-selected');
    return parts.join(' ');
  }

  private isUnderstaffed(d: MonthViewDayDto): boolean {
    const has1 = d.activeShifts === 'FIRST_SHIFT' || d.activeShifts === 'BOTH_SHIFT';
    const has2 = d.activeShifts === 'SECOND_SHIFT' || d.activeShifts === 'BOTH_SHIFT';
    if (has1 && d.shift1Count < d.shift1Ideal) return true;
    if (has2 && d.shift2Count < d.shift2Ideal) return true;
    return false;
  }

  private isOverstaffed(d: MonthViewDayDto): boolean {
    const has1 = d.activeShifts === 'FIRST_SHIFT' || d.activeShifts === 'BOTH_SHIFT';
    const has2 = d.activeShifts === 'SECOND_SHIFT' || d.activeShifts === 'BOTH_SHIFT';
    if (has1 && d.shift1Count > d.shift1Ideal) return true;
    if (has2 && d.shift2Count > d.shift2Ideal) return true;
    return false;
  }

  shiftLabel(s: ShiftType | null): string {
    if (!s) return '';
    const map: Record<ShiftType, string> = {
      BOTH_SHIFT: 'Obe', FIRST_SHIFT: 'S1', SECOND_SHIFT: 'S2', NOT_WORKING: 'Zatv.'
    };
    return map[s];
  }

  panelTitle(): string {
    if (this.selectedDates.length === 0) return '';
    if (this.selectedDates.length === 1) return `Dan: ${this.selectedDates[0]}`;
    return `Odabrano: ${this.selectedDates.length} dana`;
  }

  private toIso(d: Date): string {
    const y  = d.getFullYear();
    const mo = (d.getMonth() + 1).toString().padStart(2,'0');
    const dy = d.getDate().toString().padStart(2,'0');
    return `${y}-${mo}-${dy}`;
  }
}
