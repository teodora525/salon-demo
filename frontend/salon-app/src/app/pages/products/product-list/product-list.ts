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

  get filtered(): Product[] {
    const s = this.q.trim().toLowerCase();
    if (!s) return this.products;

    return this.products.filter(p =>
      (p.name ?? '').toLowerCase().includes(s) ||
      (p.code ?? '').toLowerCase().includes(s)
    );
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
