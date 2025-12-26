import { Routes } from '@angular/router';

export const routes: Routes = [
    { path: '', loadComponent: () => import('./components/product-list/product-list').then(m => m.ProductList) },
    { path: 'login', loadComponent: () => import('./components/login/login').then(m => m.Login) },
    { path: 'register', loadComponent: () => import('./components/register/register').then(m => m.Register) },
    { path: '**', redirectTo: '' }
];
