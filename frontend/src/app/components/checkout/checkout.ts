import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Router, RouterModule } from '@angular/router';
import { finalize } from 'rxjs/internal/operators/finalize';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { Notification } from '../../services/notification';
import { OrderService } from '../../services/order-service';

@Component({
  selector: 'app-checkout',
  imports: [CommonModule, RouterModule],
  templateUrl: './checkout.html',
  styleUrl: './checkout.scss',
})
export class Checkout {
  private authService = inject(Auth);
  userInfo = this.authService.currentUser();

  private router = inject(Router);
  paymentMethod = signal('cc');

  private cartService = inject(CartService);
  cart = this.cartService.cart;

  orderService = inject(OrderService);

  private notificationService = inject(Notification);
  notification$ = this.notificationService.message$;

  placeOrder() {
    this.orderService.isCheckoutProcessing.set(true);

    this.orderService
      .checkout(this.userInfo?.id)
//      .pipe(finalize(() => this.orderService.isCheckoutProcessing.set(false)))
      .pipe(finalize(() => {
        this.orderService.isCheckoutProcessing.set(false);
        this.cartService.refreshCart(this.userInfo?.id).subscribe();
      }))
      .subscribe({
        next: (result) => {
          this.router.navigate(['/order-success'], {
            state: { orderResponse: result },
          });
//          this.orderService.isCheckoutProcessing.set(false);
        },
        error: (err) => {
          console.error('Checkout Error:', err);
          this.notificationService.show('Failed to place order. Please try again.', 'error');
//          this.orderService.isCheckoutProcessing.set(false);
        },
      });
  }

}
