import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule } from '@angular/common/http';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { AppComponent } from './app.component';
import {AppRoutingModule} from './app.routes';
import {ClientListComponent} from './pages/clients/client-list/client-list';
import {ClientFormComponent} from './pages/clients/client-form/client-form';
import {CommonModule} from '@angular/common';
import {Navbar} from './layout/navbar/navbar';
import {EmployeeForm} from './pages/employees/employee-form/employee-form';
import {EmployeeList} from './pages/employees/employee-list/employee-list';
import { ServicesListComponent } from './pages/services/service-list/service-list';
import { ServiceForm } from './pages/services/service-form/service-form';
import {ProductList} from './pages/products/product-list/product-list';
import {ProductForm} from './pages/products/product-form/product-form';


@NgModule({
  declarations: [
    AppComponent,
    ClientListComponent,
    ClientFormComponent,
    EmployeeForm,
    EmployeeList,
    ServicesListComponent,
    ServiceForm,
    ProductList,
    ProductForm,

  ],
  imports: [
    BrowserModule,
    CommonModule,
    HttpClientModule,
    ReactiveFormsModule,
    AppRoutingModule,
    Navbar
  ],
  bootstrap: [AppComponent]
})
export class AppModule {}
