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
  cart = signal<any>(null);
  isLoading = signal<boolean>(true);
  
  // Mock User ID (Replace with real Auth later)
  userId = 'user-001';

  ngOnInit(): void {
    this.loadCart();
  }

  loadCart() {
    this.cartService.getCart(this.userId).subscribe({
      next: (data) => {
        this.cart.set(data);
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
    console.log('Remove item:', productId);
    // TODO: Implement Remove Mutation in next task
  }

  updateQuantity(productId: string, qty: number) {
    console.log('Update qty:', productId, qty);
    // TODO: Implement Update Mutation in next task
  }

}
