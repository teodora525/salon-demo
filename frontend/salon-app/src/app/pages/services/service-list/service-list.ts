import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { SalonService } from '../../../models/service.model';
import { ServicesApiService } from '../../../services/service.service';

@Component({
  selector: 'app-service-list',
  templateUrl: './service-list.html',
  styleUrls: ['./service-list.css'],
  standalone: false
})
export class ServicesListComponent implements OnInit {
  loading = false;
  services: SalonService[] = [];
  q = '';

  sortField: keyof SalonService | '' = '';
  sortDir: 'asc' | 'desc' = 'asc';

  serviceToDeactivate?: SalonService;

  constructor(
    private api: ServicesApiService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load() {
    this.loading = true;
    this.api.getAll().subscribe({
      next: (data) => {
        this.services = data ?? [];
        this.loading = false;
      },
      error: () => (this.loading = false)
    });
  }

  onSearchChange(value: string): void {
    this.q = value;
  }

  sortBy(field: keyof SalonService): void {
    if (this.sortField === field) {
      if (this.sortDir === 'asc') {
        this.sortDir = 'desc';
      } else {
        this.sortField = '';
        this.sortDir = 'asc';
      }
    } else {
      this.sortField = field;
      this.sortDir = 'asc';
    }
  }

  get filtered(): SalonService[] {
    const s = this.q.trim().toLowerCase();
    let result = this.services;
    
    if (s) {
      result = result.filter(x =>
        (x.name ?? '').toLowerCase().includes(s) ||
        (x.code ?? '').toLowerCase().includes(s)
      );
    }

    if (this.sortField) {
      result = [...result].sort((a, b) => {
        let valA = a[this.sortField as keyof SalonService] as any;
        let valB = b[this.sortField as keyof SalonService] as any;

        if (typeof valA === 'string') valA = valA.toLowerCase();
        if (typeof valB === 'string') valB = valB.toLowerCase();

        if (valA < valB) return this.sortDir === 'asc' ? -1 : 1;
        if (valA > valB) return this.sortDir === 'asc' ? 1 : -1;
        return 0;
      });
    }

    return result;
  }

  goAdd() {
    this.router.navigate(['/services/new']);
  }

  goEdit(item: SalonService) {
    if (!item.id) return;
    this.router.navigate(['/services', item.id]);
  }

  confirmDeactivate(item: SalonService): void {
    this.serviceToDeactivate = item;
  }

  cancelDeactivate(): void {
    this.serviceToDeactivate = undefined;
  }

  remove() {
    const id = this.serviceToDeactivate?.id;
    if (!id) return;

    this.api.delete(id).subscribe({
      next: () => {
        this.services = this.services.filter(x => x.id !== id);
        this.serviceToDeactivate = undefined;
      },
      error: () => {
        alert('Ne mogu da deaktiviram uslugu');
        this.serviceToDeactivate = undefined;
      }
    });
  }
}
