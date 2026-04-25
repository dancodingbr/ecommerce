import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Router, RouterModule } from '@angular/router';
import { finalize } from 'rxjs/internal/operators/finalize';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { Notification } from '../../services/notification';
import { OrderService } from '../../services/order-service';

const IDEMPOTENCY_KEY = 'checkout_idempotency_key';

function generateUUID(): string {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID();
  }
  // Fallback: RFC 4122 UUID v4 without Web Crypto dependency
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16);
  });
}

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

  placeOrder() {
    const existing = sessionStorage.getItem(IDEMPOTENCY_KEY);
    const idempotencyKey = existing || generateUUID();
    if (!existing) {
      sessionStorage.setItem(IDEMPOTENCY_KEY, idempotencyKey);
    }

    this.orderService.isCheckoutProcessing.set(true);

    this.orderService
      .checkout(this.userInfo?.id, idempotencyKey)
      .pipe(finalize(() => {
        this.orderService.isCheckoutProcessing.set(false);
        this.cartService.refreshCart(this.userInfo?.id).subscribe();
      }))
      .subscribe({
        next: (result) => {
          sessionStorage.removeItem(IDEMPOTENCY_KEY);
          this.router.navigate(['/order-success'], {
            state: { orderResponse: result },
          });
        },
        error: (err) => {
          console.error('Checkout Error:', err);
          this.notificationService.show('Failed to place order. Please try again.', 'error');
        },
      });
  }

}
