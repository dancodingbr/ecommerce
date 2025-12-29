import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterModule } from '@angular/router';
import { CartService } from '../../services/cart-service';

@Component({
  selector: 'app-cart',
  imports: [CommonModule, RouterModule],
  templateUrl: './cart.html',
  styleUrl: './cart.scss',
})
export class Cart implements OnInit {
  
  private cartService = inject(CartService);
  
  // State
  cart = this.cartService.cart;
  isLoading = signal<boolean>(true);
  
  // Mock User ID (Replace with real Auth later)
  userId = 'user-001';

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
      }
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

}
