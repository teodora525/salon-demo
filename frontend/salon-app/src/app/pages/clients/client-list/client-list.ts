import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Client } from '../../../models/client.model';
import {ClientsService} from '../../../services/client.service';

@Component({
  selector: 'app-client-list',
  templateUrl: './client-list.html',
  styleUrls: ['./client-list.css'],
  standalone: false
})
export class ClientListComponent implements OnInit {

  clients: Client[] = [];
  loading = false;

  constructor(private service: ClientsService, private router: Router) {}

  ngOnInit(): void {
    this.load();
  }

  load() {
    this.loading = true;
    this.service.getAll().subscribe({
      next: data => { this.clients = data; this.loading = false; },
      error: () => { alert('Greška pri učitavanju klijenata'); this.loading = false; }
    });
  }

  add() {
    this.router.navigate(['/clients/new']);
  }

  edit(id?: number) {
    if (!id) return;
    this.router.navigate([`/clients/${id}/edit`]);
  }

  remove(id?: number) {
    if (!id) return;
    if (!confirm('Obrisati klijenta?')) return;

    this.service.delete(id).subscribe({
      next: () => this.load(),
      error: () => alert('Ne mogu da obrišem klijenta')
    });
  }
}
