import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ProductService } from '../../../services/product.service';
import { Product } from '../../../models/product.model';

@Component({
  selector: 'app-product-form',
  templateUrl: './product-form.html',
  styleUrls: ['./product-form.css'],
  standalone: false
})
export class ProductForm implements OnInit {
  id?: string;
  form: FormGroup;
  tab: 'form' | 'history' = 'form';
  deactivatedProducts: Product[] = [];
  loadingHistory = false;
  saving = false;
  errorMessage = '';
  productToHardDelete?: Product;

  constructor(
    private fb: FormBuilder,
    private service: ProductService,
    private route: ActivatedRoute,
    private router: Router
  ) {
    this.form = this.fb.group({
      code: ['', [Validators.required, Validators.maxLength(30)]],
      name: ['', [Validators.required, Validators.minLength(2)]],
      price: [0, [Validators.required, Validators.min(0)]],
      stockQuantity: [0, [Validators.required, Validators.min(0)]],
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.id = idParam;
      this.service.getById(this.id).subscribe({
        next: (p) => this.form.patchValue(p),
        error: (err) => console.error(err),
      });
    } else {
      this.loadDeactivated();
    }
  }

  setTab(t: 'form' | 'history'): void {
    this.tab = t;
    if (t === 'history' && !this.loadingHistory) {
      this.loadDeactivated();
    }
  }

  loadDeactivated(): void {
    this.loadingHistory = true;
    this.service.getDeactivated().subscribe({
      next: (data) => {
        this.deactivatedProducts = data;
        this.loadingHistory = false;
      },
      error: () => {
        this.loadingHistory = false;
      }
    });
  }

  reactivate(product: Product): void {
    if (!product.id) return;
    this.service.reactivate(product.id).subscribe({
      next: () => {
        this.router.navigate(['/products']);
      },
      error: (err) => console.error(err),
    });
  }

  confirmHardDelete(product: Product): void {
    this.productToHardDelete = product;
  }

  cancelHardDelete(): void {
    this.productToHardDelete = undefined;
  }

  hardDelete(): void {
    const id = this.productToHardDelete?.id;
    if (!id) return;
    
    this.service.hardDelete(id).subscribe({
      next: () => {
        this.deactivatedProducts = this.deactivatedProducts.filter(x => x.id !== id);
        this.productToHardDelete = undefined;
      },
      error: (err) => {
        alert('Prvo obrišite sve račune i usluge vezane za ovaj proizvod ukoliko ih ima, inače nećete moći da ga trajno obrišete.');
        console.error(err);
        this.productToHardDelete = undefined;
      }
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload: Product = {
      ...this.form.value,
      price: Number(this.form.value.price),
      stockQuantity: Number(this.form.value.stockQuantity),
    };

    this.saving = true;
    this.errorMessage = '';

    const req = this.id
      ? this.service.update(this.id, payload)
      : this.service.create(payload);

    req.subscribe({
      next: () => {
        this.saving = false;
        this.router.navigate(['/products']);
      },
      error: (err) => {
        this.saving = false;
        this.errorMessage = err?.error?.message || 'Greška pri čuvanju proizvoda (proverite da li šifra već postoji).';
      },
    });
  }

  cancel(): void {
    this.router.navigate(['/products']);
  }

  get f() {
    return this.form.controls;
  }
}
