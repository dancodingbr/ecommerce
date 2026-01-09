import { AsyncPipe, CommonModule, CurrencyPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { firstValueFrom } from 'rxjs/internal/firstValueFrom';
import { Observable } from 'rxjs/internal/Observable';
import { ProductResponse } from '../../interfaces/product-response';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { Notification } from '../../services/notification';
import { ProductService } from '../../services/product-service';

@Component({
  selector: 'app-product-details',
  imports: [CommonModule, RouterModule, AsyncPipe, CurrencyPipe, FormsModule],
  templateUrl: './product-details.html',
  styleUrl: './product-details.scss',
})
export class ProductDetails implements OnInit {
  private activatedRoute = inject(ActivatedRoute);
  private router = inject(Router);

  private productService = inject(ProductService);
  product$!: Observable<ProductResponse>;

  private cartService = inject(CartService);
  quantity = signal<number>(1);
  isLoading = signal<boolean>(false);

  // Mock User ID
  authService = inject(Auth);
  userId = this.authService.currentUser()?.id;

  private notificationService = inject(Notification);
  notification$ = this.notificationService.message$;

  ngOnInit(): void {
    const id = this.activatedRoute.snapshot.paramMap.get('id');
    if (id) {
      this.product$ = this.productService.getProductById(id);
    }
  }

  async handleAddToCart() {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }

    this.isLoading.set(true);

    try {
      const product = await firstValueFrom(this.product$);

      this.cartService.addToCart(this.userId, product.id, this.quantity()).subscribe({
        next: (updatedCart) => {
          this.notificationService.show('Product added to cart!', 'success');
          this.isLoading.set(false);
        },
        error: (err) => {
          console.error('Error adding to cart', err);
          this.notificationService.show(err.error?.message || 'Failed to add product.', 'error');
          this.isLoading.set(false);
        },
      });
    } catch (err) {
      console.error('Could not get product data', err);
      this.isLoading.set(false);
    }
  }
}
