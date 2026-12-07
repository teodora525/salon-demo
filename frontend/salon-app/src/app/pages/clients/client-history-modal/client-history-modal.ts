import { Component, EventEmitter, Input, OnChanges, Output } from '@angular/core';
import { ClientHistoryItemDto } from '../../../models/client-history-item.model';
import { ClientsService } from '../../../services/client.service';

export interface ClientMini {
  id: string;
  firstName?: string | null;
  lastName?: string | null;
  phoneNumber?: string | null;
  hairdresserNotes?: string | null;
}

@Component({
  selector: 'app-client-history-modal',
  templateUrl: './client-history-modal.html',
  styleUrls: ['./client-history-modal.css'],
  standalone: false
})
export class ClientHistoryModalComponent implements OnChanges {
  @Input() open = false;
  @Input() client!: ClientMini;

  @Output() close = new EventEmitter<void>();

  loading = false;
  error: string | null = null;

  // filteri
  type: 'ALL' | 'SERVICE' | 'PRODUCT' = 'ALL';


  items: ClientHistoryItemDto[] = [];

  constructor(private clientsService: ClientsService) {}

  ngOnChanges(): void {
    if (this.open && this.client?.id) {
      this.type = 'ALL';
      this.load();
    }
  }

  typeLabel(itemType: string): string {
    return itemType === 'PRODUCT' ? 'Proizvod' : 'Usluga';
  }

  load(): void {
  if (!this.client?.id) return;

  this.loading = true;
  this.error = null;

  this.clientsService.getClientHistory(this.client.id, this.type).subscribe({
    next: (data) => {
      this.items = data ?? [];
      this.loading = false;
    },
    error: (e) => {
      this.error = e?.message || 'Greška pri učitavanju istorije.';
      this.loading = false;
    }
  });
}


  onBackdrop(e: MouseEvent) {
    // klik na pozadinu zatvara
    this.close.emit();
  }

  stop(e: MouseEvent) {
    e.stopPropagation();
  }

  fullEmployee(it: ClientHistoryItemDto): string {
    return it.employeeName || '—';
  }

  fmtMoney(x: number | null | undefined): string {
    if (x === null || x === undefined) return '—';
    // bez valutnih komplikacija ovde; ti možeš ubaciti RSD/EUR posle
    return new Intl.NumberFormat('sr-RS', { maximumFractionDigits: 2 }).format(x);
  }

  badgeClassStatus(status: string): string {
    const s = (status || '').toUpperCase();
    if (s === 'COMPLETED') return 'b ok';
    if (s === 'SCHEDULED') return 'b info';
    if (s === 'CANCELLED') return 'b bad';
    if (s === 'NO_SHOW') return 'b warn';
    return 'b';
  }

  badgeClassPaid(paid: boolean): string {
    return paid ? 'b ok' : 'b warn';
  }
}
