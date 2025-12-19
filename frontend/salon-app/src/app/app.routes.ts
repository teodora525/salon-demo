import {RouterModule, Routes} from '@angular/router';
import {NgModule} from '@angular/core';
import {ClientListComponent} from './pages/clients/client-list/client-list';
import {ClientFormComponent} from './pages/clients/client-form/client-form';
import {EmployeeList} from './pages/employees/employee-list/employee-list';
import {EmployeeForm} from './pages/employees/employee-form/employee-form';
import {ServicesListComponent} from './pages/services/service-list/service-list';
import {ServiceForm} from './pages/services/service-form/service-form';

const routes: Routes = [
  { path: '', redirectTo: 'clients', pathMatch: 'full' },
  { path: 'clients', component: ClientListComponent },
  { path: 'clients/new', component: ClientFormComponent },
  { path: 'clients/:id/edit', component: ClientListComponent },
  { path: 'employees', component: EmployeeList },
  { path: 'employees/new', component: EmployeeForm },
  { path: 'employees/:id/edit', component: EmployeeForm },
  { path: 'services', component: ServicesListComponent },
  { path: 'services/new', component: ServiceForm },
  { path: 'services/:id', component: ServiceForm }




];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
