import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { EmployeeService } from '../../../services/employee.service';
import { Employee } from '../../../models/employee.model';
import { ShiftOverridesApiService } from '../../../services/shift-overrides.service';
import { ShiftType } from '../../../models/shift-override.model';
import { ShiftsApiService } from '../../../services/shifts.service';
import { DayOfWeek } from '../../../models/shift.model';

import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { SalonHoursDto } from '../../../models/salon-hours.model';

type Cell = {
  date: Date;
  inMonth: boolean;
  iso: string; // YYYY-MM-DD
};

@Component({
  selector: 'app-shift-calendar',
  templateUrl: './shift-calendar.html',
  styleUrls: ['./shift-calendar.css'],
  standalone: false
})
export class ShiftCalendar implements OnInit {
  employees: Employee[] = [];
  employeeId?: number;

  // prikaz meseca
  view = new Date(); // today
  weeks: Cell[][] = [];

  loading = false;
  saving = false;

  // override map: 'YYYY-MM-DD' -> shift
  overrides: Record<string, ShiftType> = {};

  // modal za jedan dan
  pickerOpen = false;
  pickedDateIso = '';
  pickedShift: ShiftType = 'NOT_WORKING';
  pickedBaseShift: ShiftType = 'NOT_WORKING'; // šta bi bilo po nedeljnom šablonu

  // SETTINGS (iz weekly radnog vremena)
  worksSunday = false;
  private weeklyHours: Record<string, SalonHoursDto> = {};
  shiftTimes = {
    firstStart: '08:00',
    firstEnd: '14:00',
    secondStart: '14:00',
    secondEnd: '20:00'
  };

  shiftOptions: { value: ShiftType; label: string }[] = [
    { value: 'FIRST_SHIFT', label: 'Prva (08-14)' },
    { value: 'SECOND_SHIFT', label: 'Druga (14-20)' },
    { value: 'NOT_WORKING', label: 'Ne radi' },
    { value: 'BOTH_SHIFT', label: 'Obe smene' },
  ];

  selected = new Set<string>();   // set ISO datuma
  lastClickedIso = '';            // za SHIFT range
  bulkShift: ShiftType = 'FIRST_SHIFT'; // šta primenjujemo
  errorMessage = '';

  constructor(
    private employeeService: EmployeeService,
    private overridesApi: ShiftOverridesApiService,
    private templateApi: ShiftsApiService,
    private salonHoursApi: SalonHoursApiService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    // 1) učitaj weekly radno vreme (izvor istine) + nedelja
    this.salonHoursApi.getWeekly().subscribe({
      next: (weekly: Record<string, SalonHoursDto>) => {
        this.weeklyHours = weekly;
        this.worksSunday = !!weekly['SUNDAY']?.open;

        // Uzmi neki "referentni" dan za labele (MONDAY ako postoji)
        const ref =
          weekly['MONDAY'] ??
          Object.values(weekly).find(x => x?.open) ??
          weekly['SUNDAY'];

        const fss = ref?.firstShiftStart ?? '08:00';
        const fse = ref?.firstShiftEnd ?? '14:00';
        const sss = ref?.secondShiftStart ?? '14:00';
        const sse = ref?.secondShiftEnd ?? '20:00';

        this.shiftTimes = {
          firstStart: fss,
          firstEnd: fse,
          secondStart: sss,
          secondEnd: sse
        };

        this.shiftOptions = [
          { value: 'FIRST_SHIFT',  label: `Prva (${fss}-${fse})` },
          { value: 'SECOND_SHIFT', label: `Druga (${sss}-${sse})` },
          { value: 'NOT_WORKING',    label: 'Ne radi' },
          { value: 'BOTH_SHIFT',   label: `Obe smene (${fss}-${sse})` },
        ];
      }
    });

    // 2) učitaj zaposlene + kalendar
    this.employeeService.getAll().subscribe({
      next: (emps) => {
        this.employees = emps ?? [];
        if (this.employees.length && this.employees[0].id) {
          this.employeeId = this.employees[0].id!;
          this.buildCalendar();
          this.loadOverrides();
        } else {
          this.buildCalendar();
        }
      }
    });
  }

  onEmployeeChange(val: string) {
    this.employeeId = Number(val);
    this.overrides = {};
    this.loadOverrides();
  }

  // limit: 3 meseca unapred
  canGoPrev(): boolean {
    return true; // može u prošlost
  }
  canGoNext(): boolean {
    const now = new Date();
    const max = new Date(now.getFullYear(), now.getMonth() + 3, 1);
    const next = new Date(this.view.getFullYear(), this.view.getMonth() + 1, 1);
    return next <= max;
  }

  prevMonth() {
    this.view = new Date(this.view.getFullYear(), this.view.getMonth() - 1, 1);
    this.buildCalendar();
    this.loadOverrides();
  }

  nextMonth() {
    if (!this.canGoNext()) return;
    this.view = new Date(this.view.getFullYear(), this.view.getMonth() + 1, 1);
    this.buildCalendar();
    this.loadOverrides();
  }

  monthLabel(): string {
    return this.view.toLocaleDateString('sr-RS', { month: 'long', year: 'numeric' });
  }

  private buildCalendar() {
    const year = this.view.getFullYear();
    const month = this.view.getMonth();

    const first = new Date(year, month, 1);
    const start = this.startOfWeekMonday(first);

    const weeks: Cell[][] = [];
    let cur = new Date(start);

    for (let w = 0; w < 6; w++) {
      const row: Cell[] = [];
      for (let d = 0; d < 7; d++) {
        const iso = this.toIsoDate(cur);
        row.push({
          date: new Date(cur),
          inMonth: cur.getMonth() === month,
          iso
        });
        cur.setDate(cur.getDate() + 1);
      }
      weeks.push(row);
    }

    this.weeks = weeks;
  }

  private startOfWeekMonday(date: Date): Date {
    const d = new Date(date);
    const day = d.getDay(); // 0 Sun .. 6 Sat
    const diff = (day === 0 ? -6 : 1 - day); // pomeri na ponedeljak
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

  private monthRange() {
    const y = this.view.getFullYear();
    const m = this.view.getMonth();
    const from = new Date(y, m, 1);
    const to = new Date(y, m + 1, 0); // poslednji dan meseca
    return { from: this.toIsoDate(from), to: this.toIsoDate(to) };
  }

  loadOverrides() {
    if (!this.employeeId) return;
    this.loading = true;
    this.errorMessage = '';
    const { from, to } = this.monthRange();

    this.overridesApi.list(this.employeeId, from, to).subscribe({
      next: (list) => {
        this.overrides = {};
        (list ?? []).forEach(o => this.overrides[o.date] = o.shift);
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Greška pri učitavanju smena. Pokušajte ponovo.';
        this.cdr.markForCheck();
      }
    });
  }

  // ======= NERADNI DANI (po weekly) =======
  private static readonly DOW_MAP: string[] = [
    'SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'
  ];

  private isoDow(iso: string): string {
    return ShiftCalendar.DOW_MAP[new Date(iso + 'T00:00:00').getDay()];
  }

  isClosedBySalon(iso: string): boolean {
    const dow = this.isoDow(iso);
    const h = this.weeklyHours[dow];
    // If weekly hours not yet loaded, fall through (safe default = open)
    if (!h) return false;
    return !h.open;
  }

  openDay(cell: Cell) {
    if (this.isClosedBySalon(cell.iso)) return;
    if (!this.employeeId) return;

    this.pickedDateIso = cell.iso;

    // inicijalno uzmi override ako postoji, inače ćemo dohvatiti base
    const current = this.overrides[cell.iso];
    this.pickedShift = current ?? 'NOT_WORKING';

    // Postavi shiftOptions sa vremenima specifičnim za taj dan
    const dow = this.isoDow(cell.iso);
    const dayH = this.weeklyHours[dow];
    const fss = dayH?.firstShiftStart  ?? this.shiftTimes.firstStart;
    const fse = dayH?.firstShiftEnd    ?? this.shiftTimes.firstEnd;
    const sss = dayH?.secondShiftStart ?? this.shiftTimes.secondStart;
    const sse = dayH?.secondShiftEnd   ?? this.shiftTimes.secondEnd;
    this.shiftOptions = [
      { value: 'FIRST_SHIFT',  label: `Prva (${fss}-${fse})` },
      { value: 'SECOND_SHIFT', label: `Druga (${sss}-${sse})` },
      { value: 'NOT_WORKING',    label: 'Ne radi' },
      { value: 'BOTH_SHIFT',   label: `Obe smene (${fss}-${sse})` },
    ];

    // Izračunaj base shift iz template-a (po dayOfWeek)
    const dayOfWeek = this.isoToDayOfWeek(cell.iso);
    this.templateApi.getForDay(dayOfWeek).subscribe({
      next: (list) => {
        const found = (list ?? []).find(x => x.employeeId === this.employeeId);
        this.pickedBaseShift = (found?.shift ?? 'NOT_WORKING') as ShiftType;

        // Ako nema override-a, prikazuj base u select-u da bude logično
        if (!current) this.pickedShift = this.pickedBaseShift;

        this.pickerOpen = true;
      },
      error: () => {
        this.pickedBaseShift = 'NOT_WORKING';
        this.pickerOpen = true;
      }
    });
  }

  closePicker() {
    this.pickerOpen = false;
  }

  savePicker() {
    if (!this.employeeId) return;
    this.saving = true;
    this.errorMessage = '';

    // ako je izabrana vrednost ista kao base -> reset (delete override)
    if (this.pickedShift === this.pickedBaseShift) {
      this.overridesApi.delete(this.employeeId, this.pickedDateIso).subscribe({
        next: () => {
          delete this.overrides[this.pickedDateIso];
          this.saving = false;
          this.pickerOpen = false;
          this.cdr.markForCheck();
        },
        error: () => {
          this.saving = false;
          this.errorMessage = 'Greška pri čuvanju. Pokušajte ponovo.';
          this.cdr.markForCheck();
        }
      });
      return;
    }

    // inače set override
    this.overridesApi.set(this.employeeId, this.pickedDateIso, this.pickedShift).subscribe({
      next: () => {
        this.overrides[this.pickedDateIso] = this.pickedShift;
        this.saving = false;
        this.pickerOpen = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.saving = false;
        this.errorMessage = 'Greška pri čuvanju. Pokušajte ponovo.';
        this.cdr.markForCheck();
      }
    });
  }

  resetPicker() {
    if (!this.employeeId) return;
    this.saving = true;
    this.overridesApi.delete(this.employeeId, this.pickedDateIso).subscribe({
      next: () => {
        delete this.overrides[this.pickedDateIso];
        this.pickedShift = this.pickedBaseShift;
        this.saving = false;
      },
      error: () => (this.saving = false)
    });
  }

  private isoToDayOfWeek(iso: string): DayOfWeek {
    const d = new Date(iso + 'T00:00:00');
    const js = d.getDay(); // 0 Sun .. 6 Sat
    const map: DayOfWeek[] = ['SUNDAY','MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY'];
    return map[js];
  }

  dayNumber(iso: string): string {
    return String(Number(iso.slice(8, 10)));
  }

  isSelected(iso: string): boolean {
    return this.selected.has(iso);
  }

  toggleSelect(cell: { iso: string; inMonth: boolean }, ev: MouseEvent) {
    if (this.isClosedBySalon(cell.iso)) return;

    const iso = cell.iso;

    // SHIFT range select
    if (ev.shiftKey && this.lastClickedIso) {
      this.selectRange(this.lastClickedIso, iso);
    } else {
      if (this.selected.has(iso)) this.selected.delete(iso);
      else this.selected.add(iso);
      this.lastClickedIso = iso;
    }
  }

  private selectRange(a: string, b: string) {
    const start = new Date((a < b ? a : b) + 'T00:00:00');
    const end = new Date((a < b ? b : a) + 'T00:00:00');

    const cur = new Date(start);
    while (cur <= end) {
      const iso = this.toIsoDate(cur);
      if (!this.isClosedBySalon(iso)) {
        this.selected.add(iso);
      }
      cur.setDate(cur.getDate() + 1);
    }
  }

  clearSelection() {
    this.selected.clear();
    this.lastClickedIso = '';
  }

  applyBulk() {
    if (!this.employeeId || this.selected.size === 0) return;
    if (!confirm(`Primeni smenu "${this.bulkShift}" na ${this.selected.size} dan(a)?`)) return;

    this.saving = true;
    const empId = this.employeeId;
    const dates = Array.from(this.selected);

    const reqs = dates.map(d => this.overridesApi.set(empId, d, this.bulkShift));

    import('rxjs').then(rx => {
      rx.forkJoin(reqs).subscribe({
        next: () => {
          dates.forEach(d => (this.overrides[d] = this.bulkShift));
          this.saving = false;
          this.clearSelection();
        },
        error: () => (this.saving = false)
      });
    });
  }

  resetBulk() {
    if (!this.employeeId || this.selected.size === 0) return;
    if (!confirm(`Resetuj smene na ${this.selected.size} dan(a) na podrazumevani šablon?`)) return;

    this.saving = true;
    const empId = this.employeeId;
    const dates = Array.from(this.selected);

    const reqs = dates.map(d => this.overridesApi.delete(empId, d));

    import('rxjs').then(rx => {
      rx.forkJoin(reqs).subscribe({
        next: () => {
          dates.forEach(d => delete this.overrides[d]);
          this.saving = false;
          this.clearSelection();
        },
        error: () => (this.saving = false)
      });
    });
  }
}
