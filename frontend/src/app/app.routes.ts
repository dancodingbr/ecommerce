import { Routes } from '@angular/router';

export const routes: Routes = [
    { path: '', loadComponent: () => import('./components/product-list/product-list').then(m => m.ProductList) },
    { path: 'product/:id', loadComponent: () => import('./components/product-details/product-details').then(m => m.ProductDetails) },
    { path: 'cart', loadComponent: () => import('./components/cart/cart').then(m => m.Cart) },
    { path: 'checkout', loadComponent: () => import('./components/checkout/checkout').then(m => m.Checkout) },
    { path: 'order-success', loadComponent: () => import('./components/order-success/order-success').then(m => m.OrderSuccess) },
    { path: 'login', loadComponent: () => import('./components/login/login').then(m => m.Login) },
    { path: 'register', loadComponent: () => import('./components/register/register').then(m => m.Register) },
    { path: '**', redirectTo: '' }
];
