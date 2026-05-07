import { Routes } from '@angular/router';
import { authGuard } from './guards/auth-guard';
import { Home } from './components/home/home';
import { ProductList } from './components/product-list/product-list';

export const routes: Routes = [
    { path: '', component: Home },
    { path: 'products', component: ProductList },
    { path: 'product/:id', loadComponent: () => import('./components/product-details/product-details').then(m => m.ProductDetails) },
    { path: 'dashboard', loadComponent: () => import('./components/user-dashboard/user-dashboard').then(m => m.UserDashboard), canActivate: [authGuard] },
    { path: 'cart', loadComponent: () => import('./components/cart/cart').then(m => m.Cart), canActivate: [authGuard] },
    { path: 'checkout', loadComponent: () => import('./components/checkout/checkout').then(m => m.Checkout), canActivate: [authGuard] },
    { path: 'order-success', loadComponent: () => import('./components/order-success/order-success').then(m => m.OrderSuccess), canActivate: [authGuard] },
    { path: 'orders/:orderId', loadComponent: () => import('./components/order-detail/order-detail').then(m => m.OrderDetailComponent), canActivate: [authGuard] },
    { path: 'login', loadComponent: () => import('./components/login/login').then(m => m.Login) },
    { path: 'register', loadComponent: () => import('./components/register/register').then(m => m.Register) },
    { path: '**', redirectTo: '' }
];
