import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { Router, RouterModule } from '@angular/router';
import { CartService } from '../../services/cart-service';
import { Notification } from '../../services/notification';

@Component({
  selector: 'app-cart',
  imports: [CommonModule, RouterModule],
  templateUrl: './cart.html',
  styleUrl: './cart.scss',
})
export class Cart implements OnInit {
  private cartService = inject(CartService);
  private router = inject(Router);

  // State
  cart = this.cartService.cart;
  isLoading = signal<boolean>(true);

  private notificationService = inject(Notification);

  ngOnInit(): void {
    this.loadCart();
  }

  loadCart() {
    this.isLoading.set(true);
    this.cartService.refreshCart().subscribe({
      next: (data) => {
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Failed to load cart', err);
        this.isLoading.set(false);
      },
    });
  }

  removeItem(productId: string) {
    this.cartService.removeItem(productId);
  }

  updateQuantity(productId: string, quantity: number) {
    if (quantity > 0) {
      this.cartService.updateQuantity(productId, quantity);
    }
  }

  proceedToCheckout() {
    if (this.cart() && this.cart()!.items.length > 0) {
      this.router.navigate(['/checkout']);
    } else {
      this.notificationService.show('Your cart is empty!', 'error');
    }
  }
}
