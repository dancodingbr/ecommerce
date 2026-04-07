import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';
import { OrderService } from '../../services/order-service';
import { UserProfileService } from '../../services/user-profile.service';
import { OrderSummary } from '../../interfaces/order-summary';

@Component({
  selector: 'app-user-dashboard',
  imports: [DatePipe],
  templateUrl: './user-dashboard.html',
  styleUrl: './user-dashboard.scss',
})
export class UserDashboard {
  authService = inject(Auth);
  private router = inject(Router);
  private orderService = inject(OrderService);
  private userProfileService = inject(UserProfileService);

  protected orders = signal<OrderSummary[]>([]);
  protected memberSince = signal<string>('');
  protected isLoadingOrders = signal(true);

  constructor() {
    this.userProfileService.getProfile().subscribe({
      next: (profile) => this.memberSince.set(profile?.memberSince ?? ''),
      error: () => {},
    });

    this.orderService.getMyOrders().subscribe({
      next: (orders) => {
        this.orders.set(orders);
        this.isLoadingOrders.set(false);
      },
      error: () => this.isLoadingOrders.set(false),
    });
  }

  logout() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
