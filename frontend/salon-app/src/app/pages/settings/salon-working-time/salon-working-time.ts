import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { EmployeeService } from '../../../services/employee.service';
import { ShiftsApiService } from '../../../services/shifts.service';
import { DayOfWeek, SalonHoursDto, SalonHoursUpsertDto } from '../../../models/salon-hours.model';
import { Employee } from '../../../models/employee.model';
import {
  ShiftAssignmentDto,
  ShiftAssignmentUpsertRequest,
  ShiftDefinitionDto,
  ShiftType
} from '../../../models/shift.model';

type DayRow = {
  day: DayOfWeek;
  label: string;
  form: FormGroup;
};

interface CellAssignment {
  mode: string; // 'NOT_WORKING' | 'BOTH_SHIFT' | 'CUSTOM' | 'DEF:<uuid>'
  customStart: string;
  customEnd: string;
}

@Component({
  selector: 'app-salon-working-time',
  templateUrl: './salon-working-time.html',
  styleUrls: ['./salon-working-time.css'],
  standalone: false
})
export class SalonWorkingTimeComponent implements OnInit {
  loading = false;
  saving = false;
  error: string | null = null;
  success: string | null = null;

  days: DayRow[] = [];
  timeOptions: string[] = [];

  employees: Employee[] = [];
  shiftDefinitions: ShiftDefinitionDto[] = [];
  assignments: Record<string, Record<string, CellAssignment>> = {};

  // Shift definition create/edit modal state
  defModalOpen = false;
  editingDefId: string | null = null;
  defSaving = false;
  defFormError: string | null = null;
  defForm = {
    name: '',
    startTime: '09:00',
    endTime: '17:00',
    color: '#6366f1'
  };

  readonly colorPalette = [
    '#3b82f6', // blue
    '#10b981', // emerald
    '#8b5cf6', // violet
    '#f59e0b', // amber
    '#ec4899', // pink
    '#06b6d4', // cyan
    '#ef4444', // red
    '#6366f1'  // indigo
  ];

  private order: DayOfWeek[] = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
  private labels: Record<DayOfWeek, string> = {
    MONDAY: 'Pon', TUESDAY: 'Uto', WEDNESDAY: 'Sre', THURSDAY: 'Čet',
    FRIDAY: 'Pet', SATURDAY: 'Sub', SUNDAY: 'Ned'
  };
  private labelsLong: Record<DayOfWeek, string> = {
    MONDAY: 'Ponedeljak', TUESDAY: 'Utorak', WEDNESDAY: 'Sreda', THURSDAY: 'Četvrtak',
    FRIDAY: 'Petak', SATURDAY: 'Subota', SUNDAY: 'Nedelja'
  };

  constructor(
    private fb: FormBuilder,
    private salonHoursApi: SalonHoursApiService,
    private empApi: EmployeeService,
    private shiftsApi: ShiftsApiService
  ) {}

  ngOnInit(): void {
    for (let h = 0; h < 24; h++) {
      for (let m = 0; m < 60; m += 15) {
        this.timeOptions.push(`${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}`);
      }
    }

    this.days = this.order.map(day => {
      const form = this.fb.group({
        open: [day !== 'SUNDAY'],
        openTime: ['08:00', Validators.required],
        closeTime: ['20:00', Validators.required],
        note: ['']
      });
      this.assignments[day] = {};
      return { day, label: this.labels[day], form };
    });

    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = null;
    this.success = null;

    forkJoin({
      hours: this.salonHoursApi.getWeekly(),
      emps: this.empApi.getAll(),
      asg: this.shiftsApi.getAllAssignments(),
      defs: this.shiftsApi.getDefinitions()
    }).subscribe({
      next: (res) => {
        this.shiftDefinitions = res.defs ?? [];
        this.employees = res.emps ?? [];

        this.days.forEach(r => {
          const dto = res.hours[r.day] as SalonHoursDto | undefined;
          if (dto) {
            const openT = this.earliestTime(dto.firstShiftStart, dto.secondShiftStart) ?? '08:00';
            const closeT = this.latestTime(dto.firstShiftEnd, dto.secondShiftEnd) ?? '20:00';
            r.form.patchValue({
              open: dto.open,
              openTime: openT,
              closeTime: closeT,
              note: dto.note ?? ''
            });
          }
        });

        this.initAssignments(res.asg ?? []);
        this.loading = false;
      },
      error: () => {
        this.error = 'Greška pri učitavanju podešavanja smena.';
        this.loading = false;
      }
    });
  }

  private initAssignments(list: ShiftAssignmentDto[]): void {
    this.order.forEach(d => {
      this.assignments[d] = {};
      this.employees.forEach(emp => {
        if (!emp.id) return;
        this.assignments[d][emp.id] = { mode: 'NOT_WORKING', customStart: '09:00', customEnd: '17:00' };
      });
    });

    for (const a of list) {
      const day = a.dayOfWeek;
      const empId = a.employeeId;
      if (!day || !empId || !this.assignments[day]) continue;

      if (a.customStartTime && a.customEndTime) {
        this.assignments[day][empId] = {
          mode: 'CUSTOM',
          customStart: this.fmtHHmm(a.customStartTime),
          customEnd: this.fmtHHmm(a.customEndTime)
        };
      } else if (a.shiftDefinitionId && this.shiftDefinitions.some(d => d.id === a.shiftDefinitionId)) {
        this.assignments[day][empId] = {
          mode: `DEF:${a.shiftDefinitionId}`,
          customStart: '09:00',
          customEnd: '17:00'
        };
      } else {
        const st = (a.shiftType ?? a.shift ?? 'NOT_WORKING') as ShiftType;
        if (st === 'FIRST_SHIFT' || st === 'SECOND_SHIFT') {
          const matchingDef = this.shiftDefinitions.find(d => d.shiftType === st);
          this.assignments[day][empId] = {
            mode: matchingDef ? `DEF:${matchingDef.id}` : 'NOT_WORKING',
            customStart: '09:00',
            customEnd: '17:00'
          };
        } else if (st === 'BOTH_SHIFT') {
          this.assignments[day][empId] = { mode: 'BOTH_SHIFT', customStart: '09:00', customEnd: '17:00' };
        } else {
          this.assignments[day][empId] = { mode: 'NOT_WORKING', customStart: '09:00', customEnd: '17:00' };
        }
      }
    }
  }

  // ── Shift Definition CRUD Modal ──

  openNewDefModal(): void {
    this.editingDefId = null;
    this.defFormError = null;
    const nextColor = this.colorPalette[this.shiftDefinitions.length % this.colorPalette.length];
    this.defForm = {
      name: '',
      startTime: '10:00',
      endTime: '16:00',
      color: nextColor
    };
    this.defModalOpen = true;
  }

  openEditDefModal(def: ShiftDefinitionDto): void {
    this.editingDefId = def.id;
    this.defFormError = null;
    this.defForm = {
      name: def.name,
      startTime: this.fmtHHmm(def.startTime),
      endTime: this.fmtHHmm(def.endTime),
      color: def.color || '#3b82f6'
    };
    this.defModalOpen = true;
  }

  closeDefModal(): void {
    this.defModalOpen = false;
    this.editingDefId = null;
    this.defFormError = null;
  }

  saveDefinition(): void {
    this.defFormError = null;
    const name = this.defForm.name.trim();
    if (!name) {
      this.defFormError = 'Unesite naziv smene.';
      return;
    }
    if (this.defForm.startTime >= this.defForm.endTime) {
      this.defFormError = 'Početak smene mora biti pre kraja smene.';
      return;
    }

    this.defSaving = true;
    const payload = {
      name,
      startTime: this.defForm.startTime,
      endTime: this.defForm.endTime,
      color: this.defForm.color
    };

    const req$ = this.editingDefId
      ? this.shiftsApi.updateDefinition(this.editingDefId, payload)
      : this.shiftsApi.createDefinition(payload);

    req$.subscribe({
      next: (saved) => {
        if (this.editingDefId) {
          this.shiftDefinitions = this.shiftDefinitions.map(d => d.id === saved.id ? saved : d);
        } else {
          this.shiftDefinitions = [...this.shiftDefinitions, saved];
        }
        this.defSaving = false;
        this.closeDefModal();
      },
      error: (err) => {
        this.defFormError = err?.error?.message ?? 'Greška pri čuvanju smene.';
        this.defSaving = false;
      }
    });
  }

  deleteDefinition(def: ShiftDefinitionDto): void {
    if (!confirm(`Obrisati smenu "${def.name}"? Radnici kojima je bila dodeljena zadržaće njeno vreme (${this.fmtHHmm(def.startTime)}–${this.fmtHHmm(def.endTime)}) kao prilagođeno vreme.`)) {
      return;
    }
    this.shiftsApi.deleteDefinition(def.id).subscribe({
      next: () => {
        const start = this.fmtHHmm(def.startTime);
        const end = this.fmtHHmm(def.endTime);
        // Convert any local cells referencing this template to CUSTOM with same hours
        for (const day of this.order) {
          for (const empId of Object.keys(this.assignments[day] ?? {})) {
            if (this.assignments[day][empId].mode === `DEF:${def.id}`) {
              this.assignments[day][empId] = { mode: 'CUSTOM', customStart: start, customEnd: end };
            }
          }
        }
        this.shiftDefinitions = this.shiftDefinitions.filter(d => d.id !== def.id);
      },
      error: () => {
        this.error = 'Greška pri brisanju smene.';
      }
    });
  }

  // ── Salon weekly hours helpers ──

  toggleDayOpen(r: DayRow): void {
    const nextOpen = !r.form.get('open')!.value;
    r.form.get('open')!.setValue(nextOpen);
    if (!nextOpen && this.assignments[r.day]) {
      for (const empId of Object.keys(this.assignments[r.day])) {
        this.assignments[r.day][empId].mode = 'NOT_WORKING';
      }
    }
  }

  applyDayHoursToAll(fromDay: DayOfWeek): void {
    const src = this.days.find(d => d.day === fromDay);
    if (!src) return;
    const v = src.form.getRawValue();
    this.days.forEach(d => {
      d.form.patchValue({ ...v });
      this.assignments[d.day] = JSON.parse(JSON.stringify(this.assignments[fromDay]));
    });
  }

  // ── Per-worker cell helpers ──

  private ensureCell(day: DayOfWeek, empId: string): CellAssignment {
    if (!this.assignments[day]) this.assignments[day] = {};
    if (!this.assignments[day][empId]) {
      this.assignments[day][empId] = { mode: 'NOT_WORKING', customStart: '09:00', customEnd: '17:00' };
    }
    return this.assignments[day][empId];
  }

  getCellMode(day: DayOfWeek, empId: string): string {
    return this.ensureCell(day, empId).mode;
  }

  onCellModeChange(day: DayOfWeek, empId: string, mode: string): void {
    const cell = this.ensureCell(day, empId);
    cell.mode = mode;
    if (mode === 'CUSTOM' && (!cell.customStart || !cell.customEnd || cell.customStart >= cell.customEnd)) {
      const dayRow = this.days.find(d => d.day === day);
      cell.customStart = dayRow?.form.value.openTime ?? '09:00';
      cell.customEnd = dayRow?.form.value.closeTime ?? '17:00';
    }
  }

  isCustomMode(day: DayOfWeek, empId: string): boolean {
    return this.getCellMode(day, empId) === 'CUSTOM';
  }

  getCustomStart(day: DayOfWeek, empId: string): string {
    return this.ensureCell(day, empId).customStart;
  }

  getCustomEnd(day: DayOfWeek, empId: string): string {
    return this.ensureCell(day, empId).customEnd;
  }

  setCustomStart(day: DayOfWeek, empId: string, val: string): void {
    this.ensureCell(day, empId).customStart = val;
  }

  setCustomEnd(day: DayOfWeek, empId: string, val: string): void {
    this.ensureCell(day, empId).customEnd = val;
  }

  getCellColor(day: DayOfWeek, empId: string): string {
    const mode = this.getCellMode(day, empId);
    if (mode === 'NOT_WORKING') return '#cbd5e1';
    if (mode === 'BOTH_SHIFT') return '#8b5cf6';
    if (mode === 'CUSTOM') return '#f59e0b';
    if (mode.startsWith('DEF:')) {
      const id = mode.substring(4);
      const def = this.shiftDefinitions.find(d => d.id === id);
      return def?.color ?? '#3b82f6';
    }
    return '#cbd5e1';
  }

  copyMondayToWeekdays(empId: string): void {
    const mon = this.ensureCell('MONDAY', empId);
    const weekdays: DayOfWeek[] = ['TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'];
    for (const d of weekdays) {
      const dayRow = this.days.find(x => x.day === d);
      if (dayRow?.form.value.open) {
        this.assignments[d][empId] = { ...mon };
      }
    }
  }

  // ── Save all ──

  save(): void {
    this.error = null;
    this.success = null;

    // 1. Validate salon hours
    for (const r of this.days) {
      const v = r.form.getRawValue();
      if (!v.open) continue;
      if (!v.openTime || !v.closeTime || v.openTime >= v.closeTime) {
        this.error = `${this.labelsLong[r.day]}: Početak radnog vremena salona mora biti pre kraja.`;
        return;
      }
    }

    // 2. Validate custom worker times
    for (const r of this.days) {
      if (!r.form.value.open) continue;
      for (const emp of this.employees) {
        if (!emp.id) continue;
        const cell = this.ensureCell(r.day, emp.id);
        if (cell.mode === 'CUSTOM' && cell.customStart >= cell.customEnd) {
          this.error = `${emp.firstName} ${emp.lastName} (${this.labelsLong[r.day]}): Prilagođeno vreme – početak mora biti pre kraja.`;
          return;
        }
      }
    }

    this.saving = true;
    const reqs: any[] = [];

    // Salon hours updates
    for (const r of this.days) {
      const v = r.form.getRawValue();
      const dto: SalonHoursUpsertDto = {
        open: !!v.open,
        firstShiftStart: v.open ? v.openTime : null,
        firstShiftEnd: v.open ? v.closeTime : null,
        secondShiftStart: null,
        secondShiftEnd: null,
        note: v.note ?? null
      };
      reqs.push(this.salonHoursApi.updateWeekly(r.day, dto));
    }

    // Per-employee assignments
    for (const r of this.days) {
      const isOpen = !!r.form.value.open;
      for (const emp of this.employees) {
        if (!emp.id) continue;
        const cell = this.ensureCell(r.day, emp.id);
        const payload = this.buildAssignmentPayload(emp.id, r.day, isOpen ? cell : { mode: 'NOT_WORKING', customStart: '', customEnd: '' });
        reqs.push(this.shiftsApi.upsertAssignment(payload));
      }
    }

    forkJoin(reqs).subscribe({
      next: () => {
        this.success = 'Radno vreme i raspored smena su uspešno sačuvani.';
        setTimeout(() => (this.success = null), 8000);
        this.saving = false;
      },
      error: (err) => {
        this.error = err?.error?.message ?? 'Došlo je do greške pri čuvanju.';
        this.saving = false;
      }
    });
  }

  private buildAssignmentPayload(employeeId: string, dayOfWeek: DayOfWeek, cell: CellAssignment): ShiftAssignmentUpsertRequest {
    if (cell.mode === 'NOT_WORKING') {
      return { employeeId, dayOfWeek, shiftType: 'NOT_WORKING', shiftDefinitionId: null, customStartTime: null, customEndTime: null };
    }
    if (cell.mode === 'BOTH_SHIFT') {
      return { employeeId, dayOfWeek, shiftType: 'BOTH_SHIFT', shiftDefinitionId: null, customStartTime: null, customEndTime: null };
    }
    if (cell.mode === 'CUSTOM') {
      return {
        employeeId,
        dayOfWeek,
        shiftType: 'CUSTOM',
        shiftDefinitionId: null,
        customStartTime: cell.customStart,
        customEndTime: cell.customEnd
      };
    }
    if (cell.mode.startsWith('DEF:')) {
      const defId = cell.mode.substring(4);
      const def = this.shiftDefinitions.find(d => d.id === defId);
      return {
        employeeId,
        dayOfWeek,
        shiftType: (def?.shiftType ?? 'CUSTOM') as ShiftType,
        shiftDefinitionId: defId,
        customStartTime: null,
        customEndTime: null
      };
    }
    return { employeeId, dayOfWeek, shiftType: 'NOT_WORKING', shiftDefinitionId: null, customStartTime: null, customEndTime: null };
  }

  // ── Formatting helpers ──

  getDayLong(day: DayOfWeek): string {
    return this.labelsLong[day];
  }

  fmtHHmm(t: string | null | undefined): string {
    if (!t) return '';
    return t.substring(0, 5);
  }

  private earliestTime(a: string | null | undefined, b: string | null | undefined): string | null {
    const fa = a ? a.substring(0, 5) : null;
    const fb = b ? b.substring(0, 5) : null;
    if (fa && fb) return fa <= fb ? fa : fb;
    return fa ?? fb;
  }

  private latestTime(a: string | null | undefined, b: string | null | undefined): string | null {
    const fa = a ? a.substring(0, 5) : null;
    const fb = b ? b.substring(0, 5) : null;
    if (fa && fb) return fa >= fb ? fa : fb;
    return fa ?? fb;
  }
}
