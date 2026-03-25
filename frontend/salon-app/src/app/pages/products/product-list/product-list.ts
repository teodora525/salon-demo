import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Product } from '../../../models/product.model';
import { ProductService } from '../../../services/product.service';

@Component({
  selector: 'app-product-list',
  templateUrl: './product-list.html',
  styleUrls: ['./product-list.css'],
  standalone: false
})
export class ProductList implements OnInit {
  loading = false;
  products: Product[] = [];
  q = '';

  sortField: keyof Product | '' = '';
  sortDir: 'asc' | 'desc' = 'asc';

  constructor(
    private service: ProductService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.service.getAll().subscribe({
      next: (data) => {
        this.products = data ?? [];
        this.loading = false;
      },
      error: () => (this.loading = false)
    });
  }

  onSearchChange(value: string): void {
    this.q = value;
  }

  sortBy(field: keyof Product): void {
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

  get filtered(): Product[] {
    const s = this.q.trim().toLowerCase();
    let result = this.products;
    
    if (s) {
      result = result.filter(p =>
        (p.name ?? '').toLowerCase().includes(s) ||
        (p.code ?? '').toLowerCase().includes(s)
      );
    }

    if (this.sortField) {
      result = [...result].sort((a, b) => {
        let valA = a[this.sortField as keyof Product] as any;
        let valB = b[this.sortField as keyof Product] as any;

        if (typeof valA === 'string') valA = valA.toLowerCase();
        if (typeof valB === 'string') valB = valB.toLowerCase();

        if (valA < valB) return this.sortDir === 'asc' ? -1 : 1;
        if (valA > valB) return this.sortDir === 'asc' ? 1 : -1;
        return 0;
      });
    }

    return result;
  }

  goAdd(): void {
    this.router.navigate(['/products/new']);
  }

  goEdit(p: Product): void {
    if (!p.id) return;
    this.router.navigate(['/products', p.id]);
  }

  remove(p: Product): void {
    if (!p.id) return;
    if (!confirm(`Deaktivirati proizvod "${p.name}"?`)) return;

    this.service.delete(p.id).subscribe({
      next: () => {
        this.products = this.products.filter(x => x.id !== p.id);
      },
      error: () => alert('Ne mogu da deaktiviram proizvod')
    });
  }

}
