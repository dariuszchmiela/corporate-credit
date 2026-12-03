import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'applications' },
  {
    path: 'applications',
    loadComponent: () =>
      import('./features/applications/application-list.component').then((module) => module.ApplicationListComponent),
  },
  {
    path: 'applications/new',
    loadComponent: () =>
      import('./features/applications/application-create.component').then((module) => module.ApplicationCreateComponent),
  },
  {
    path: 'applications/:id',
    loadComponent: () =>
      import('./features/applications/application-details.component').then((module) => module.ApplicationDetailsComponent),
  },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }
