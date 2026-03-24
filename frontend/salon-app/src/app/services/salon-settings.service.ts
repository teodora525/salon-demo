import { Injectable } from '@angular/core';

const STORAGE_KEY = 'salon_shift_config';

export interface ShiftCapacityConfig {
  maxWorkersShift1: number;
  maxWorkersShift2: number;
}

@Injectable({ providedIn: 'root' })
export class SalonSettingsService {

  private defaults: ShiftCapacityConfig = { maxWorkersShift1: 3, maxWorkersShift2: 3 };

  getCapacity(): ShiftCapacityConfig {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) return { ...this.defaults, ...JSON.parse(raw) };
    } catch { /* ignore */ }
    return { ...this.defaults };
  }

  saveCapacity(cfg: ShiftCapacityConfig): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(cfg));
  }
}
