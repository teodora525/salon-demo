import {
  Component, OnInit, ChangeDetectorRef, HostListener
} from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import {
  AdminShiftService,
  MonthViewDayDto,
  ShiftType,
  EmployeeShiftInfoDto,
  DayOverrideRequest,
  EmployeeShiftOverrideEntry
} from '../../../services/admin-shift.service';
import { ShiftsApiService } from '../../../services/shifts.service';
import { ShiftDefinitionDto } from '../../../models/shift.model';

type Cell = { date: Date; inMonth: boolean; iso: string };

interface PanelEmpState {
  mode: string; // 'MIXED' | 'NOT_WORKING' | 'BOTH_SHIFT' | 'CUSTOM' | 'DEF:<uuid>'
  customStart: string;
  customEnd: string;
}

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
  shiftDefinitions: ShiftDefinitionDto[] = [];
  loading = false;
  timeOptions: string[] = [];

  // ── Multi-select state ─────────────────────────────────────────────────────
  selectedDates: string[] = [];
  private isDragging = false;
  private dragAnchor: string | null = null;
  private dragMode: 'select' | 'deselect' = 'select';
  private selectionBeforeDrag: string[] = [];

  // ── Range picker state ────────────────────────────────────────────────────
  rangeFrom = '';
  rangeTo = '';

  // ── Side panel state ───────────────────────────────────────────────────────
  panelSalonOpen: boolean | null = null; // null = mixed
  panelSalonMixed = false;
  panelSalonChanged = false;
  panelSalonOpenTime = '08:00';
  panelSalonCloseTime = '20:00';
  panelSalonHoursChanged = false;

  panelEmpStates: Record<string, PanelEmpState> = {};
  panelEmpChanged = new Set<string>();
  panelIsReset = false;
  panelError: string | null = null;
  saving = false;

  // ── Conflict modal ─────────────────────────────────────────────────────────
  conflictModalOpen = false;
  conflictDates: string[] = [];

  // ── Create new shift definition modal ──────────────────────────────────────
  defModalOpen = false;
  defSaving = false;
  defFormError: string | null = null;
  defForm = { name: '', startTime: '10:00', endTime: '16:00', color: '#8b5cf6' };
  readonly colorPalette = ['#3b82f6', '#10b981', '#8b5cf6', '#f59e0b', '#ec4899', '#06b6d4', '#ef4444', '#6366f1'];

  constructor(
    private adminShiftService: AdminShiftService,
    private shiftsApi: ShiftsApiService,
    private cdr: ChangeDetectorRef,
    private router: Router
  ) {}

  ngOnInit(): void {
    for (let h = 0; h < 24; h++) {
      for (let m = 0; m < 60; m += 15) {
        this.timeOptions.push(`${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}`);
      }
    }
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

    forkJoin({
      days: this.adminShiftService.getMonthView(y, m),
      defs: this.shiftsApi.getDefinitions()
    }).subscribe({
      next: ({ days, defs }) => {
        this.shiftDefinitions = defs ?? [];
        this.dayData = {};
        for (const d of days) this.dayData[d.date] = d;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.cdr.markForCheck();
      }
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
    this.panelIsReset = false;
    this.panelError = null;
    this.panelSalonChanged = false;
    this.panelSalonHoursChanged = false;
    this.panelEmpChanged = new Set();

    if (this.selectedDates.length === 0) return;

    // ── Salon open/closed & hours ──
    const openStates = this.selectedDates
      .map(iso => this.dayData[iso]?.salonOpen)
      .filter((v): v is boolean => v !== undefined);

    if (openStates.length > 0 && openStates.every(v => v === openStates[0])) {
      this.panelSalonOpen = openStates[0];
      this.panelSalonMixed = false;
    } else {
      this.panelSalonOpen = null;
      this.panelSalonMixed = true;
    }

    const firstOpenDay = this.selectedDates
      .map(iso => this.dayData[iso])
      .find(d => d?.salonOpen);
    this.panelSalonOpenTime = this.fmtHHmm(firstOpenDay?.salonOpenTime) || '08:00';
    this.panelSalonCloseTime = this.fmtHHmm(firstOpenDay?.salonCloseTime) || '20:00';

    // ── Per-employee shifts ──
    this.panelEmpStates = {};
    const allEmployeeIds = this.getAllEmployeeIds();

    for (const empId of allEmployeeIds) {
      const states = this.selectedDates.map(iso => {
        const emp = this.dayData[iso]?.employeeShifts?.find(e => e.employeeId === empId);
        return this.infoToState(emp);
      });

      const firstKey = this.stateKey(states[0]);
      const uniform = states.every(s => this.stateKey(s) === firstKey);
      if (uniform && states.length > 0) {
        this.panelEmpStates[empId] = { ...states[0] };
      } else {
        this.panelEmpStates[empId] = { mode: 'MIXED', customStart: '09:00', customEnd: '17:00' };
      }
    }
  }

  private infoToState(emp: EmployeeShiftInfoDto | undefined): PanelEmpState {
    if (!emp || emp.shiftType === 'NOT_WORKING') {
      return { mode: 'NOT_WORKING', customStart: '09:00', customEnd: '17:00' };
    }
    if (emp.customTime && emp.startTime && emp.endTime) {
      return {
        mode: 'CUSTOM',
        customStart: this.fmtHHmm(emp.startTime),
        customEnd: this.fmtHHmm(emp.endTime)
      };
    }
    if (emp.shiftDefinitionId && this.shiftDefinitions.some(d => d.id === emp.shiftDefinitionId)) {
      return {
        mode: `DEF:${emp.shiftDefinitionId}`,
        customStart: this.fmtHHmm(emp.startTime) || '09:00',
        customEnd: this.fmtHHmm(emp.endTime) || '17:00'
      };
    }
    if (emp.shiftType === 'BOTH_SHIFT') {
      return { mode: 'BOTH_SHIFT', customStart: '09:00', customEnd: '17:00' };
    }
    if (emp.startTime && emp.endTime) {
      return {
        mode: 'CUSTOM',
        customStart: this.fmtHHmm(emp.startTime),
        customEnd: this.fmtHHmm(emp.endTime)
      };
    }
    return { mode: 'NOT_WORKING', customStart: '09:00', customEnd: '17:00' };
  }

  private stateKey(s: PanelEmpState): string {
    return s.mode === 'CUSTOM' ? `CUSTOM:${s.customStart}-${s.customEnd}` : s.mode;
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

  // ── Panel interactions ─────────────────────────────────────────────────────

  setSalonOpen(open: boolean): void {
    this.panelSalonOpen = open;
    this.panelSalonMixed = false;
    this.panelSalonChanged = true;
    this.panelIsReset = false;
  }

  setReset(): void {
    this.panelIsReset = true;
    this.panelSalonOpen = null;
    this.panelSalonMixed = false;
    this.panelError = null;
  }

  getEmpMode(empId: string): string {
    return this.panelEmpStates[empId]?.mode ?? 'NOT_WORKING';
  }

  isEmpMixed(empId: string): boolean {
    return this.panelEmpStates[empId]?.mode === 'MIXED' && !this.panelEmpChanged.has(empId);
  }

  onEmpModeChange(empId: string, mode: string): void {
    if (!this.panelEmpStates[empId]) {
      this.panelEmpStates[empId] = { mode, customStart: '09:00', customEnd: '17:00' };
    } else {
      this.panelEmpStates[empId].mode = mode;
    }
    if (mode === 'CUSTOM') {
      const st = this.panelEmpStates[empId];
      if (!st.customStart || !st.customEnd || st.customStart >= st.customEnd) {
        st.customStart = this.panelSalonOpenTime || '09:00';
        st.customEnd = this.panelSalonCloseTime || '17:00';
      }
    }
    if (mode !== 'MIXED') {
      this.panelEmpChanged.add(empId);
      this.panelIsReset = false;
    }
  }

  getEmpCustomStart(empId: string): string {
    return this.panelEmpStates[empId]?.customStart ?? '09:00';
  }

  getEmpCustomEnd(empId: string): string {
    return this.panelEmpStates[empId]?.customEnd ?? '17:00';
  }

  setEmpCustomStart(empId: string, val: string): void {
    if (!this.panelEmpStates[empId]) return;
    this.panelEmpStates[empId].customStart = val;
    this.panelEmpChanged.add(empId);
    this.panelIsReset = false;
  }

  setEmpCustomEnd(empId: string, val: string): void {
    if (!this.panelEmpStates[empId]) return;
    this.panelEmpStates[empId].customEnd = val;
    this.panelEmpChanged.add(empId);
    this.panelIsReset = false;
  }

  getEmpModeColor(empId: string): string {
    const mode = this.getEmpMode(empId);
    if (mode === 'MIXED' || mode === 'NOT_WORKING') return '#cbd5e1';
    if (mode === 'BOTH_SHIFT') return '#8b5cf6';
    if (mode === 'CUSTOM') return '#f59e0b';
    if (mode.startsWith('DEF:')) {
      const id = mode.substring(4);
      const def = this.shiftDefinitions.find(d => d.id === id);
      return def?.color ?? '#3b82f6';
    }
    return '#cbd5e1';
  }

  clearSelection(): void {
    this.selectedDates = [];
    this.panelEmpChanged = new Set();
    this.panelError = null;
  }

  applyRange(): void {
    if (!this.rangeFrom || !this.rangeTo) return;
    const from = this.rangeFrom <= this.rangeTo ? this.rangeFrom : this.rangeTo;
    const to = this.rangeFrom <= this.rangeTo ? this.rangeTo : this.rangeFrom;
    const dates: string[] = [];
    const cur = new Date(from + 'T00:00:00');
    const end = new Date(to + 'T00:00:00');
    while (cur <= end) {
      dates.push(this.toIso(cur));
      cur.setDate(cur.getDate() + 1);
    }
    this.selectedDates = dates;
    this.computePanel();
    this.cdr.detectChanges();
  }

  // ── Create new shift definition modal ──────────────────────────────────────

  openNewDefModal(): void {
    this.defFormError = null;
    const nextColor = this.colorPalette[this.shiftDefinitions.length % this.colorPalette.length];
    this.defForm = { name: '', startTime: '10:00', endTime: '16:00', color: nextColor };
    this.defModalOpen = true;
  }

  closeDefModal(): void {
    this.defModalOpen = false;
    this.defFormError = null;
  }

  saveNewDefinition(): void {
    this.defFormError = null;
    const name = this.defForm.name.trim();
    if (!name) {
      this.defFormError = 'Unesite naziv smene.';
      return;
    }
    if (this.defForm.startTime >= this.defForm.endTime) {
      this.defFormError = 'Početak smene mora biti pre kraja.';
      return;
    }
    this.defSaving = true;
    this.shiftsApi.createDefinition({
      name,
      startTime: this.defForm.startTime,
      endTime: this.defForm.endTime,
      color: this.defForm.color
    }).subscribe({
      next: (created) => {
        this.shiftDefinitions = [...this.shiftDefinitions, created];
        this.defSaving = false;
        this.closeDefModal();
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.defFormError = err?.error?.message ?? 'Greška pri kreiranju smene.';
        this.defSaving = false;
        this.cdr.markForCheck();
      }
    });
  }

  // ── Save ───────────────────────────────────────────────────────────────────

  save(): void {
    if (this.selectedDates.length === 0) return;
    this.panelError = null;

    if (this.panelIsReset) {
      this.doReset();
      return;
    }

    if (this.panelSalonOpen === true && (this.panelSalonChanged || this.panelSalonHoursChanged)) {
      if (this.panelSalonOpenTime >= this.panelSalonCloseTime) {
        this.panelError = 'Vreme otvaranja salona mora biti pre vremena zatvaranja.';
        return;
      }
    }

    for (const empId of this.panelEmpChanged) {
      const st = this.panelEmpStates[empId];
      if (st?.mode === 'CUSTOM' && st.customStart >= st.customEnd) {
        this.panelError = 'Prilagođeno radno vreme radnika mora imati početak pre kraja.';
        return;
      }
    }

    const isClosing = this.panelSalonOpen === false && this.panelSalonChanged;
    if (isClosing) {
      this.adminShiftService.checkConflicts(this.selectedDates).subscribe(conflicts => {
        if (conflicts.length > 0) {
          this.conflictDates = conflicts;
          this.conflictModalOpen = true;
          this.cdr.markForCheck();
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
      dates: this.selectedDates
    };

    if (this.panelSalonChanged || this.panelSalonHoursChanged) {
      if (this.panelSalonOpen === false) {
        req.salonStatus = 'NOT_WORKING';
      } else if (this.panelSalonOpen === true) {
        req.salonStatus = 'BOTH_SHIFT';
        req.salonOpenTime = this.panelSalonOpenTime;
        req.salonCloseTime = this.panelSalonCloseTime;
      }
    }

    const changedEmps: EmployeeShiftOverrideEntry[] = [];
    for (const empId of this.panelEmpChanged) {
      const st = this.panelEmpStates[empId];
      if (!st || st.mode === 'MIXED') continue;

      if (st.mode === 'NOT_WORKING') {
        changedEmps.push({ employeeId: empId, shiftType: 'NOT_WORKING' });
      } else if (st.mode === 'BOTH_SHIFT') {
        changedEmps.push({ employeeId: empId, shiftType: 'BOTH_SHIFT' });
      } else if (st.mode === 'CUSTOM') {
        changedEmps.push({
          employeeId: empId,
          shiftType: 'CUSTOM',
          customStartTime: st.customStart,
          customEndTime: st.customEnd
        });
      } else if (st.mode.startsWith('DEF:')) {
        const defId = st.mode.substring(4);
        const def = this.shiftDefinitions.find(d => d.id === defId);
        changedEmps.push({
          employeeId: empId,
          shiftType: (def?.shiftType ?? 'CUSTOM') as ShiftType,
          shiftDefinitionId: defId
        });
      }
    }

    if (changedEmps.length > 0) req.employeeShifts = changedEmps;

    this.adminShiftService.applyOverride(req).subscribe({
      next: () => {
        this.saving = false;
        this.clearSelection();
        this.loadMonth();
      },
      error: (err) => {
        this.panelError = err?.error?.message ?? 'Greška pri čuvanju izmena.';
        this.saving = false;
        this.cdr.markForCheck();
      }
    });
  }

  private doReset(): void {
    this.saving = true;
    this.adminShiftService.resetDays(this.selectedDates).subscribe({
      next: () => {
        this.saving = false;
        this.clearSelection();
        this.loadMonth();
      },
      error: () => {
        this.saving = false;
        this.cdr.markForCheck();
      }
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
    if (d.salonOpen && d.workingIdeal > 0 && d.workingCount < d.workingIdeal) parts.push('day-understaffed');
    if (d.salonOpen && d.workingIdeal > 0 && d.workingCount > d.workingIdeal) parts.push('day-overstaffed');
    if (this.isSelected(c.iso)) parts.push('day-selected');
    return parts.join(' ');
  }

  fmtHHmm(t: string | null | undefined): string {
    if (!t) return '';
    return t.substring(0, 5);
  }

  shortRange(start: string, end: string): string {
    const s = start.substring(0, 5).replace(':00', '');
    const e = end.substring(0, 5).replace(':00', '');
    return `${s}-${e}`;
  }

  firstName(full: string): string {
    return (full || '').split(' ')[0];
  }

  empTooltip(e: EmployeeShiftInfoDto): string {
    const range = e.startTime && e.endTime ? ` (${this.fmtHHmm(e.startTime)}–${this.fmtHHmm(e.endTime)})` : '';
    const label = e.customTime ? 'Prilagođena smena' : (e.shiftName || 'Smena');
    return `${e.name}: ${label}${range}`;
  }

  panelTitle(): string {
    if (this.selectedDates.length === 0) return '';
    if (this.selectedDates.length === 1) return `Dan: ${this.selectedDates[0]}`;
    return `Odabrano: ${this.selectedDates.length} dana`;
  }

  private toIso(d: Date): string {
    const y = d.getFullYear();
    const mo = (d.getMonth() + 1).toString().padStart(2, '0');
    const dy = d.getDate().toString().padStart(2, '0');
    return `${y}-${mo}-${dy}`;
  }
}
