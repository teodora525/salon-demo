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

  get filtered(): SalonService[] {
    const s = this.q.trim().toLowerCase();
    if (!s) return this.services;
    return this.services.filter(x =>
      (x.name ?? '').toLowerCase().includes(s) ||
      (x.code ?? '').toLowerCase().includes(s)
    );
  }

  goAdd() {
    this.router.navigate(['/services/new']);
  }

  goEdit(item: SalonService) {
    if (!item.id) return;
    this.router.navigate(['/services', item.id]);
  }

  remove(item: SalonService) {
    if (!item.id) return;

    const ok = confirm(`Deaktivirati uslugu: "${item.name}"?`);
    if (!ok) return;

    this.api.delete(item.id).subscribe({
      next: () => {
        this.services = this.services.filter(x => x.id !== item.id);
      },
      error: () => alert('Ne mogu da deaktiviram uslugu')
    });
  }


  onSearchChange(value: string): void {
    this.q = value;
  }
}
