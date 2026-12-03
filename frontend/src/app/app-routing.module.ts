import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

import { authGuard } from './core/auth/auth.guard';
import { roleGuard } from './core/auth/role.guard';

const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./features/login/login.component').then((module) => module.LoginComponent),
  },
  { path: '', pathMatch: 'full', redirectTo: 'applications' },
  {
    path: 'applications',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/applications/application-list.component').then((module) => module.ApplicationListComponent),
  },
  {
    path: 'applications/new',
    canActivate: [authGuard, roleGuard],
    data: { role: 'ANALYST' },
    loadComponent: () =>
      import('./features/applications/application-create.component').then((module) => module.ApplicationCreateComponent),
  },
  {
    path: 'applications/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/applications/application-details.component').then((module) => module.ApplicationDetailsComponent),
  },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }
