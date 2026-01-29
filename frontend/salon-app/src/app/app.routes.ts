import {RouterModule, Routes} from '@angular/router';
import {NgModule} from '@angular/core';
import {ClientListComponent} from './pages/clients/client-list/client-list';
import {ClientFormComponent} from './pages/clients/client-form/client-form';
import {EmployeeList} from './pages/employees/employee-list/employee-list';
import {EmployeeForm} from './pages/employees/employee-form/employee-form';
import {ServicesListComponent} from './pages/services/service-list/service-list';
import {ServiceForm} from './pages/services/service-form/service-form';
import {ProductList} from './pages/products/product-list/product-list';
import {ProductForm} from './pages/products/product-form/product-form';
import {ReservationBoard} from './pages/reservations/reservation-board/reservation-board';
import {Settings} from './pages/settings/settings';
import {SalonWorkingTimeComponent} from './pages/settings/salon-working-time/salon-working-time';
import {ReportsComponent} from './pages/reports/reports';

const routes: Routes = [
  { path: '', redirectTo: 'reservations', pathMatch: 'full' },
  { path: 'clients', component: ClientListComponent },
  { path: 'clients/new', component: ClientFormComponent },
  { path: 'clients/:id', component: ClientFormComponent },
  { path: 'employees', component: EmployeeList },
  { path: 'employees/new', component: EmployeeForm },
  { path: 'employees/:id/edit', component: EmployeeForm },
  { path: 'services', component: ServicesListComponent },
  { path: 'services/new', component: ServiceForm },
  { path: 'services/:id', component: ServiceForm },
  { path: 'products', component: ProductList },
  { path: 'products/new', component: ProductForm },
  { path: 'products/:id', component: ProductForm },
  { path: 'reservations', component: ReservationBoard },
  { path: 'settings', component: Settings },
  { path: 'settings/working-time', component: SalonWorkingTimeComponent},
  { path: 'reports', component: ReportsComponent },










];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
