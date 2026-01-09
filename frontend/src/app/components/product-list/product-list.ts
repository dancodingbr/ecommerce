import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs/internal/Observable';
import { ProductResponse } from '../../interfaces/product-response';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { Notification } from '../../services/notification';
import { ProductService } from '../../services/product-service';

@Component({
  selector: 'app-product-list',
  imports: [CommonModule, RouterLink],
  templateUrl: './product-list.html',
  styleUrl: './product-list.scss',
})
export class ProductList implements OnInit {
  private router = inject(Router);

  private productService = inject(ProductService);

  products$!: Observable<ProductResponse[]>;

  private cartService = inject(CartService);

  // Mock User ID
  authService = inject(Auth);
  userId = this.authService.currentUser()?.id;

  private notificationService = inject(Notification);
  notification$ = this.notificationService.message$;

  ngOnInit(): void {
    this.products$ = this.productService.getAvailableProducts();
  }

  async handleAddToCart(product: ProductResponse) {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }

    this.cartService.addToCart(this.userId, product.id, 1).subscribe({
      next: (updatedCart) => {
        this.notificationService.show('Product added to cart!', 'success');
      },
      error: (err) => {
        console.error('Error adding to cart', err);
        this.notificationService.show(err.error?.message || 'Failed to add product.', 'error');
      },
    });
  }
}
