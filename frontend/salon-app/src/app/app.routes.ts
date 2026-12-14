import { RouterModule, Routes } from '@angular/router';
import { NgModule } from '@angular/core';
import { ClientListComponent } from './pages/clients/client-list/client-list';
import { ClientFormComponent } from './pages/clients/client-form/client-form';
import { EmployeeList } from './pages/employees/employee-list/employee-list';
import { EmployeeForm } from './pages/employees/employee-form/employee-form';
import { ServicesListComponent } from './pages/services/service-list/service-list';
import { ServiceForm } from './pages/services/service-form/service-form';
import { ProductList } from './pages/products/product-list/product-list';
import { ProductForm } from './pages/products/product-form/product-form';
import { ReservationBoard } from './pages/reservations/reservation-board/reservation-board';
import { SalonWorkingTimeComponent } from './pages/settings/salon-working-time/salon-working-time';
import { SalonMonthlyOverview } from './pages/settings/salon-monthly-overview/salon-monthly-overview';
import { SalonProfileComponent } from './pages/settings/salon-profile/salon-profile';
import { ReportsComponent } from './pages/reports/reports';
import { SmsActionComponent } from './pages/sms-action/sms-action';
import { LoginComponent } from './pages/auth/login/login';
import { SuperAdminComponent } from './pages/super-admin/super-admin';
import { authGuard, guestGuard, roleGuard } from './guards/auth.guard';

const MANAGER_ROLES = ['SALON_OWNER', 'MANAGER', 'SUPER_ADMIN'];

const routes: Routes = [
  { path: '', redirectTo: 'reservations', pathMatch: 'full' },

  // Public login page (no public registration — salons are created only by SUPER_ADMIN)
  { path: 'login', component: LoginComponent, canActivate: [guestGuard], data: { hideNavbar: true } },

  // Platform owner (Super Admin) panel
  { path: 'super-admin', component: SuperAdminComponent, canActivate: [roleGuard], data: { roles: ['SUPER_ADMIN'] } },

  // Protected salon workspace routes
  { path: 'clients', component: ClientListComponent, canActivate: [authGuard] },
  { path: 'clients/new', component: ClientFormComponent, canActivate: [authGuard] },
  { path: 'clients/:id', component: ClientFormComponent, canActivate: [authGuard] },
  { path: 'employees', component: EmployeeList, canActivate: [authGuard] },
  { path: 'employees/new', component: EmployeeForm, canActivate: [authGuard, roleGuard], data: { roles: MANAGER_ROLES } },
  { path: 'employees/:id/edit', component: EmployeeForm, canActivate: [authGuard, roleGuard], data: { roles: MANAGER_ROLES } },
  { path: 'services', component: ServicesListComponent, canActivate: [authGuard] },
  { path: 'services/new', component: ServiceForm, canActivate: [authGuard] },
  { path: 'services/:id', component: ServiceForm, canActivate: [authGuard] },
  { path: 'products', component: ProductList, canActivate: [authGuard] },
  { path: 'products/new', component: ProductForm, canActivate: [authGuard] },
  { path: 'products/:id', component: ProductForm, canActivate: [authGuard] },
  { path: 'reservations', component: ReservationBoard, canActivate: [authGuard] },
  { path: 'monthly-overview', component: SalonMonthlyOverview, canActivate: [authGuard] },
  { path: 'working-time', component: SalonWorkingTimeComponent, canActivate: [authGuard] },
  { path: 'reports', component: ReportsComponent, canActivate: [authGuard, roleGuard], data: { roles: MANAGER_ROLES } },
  { path: 'salon-settings', component: SalonProfileComponent, canActivate: [authGuard, roleGuard], data: { roles: MANAGER_ROLES } },

  // Public SMS action pages (no auth)
  { path: 'confirm/:token', component: SmsActionComponent, data: { action: 'confirm', hideNavbar: true } },
  { path: 'cancel/:token', component: SmsActionComponent, data: { action: 'cancel', hideNavbar: true } },

  // Fallback
  { path: '**', redirectTo: 'reservations' },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
