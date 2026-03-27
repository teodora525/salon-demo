import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { SalonHoursApiService } from '../../../services/salon-hours.service';
import { SalonSettingsService } from '../../../services/salon-settings.service';
import { EmployeeService } from '../../../services/employee.service';
import { ShiftsApiService } from '../../../services/shifts.service';
import { AdminShiftService } from '../../../services/admin-shift.service';
import { DayOfWeek, SalonHoursDto, SalonHoursUpsertDto } from '../../../models/salon-hours.model';
import { Employee } from '../../../models/employee.model';

type DayRow = {
  day: DayOfWeek;
  label: string;
  form: FormGroup;
};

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

  maxWorkersShift1 = 3;
  maxWorkersShift2 = 3;

  days: DayRow[] = [];
  timeOptions: string[] = [];

  employees: Employee[] = [];
  assignments: { [day: string]: { [empId: string]: string } } = {};

  private order: DayOfWeek[] = ['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY'];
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
    private settingsService: SalonSettingsService,
    private empApi: EmployeeService,
    private shiftsApi: ShiftsApiService,
    private adminShiftService: AdminShiftService
  ) {}

  ngOnInit(): void {
    for (let h = 0; h < 24; h++) {
      for (let m = 0; m < 60; m += 15) {
        this.timeOptions.push(`${h.toString().padStart(2,'0')}:${m.toString().padStart(2,'0')}`);
      }
    }

    this.days = this.order.map(day => {
      const form = this.fb.group({
        open: [true],
        firstShiftEnabled:  [true],
        firstShiftStart:    ['08:00', Validators.required],
        firstShiftEnd:      ['14:00', Validators.required],
        secondShiftEnabled: [true],
        secondShiftStart:   ['14:00', Validators.required],
        secondShiftEnd:     ['20:00', Validators.required],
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
      hours:    this.salonHoursApi.getWeekly(),
      emps:     this.empApi.getAll(),
      asg:      this.shiftsApi.getAllAssignments(),
      capacity: this.adminShiftService.getCapacity()
    }).subscribe({
      next: (res: any) => {
        this.maxWorkersShift1 = res.capacity.maxWorkersShift1;
        this.maxWorkersShift2 = res.capacity.maxWorkersShift2;
        this.settingsService.setCapacityCache(res.capacity);

        this.days.forEach(r => {
          const dto = res.hours[r.day] as SalonHoursDto | undefined;
          if (dto) {
            const hasFirst  = !!(dto.firstShiftStart);
            const hasSecond = !!(dto.secondShiftStart);
            r.form.patchValue({
              open:               dto.open,
              firstShiftEnabled:  hasFirst,
              firstShiftStart:    dto.firstShiftStart  ? dto.firstShiftStart.substring(0, 5)  : '08:00',
              firstShiftEnd:      dto.firstShiftEnd    ? dto.firstShiftEnd.substring(0, 5)    : '14:00',
              secondShiftEnabled: hasSecond,
              secondShiftStart:   dto.secondShiftStart ? dto.secondShiftStart.substring(0, 5) : '14:00',
              secondShiftEnd:     dto.secondShiftEnd   ? dto.secondShiftEnd.substring(0, 5)   : '20:00',
              note: (dto as any).note ?? ''
            });
          }
        });

        this.employees = (res.emps as any[]).filter((e: any) => e.role !== 'ADMINISTRATOR');

        this.order.forEach(d => this.assignments[d] = {});
        this.employees.forEach(emp => {
          this.order.forEach(d => { this.assignments[d][emp.id as any] = 'NOT_WORKING'; });
        });
        for (const a of res.asg) {
          if (this.assignments[a.dayOfWeek] && (a.employee || a.employeeId)) {
            const empId = a.employee ? a.employee.id : a.employeeId;
            this.assignments[a.dayOfWeek][empId] = a.shiftType;
          }
        }

        this.refreshOpenDays();
        this.loading = false;
      },
      error: () => {
        this.error = 'Greška pri učitavanju.';
        this.loading = false;
      }
    });
  }

  toggleShift(r: DayRow, ctrl: 'firstShiftEnabled' | 'secondShiftEnabled'): void {
    const isNowEnabled = !r.form.get(ctrl)!.value;
    r.form.get(ctrl)!.setValue(isNowEnabled);

    // Update worker assignments based on shift deactivation
    if (!isNowEnabled && this.assignments[r.day]) {
      const isFirst = ctrl === 'firstShiftEnabled';
      for (const empId of Object.keys(this.assignments[r.day])) {
        const currentShift = this.assignments[r.day][empId];
        
        if (isFirst) {
          if (currentShift === 'BOTH_SHIFT') {
            this.assignments[r.day][empId] = 'SECOND_SHIFT';
          } else if (currentShift === 'FIRST_SHIFT') {
            this.assignments[r.day][empId] = 'NOT_WORKING';
          }
        } else { // It's secondShiftEnabled deactivation
          if (currentShift === 'BOTH_SHIFT') {
            this.assignments[r.day][empId] = 'FIRST_SHIFT';
          } else if (currentShift === 'SECOND_SHIFT') {
            this.assignments[r.day][empId] = 'NOT_WORKING';
          }
        }
      }
    }

    this.refreshOpenDays();
  }

  openDaysList: DayRow[] = [];

  refreshOpenDays(): void {
    // Keep all days visible in the worker assignment table
    this.openDaysList = this.days; 
    this.rebuildShiftOptionsMap();
  }

  shiftOptionsMap: Record<string, { value: string; label: string }[]> = {};

  private rebuildShiftOptionsMap(): void {
    for (const d of this.openDaysList) {
      const hasFirst  = d.form.get('firstShiftEnabled')?.value;
      const hasSecond = d.form.get('secondShiftEnabled')?.value;
      const opts: { value: string; label: string }[] = [{ value: 'NOT_WORKING', label: 'Ne radi' }];
      if (hasFirst)  opts.push({ value: 'FIRST_SHIFT',  label: 'Prva' });
      if (hasSecond) opts.push({ value: 'SECOND_SHIFT', label: 'Druga' });
      if (hasFirst && hasSecond) opts.push({ value: 'BOTH_SHIFT', label: 'Obe' });
      this.shiftOptionsMap[d.day] = opts;
    }
  }

  getAssignment(day: string, empId: any): string {
    return this.assignments[day]?.[empId] || 'NOT_WORKING';
  }

  setAssignment(day: string, empId: any, value: string): void {
    if (!this.assignments[day]) this.assignments[day] = {};
    this.assignments[day][empId] = value;
  }

  applyToAll(fromDay: DayOfWeek): void {
    const src = this.days.find(d => d.day === fromDay);
    if (!src) return;
    const v = src.form.getRawValue();
    this.days.forEach(d => {
      d.form.patchValue({ ...v });
      this.assignments[d.day] = JSON.parse(JSON.stringify(this.assignments[fromDay]));
    });
    this.refreshOpenDays();
  }

  isShiftOverloaded(day: string, empId: any): boolean {
    const assignment = this.getAssignment(day, empId);
    if (assignment === 'NOT_WORKING') return false;

    const isS1 = assignment === 'FIRST_SHIFT' || assignment === 'BOTH_SHIFT';
    const isS2 = assignment === 'SECOND_SHIFT' || assignment === 'BOTH_SHIFT';

    if (isS1) {
      let count = 0;
      for (const e of this.employees) {
        const a = this.getAssignment(day, e.id);
        if (a === 'FIRST_SHIFT' || a === 'BOTH_SHIFT') count++;
      }
      if (count > this.maxWorkersShift1) return true;
    }

    if (isS2) {
      let count = 0;
      for (const e of this.employees) {
        const a = this.getAssignment(day, e.id);
        if (a === 'SECOND_SHIFT' || a === 'BOTH_SHIFT') count++;
      }
      if (count > this.maxWorkersShift2) return true;
    }

    return false;
  }

  getDayLong(day: DayOfWeek): string {
    return this.labelsLong[day];
  }

  save(): void {
    this.error = null;
    this.success = null;

    for (const r of this.days) {
      const v = r.form.getRawValue();
      if (!v.firstShiftEnabled && !v.secondShiftEnabled) continue;
      if (v.firstShiftEnabled) {
        if (!v.firstShiftStart || !v.firstShiftEnd) {
          this.error = `Popuni vremena prve smene za: ${this.labelsLong[r.day]}`; return;
        }
        if (v.firstShiftStart >= v.firstShiftEnd) {
          this.error = `${this.labelsLong[r.day]}: Prva smena – početak mora biti pre kraja.`; return;
        }
      }
      if (v.secondShiftEnabled) {
        if (!v.secondShiftStart || !v.secondShiftEnd) {
          this.error = `Popuni vremena druge smene za: ${this.labelsLong[r.day]}`; return;
        }
        if (v.secondShiftStart >= v.secondShiftEnd) {
          this.error = `${this.labelsLong[r.day]}: Druga smena – početak mora biti pre kraja.`; return;
        }
      }
      if (v.firstShiftEnabled && v.secondShiftEnabled && v.firstShiftEnd > v.secondShiftStart) {
        this.error = `${this.labelsLong[r.day]}: Smene 1 i 2 se preklapaju.`; return;
      }
    }

    this.saving = true;
    const reqs: any[] = [];

    for (const r of this.days) {
      const v = r.form.getRawValue();
      const dto: SalonHoursUpsertDto = {
        open: !!(v.firstShiftEnabled || v.secondShiftEnabled),
        firstShiftStart:  v.firstShiftEnabled  ? v.firstShiftStart  : null,
        firstShiftEnd:    v.firstShiftEnabled  ? v.firstShiftEnd    : null,
        secondShiftStart: v.secondShiftEnabled ? v.secondShiftStart : null,
        secondShiftEnd:   v.secondShiftEnabled ? v.secondShiftEnd   : null,
        note: v.note ?? null
      };
      reqs.push(this.salonHoursApi.updateWeekly(r.day, dto));
    }

    this.order.forEach(day => {
      this.employees.forEach(emp => {
        const shiftType = this.assignments[day]?.[emp.id as any] || 'NOT_WORKING';
        reqs.push(this.shiftsApi.setShift(emp.id as any, day, shiftType as any));
      });
    });

    reqs.push(this.adminShiftService.saveCapacity({
      maxWorkersShift1: this.maxWorkersShift1,
      maxWorkersShift2: this.maxWorkersShift2
    }));

    forkJoin(reqs).subscribe({
      next: () => {
        this.settingsService.setCapacityCache({
          maxWorkersShift1: this.maxWorkersShift1,
          maxWorkersShift2: this.maxWorkersShift2
        });
        this.success = 'Sve je uspešno sačuvano.';
        setTimeout(() => this.success = null, 10000);
        this.saving = false;
      },
      error: () => {
        this.error = 'Došlo je do greške pri čuvanju.';
        this.saving = false;
      }
    });
  }
}
