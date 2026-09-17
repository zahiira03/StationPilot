import { Routes } from '@angular/router';

import { authGuard } from './core/auth/auth.guard';
import { roleGuard } from './core/auth/role.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login/login').then(
        (component) => component.Login
      )
  },
  {
    path: 'change-password',
    canActivate: [authGuard],
    loadComponent: () =>
      import(
        './features/auth/change-password/change-password'
      ).then(
        (component) => component.ChangePassword
      )
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () =>
      import(
        './shared/layouts/admin-layout/admin-layout'
      ).then(
        (component) => component.AdminLayout
      ),
    children: [
      {
        path: 'dashboard',
        loadComponent: () =>
          import(
            './features/dashboard/pages/dashboard/dashboard'
          ).then(
            (component) => component.Dashboard
          )
      },
      {
        path: 'stations/new',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/stations/pages/station-form/station-form'
          ).then(
            (component) => component.StationForm
          )
      },
      {
        path: 'stations/:stationId/edit',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/stations/pages/station-form/station-form'
          ).then(
            (component) => component.StationForm
          )
      },
      {
        path: 'operations/distributions',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'OPERATOR'] },
        loadComponent: () =>
          import('./features/fuel-transactions/pages/fuel-distribution/fuel-distribution').then(
            (component) => component.FuelDistribution
          )
      },
      {
        path: 'caisse/carburant',
        canActivate: [roleGuard],
        data: { roles: ['CASHIER'] },
        loadComponent: () =>
          import('./features/fuel-transactions/pages/fuel-payment/fuel-payment').then(
            (component) => component.FuelPayment
          )
      },
      {
        path: 'caisse/boutique',
        canActivate: [roleGuard],
        data: { roles: ['CASHIER'] },
        loadComponent: () =>
          import('./features/shop/pages/shop-pos/shop-pos').then((component) => component.ShopPos)
      },
      {
        path: 'boutique/produits',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/shop/pages/product-management/product-management').then(
            (component) => component.ProductManagement
          )
      },
      {
        path: 'carburants',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/grades/pages/grade-management/grade-management').then(
            (component) => component.GradeManagement
          )
      },
      {
        path: 'pompes',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/pumps/pages/pump-list/pump-list').then(
            (component) => component.PumpList
          )
      },
      {
        path: 'utilisateurs',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/users/pages/user-management/user-management').then(
            (component) => component.UserManagement
          )
      },
      {
        path: 'stations/:stationId/pumps/:pumpId/nozzles/new',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/nozzles/pages/nozzle-form/nozzle-form'
          ).then(
            (component) => component.NozzleForm
          )
      },
      {
        path: 'stations/:stationId/pumps/:pumpId/nozzles/:nozzleId/edit',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/nozzles/pages/nozzle-form/nozzle-form'
          ).then(
            (component) => component.NozzleForm
          )
      },
      {
        path: 'stations/:stationId/pumps/:pumpId/nozzles',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/nozzles/pages/nozzle-list/nozzle-list'
          ).then(
            (component) => component.NozzleList
          )
      },
      {
        path: 'stations/:stationId/pumps/new',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/pumps/pages/pump-form/pump-form'
          ).then(
            (component) => component.PumpForm
          )
      },
      {
        path: 'stations/:stationId/pumps/:pumpId/edit',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/pumps/pages/pump-form/pump-form'
          ).then(
            (component) => component.PumpForm
          )
      },
      {
        path: 'stations/:stationId/pumps',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/pumps/pages/pump-list/pump-list'
          ).then(
            (component) => component.PumpList
          )
      },
      {
        path: 'stations',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import(
            './features/stations/pages/station-list/station-list'
          ).then(
            (component) => component.StationList
          )
      },
      {
        path: '',
        pathMatch: 'full',
        redirectTo: 'dashboard'
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];
