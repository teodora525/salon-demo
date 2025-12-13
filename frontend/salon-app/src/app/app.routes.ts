import {RouterModule, Routes} from '@angular/router';
import {NgModule} from '@angular/core';
import {ClientListComponent} from './pages/clients/client-list/client-list';
import {ClientFormComponent} from './pages/clients/client-form/client-form';

const routes: Routes = [
  { path: '', redirectTo: 'clients', pathMatch: 'full' },
  { path: 'clients', component: ClientListComponent },
  { path: 'clients/new', component: ClientFormComponent },
  { path: 'clients/:id/edit', component: ClientListComponent },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
