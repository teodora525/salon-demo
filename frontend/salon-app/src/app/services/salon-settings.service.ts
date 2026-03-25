import { Injectable } from '@angular/core';

// Kept for any legacy callers; new code should use AdminShiftService directly.
export interface ShiftCapacityConfig {
  maxWorkersShift1: number;
  maxWorkersShift2: number;
}

@Injectable({ providedIn: 'root' })
export class SalonSettingsService {
  private cached: ShiftCapacityConfig = { maxWorkersShift1: 3, maxWorkersShift2: 3 };

  /** Set from AdminShiftService after loading — used so legacy components can read it synchronously. */
  setCapacityCache(cfg: ShiftCapacityConfig): void {
    this.cached = cfg;
  }

  getCapacity(): ShiftCapacityConfig {
    return { ...this.cached };
  }
}
