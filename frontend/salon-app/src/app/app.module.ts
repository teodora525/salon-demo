import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';

import { AuthInterceptor } from './services/auth.interceptor';
import { CacheInterceptor } from './services/http-cache.interceptor';
import { AppComponent } from './app.component';
import { AppRoutingModule } from './app.routes';
import { ClientListComponent } from './pages/clients/client-list/client-list';
import { ClientFormComponent } from './pages/clients/client-form/client-form';
import { Navbar } from './layout/navbar/navbar';
import { EmployeeForm } from './pages/employees/employee-form/employee-form';
import { EmployeeList } from './pages/employees/employee-list/employee-list';
import { ServicesListComponent } from './pages/services/service-list/service-list';
import { ServiceForm } from './pages/services/service-form/service-form';
import { ProductList } from './pages/products/product-list/product-list';
import { ProductForm } from './pages/products/product-form/product-form';
import { ReservationBoard } from './pages/reservations/reservation-board/reservation-board';
import { ShiftSettings } from './pages/settings/shift-settings/shift-settings';
import { ShiftCalendar } from './pages/settings/shift-calendar/shift-calendar';
import { SalonWorkingTimeComponent } from './pages/settings/salon-working-time/salon-working-time';
import { SalonMonthlyOverview } from './pages/settings/salon-monthly-overview/salon-monthly-overview';
import { SalonProfileComponent } from './pages/settings/salon-profile/salon-profile';
import { ClientHistoryModalComponent } from './pages/clients/client-history-modal/client-history-modal';
import { EmployeeVacationModalComponent } from './pages/employees/employee-vacation-modal/employee-vacation-modal';
import { ReportsComponent } from './pages/reports/reports';
import { SmsActionComponent } from './pages/sms-action/sms-action';
import { LoginComponent } from './pages/auth/login/login';
import { SuperAdminComponent } from './pages/super-admin/super-admin';

import { BaseChartDirective, provideCharts, withDefaultRegisterables } from 'ng2-charts';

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
    ReservationBoard,
    ShiftSettings,
    ShiftCalendar,
    SalonWorkingTimeComponent,
    SalonMonthlyOverview,
    SalonProfileComponent,
    ClientHistoryModalComponent,
    EmployeeVacationModalComponent,
    ReportsComponent,
    SmsActionComponent,
    LoginComponent,
    SuperAdminComponent
  ],
  imports: [
    BrowserModule,
    CommonModule,
    HttpClientModule,
    ReactiveFormsModule,
    AppRoutingModule,
    Navbar,
    FormsModule,
    BaseChartDirective
  ],
  providers: [
    provideCharts(withDefaultRegisterables()),
    { provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true },
    { provide: HTTP_INTERCEPTORS, useClass: CacheInterceptor, multi: true }
  ],
  bootstrap: [AppComponent]
})
export class AppModule {}
