import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { Router, RouterModule } from '@angular/router';
import { Auth } from '../../services/auth';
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

  // Mock User ID
  private authService = inject(Auth);
  userId = this.authService.currentUser()?.id;

  private notificationService = inject(Notification);
  notification$ = this.notificationService.message$;

  ngOnInit(): void {
    this.loadCart();
  }

  loadCart() {
    this.isLoading.set(true);
    this.cartService.refreshCart(this.userId).subscribe({
      next: (data) => {
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Failed to load cart', err);
        this.isLoading.set(false);
      },
    });
  }

  // Placeholder for wireframe actions
  removeItem(productId: string) {
    this.cartService.removeItem(this.userId, productId);
  }

  updateQuantity(productId: string, quantity: string) {
    const qty = parseInt(quantity);
    if (qty > 0) {
      this.cartService.updateQuantity(this.userId, productId, qty);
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
