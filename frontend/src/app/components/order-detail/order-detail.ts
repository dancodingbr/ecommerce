import { Component, inject, signal } from '@angular/core';
import { DatePipe, CurrencyPipe } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { OrderService } from '../../services/order-service';
import { OrderDetail } from '../../interfaces/order-detail';

@Component({
  selector: 'app-order-detail',
  imports: [DatePipe, CurrencyPipe, RouterLink],
  templateUrl: './order-detail.html',
})
export class OrderDetailComponent {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private orderService = inject(OrderService);

  protected order = signal<OrderDetail | null>(null);
  protected isLoading = signal(true);
  protected error = signal<string | null>(null);

  constructor() {
    const orderId = this.route.snapshot.paramMap.get('orderId')!;
    this.orderService.getOrderDetail(orderId).subscribe({
      next: (order) => {
        this.order.set(order);
        this.isLoading.set(false);
      },
      error: () => {
        this.error.set('Unable to load order details.');
        this.isLoading.set(false);
      },
    });
  }

  goBack() {
    this.router.navigate(['/dashboard']);
  }
}
