import { Routes } from '@angular/router';

import { authGuard } from './core/auth/auth.guard';
import { dashboardGuard, roleGuard } from './core/auth/role.guard';

export const routes: Routes = [
  {path:'initialisation',loadComponent:()=>import('./features/bootstrap/bootstrap').then(c=>c.Bootstrap)},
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
    path: 'caisse',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['CASHIER'] },
    loadComponent: () =>
      import('./shared/layouts/cashier-layout/cashier-layout').then(
        (component) => component.CashierLayout
      ),
    children: [
      {
        path: '',
        loadComponent: () => import('./features/shop/pages/shop-pos/shop-pos').then((component) => component.ShopPos)
      },
      {
        path: 'carburant',
        data: { initialTab: 'FUEL' },
        loadComponent: () => import('./features/shop/pages/shop-pos/shop-pos').then((component) => component.ShopPos)
      },
      {
        path: 'boutique',
        loadComponent: () => import('./features/shop/pages/shop-pos/shop-pos').then((component) => component.ShopPos)
      }
    ]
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
      ...([
        ['fournisseurs', 'suppliers', ['ADMIN', 'OPERATOR']],
        ['receptions', 'receipts', ['ADMIN', 'OPERATOR']],
        ['mouvements', 'movements', ['ADMIN']],
        ['releves', 'measures', ['ADMIN', 'OPERATOR']],
        ['alertes', 'alerts', ['ADMIN', 'OPERATOR']]
      ] as const).map(([path, section, roles]) => ({
        path: `approvisionnement/${path}`,
        canActivate: [roleGuard],
        data: { section, roles: [...roles] },
        loadComponent: () => import('./features/supply/supply').then(component => component.Supply)
      })),
      {path:'audit',canActivate:[roleGuard],data:{roles:['ADMIN']},loadComponent:()=>import('./features/audit/audit').then(c=>c.Audit)},
      {
        path: 'configuration',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () => import('./features/configuration/configuration').then(component => component.Configuration)
      },
      {
        path: 'dashboard',
        canActivate: [dashboardGuard],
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
        path: 'boutique/produits',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/shop/pages/product-management/product-management').then(
            (component) => component.ProductManagement
          )
      },
      { path: 'carburants', redirectTo: 'configuration', pathMatch: 'full' },
      { path: 'pompes', redirectTo: 'configuration', pathMatch: 'full' },
      {
        path: 'utilisateurs',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] },
        loadComponent: () =>
          import('./features/users/pages/user-management/user-management').then(
            (component) => component.UserManagement
          )
      },
      { path: 'stations/:stationId/pumps/:pumpId/nozzles/new', redirectTo: ({ params }) => '/configuration?stationId=' + params['stationId'] },
      { path: 'stations/:stationId/pumps/:pumpId/nozzles/:nozzleId/edit', redirectTo: ({ params }) => '/configuration?stationId=' + params['stationId'] },
      { path: 'stations/:stationId/pumps/:pumpId/nozzles', redirectTo: ({ params }) => '/configuration?stationId=' + params['stationId'] },
      { path: 'stations/:stationId/pumps/new', redirectTo: ({ params }) => '/configuration?stationId=' + params['stationId'] },
      { path: 'stations/:stationId/pumps/:pumpId/edit', redirectTo: ({ params }) => '/configuration?stationId=' + params['stationId'] },
      { path: 'stations/:stationId/pumps', redirectTo: ({ params }) => '/configuration?stationId=' + params['stationId'] },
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
