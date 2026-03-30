import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Client, Gender } from '../../../models/client.model';
import { ClientsService } from '../../../services/client.service';
import { genderLabel } from '../../../shared/label-maps';

@Component({
  selector: 'app-client-list',
  templateUrl: './client-list.html',
  styleUrls: ['./client-list.css'],
  standalone: false,
})
export class ClientListComponent implements OnInit {

  clients: Client[] = [];
  filteredClients: Client[] = [];
  loading = false;

  historyOpen = false;
  selectedClient: any = undefined;
  
  openHistory(c: Client) {
    this.selectedClient = c;
    this.historyOpen = true;
  }

  closeHistory() {
    this.historyOpen = false;
    this.selectedClient = null;
  }

  // UI state
  q = '';
  genderFilter: Gender | 'ALL' = 'ALL';
  genders: Gender[] = [];

  genderLabel = genderLabel;

  constructor(private service: ClientsService, private router: Router) {}

  ngOnInit(): void {
    this.genders = this.service.getGender();
    this.load();
  }

  load() {
    this.loading = true;
    this.service.getAll().subscribe({
      next: data => {
        this.clients = data ?? [];
        this.applyFilters();
        this.loading = false;
      },
      error: () => {
        alert('Greška pri učitavanju klijenata');
        this.loading = false;
      }
    });
  }

  add() {
    this.router.navigate(['/clients/new']);
  }

  edit(id?: string) {
    if (!id) return;
    this.router.navigate(['/clients', id]);
  }

  remove(id?: string) {
    if (!id) return;
    if (!confirm('Deaktivirati klijenta?')) return;

    this.service.delete(id).subscribe({
      next: () => {
        this.clients = this.clients.filter(c => c.id !== id);
        this.applyFilters();
      },
      error: () => alert('Ne mogu da deaktiviram klijenta')
    });
  }

  onSearchChange(value: string) {
    this.q = value;
    this.applyFilters();
  }

  onGenderChange(value: string) {
    this.genderFilter = (value as any) === 'ALL' ? 'ALL' : (value as Gender);
    this.applyFilters();
  }

  clearFilters() {
    this.q = '';
    this.genderFilter = 'ALL';
    this.applyFilters();
  }

  private applyFilters() {
    const q = (this.q || '').trim().toLowerCase();

    this.filteredClients = this.clients.filter((c) => {
      const matchesGender =
        this.genderFilter === 'ALL' ? true : c.gender === this.genderFilter;

      const hay =
        `${c.firstName ?? ''} ${c.lastName ?? ''} ${c.phoneNumber ?? ''}`.toLowerCase();

      const matchesSearch = q ? hay.includes(q) : true;

      return matchesGender && matchesSearch;
    });
  }
}
