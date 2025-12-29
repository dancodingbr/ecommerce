import { AsyncPipe, CurrencyPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { firstValueFrom } from 'rxjs/internal/firstValueFrom';
import { Observable } from 'rxjs/internal/Observable';
import { ProductResponse } from '../../interfaces/product-response';
import { CartService } from '../../services/cart-service';
import { ProductService } from '../../services/product-service';

@Component({
  selector: 'app-product-details',
  imports: [RouterModule, AsyncPipe, CurrencyPipe, FormsModule],
  templateUrl: './product-details.html',
  styleUrl: './product-details.scss',
})
export class ProductDetails implements OnInit {
  private route = inject(ActivatedRoute);
  private productService = inject(ProductService);
  product$!: Observable<ProductResponse>;

  private cartService = inject(CartService);
  quantity = signal<number>(1);
  isLoading = signal<boolean>(false);
  // Mocking userId until Auth Service integration
  userId = 'user-001';

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.product$ = this.productService.getProductById(id);
    }
  }

  async handleAddToCart() {
    this.isLoading.set(true);

    try {
      const product = await firstValueFrom(this.product$);

      this.cartService.addToCart(this.userId, product.id, this.quantity()).subscribe({
        next: (updatedCart) => {
          console.log('Cart updated:', updatedCart);
          alert('Product added successfully!');
          this.isLoading.set(false);
        },
        error: (err) => {
          console.error('Error adding to cart', err);
          alert(err.error?.message || 'Failed to add product');
          this.isLoading.set(false);
        },
      });
    } catch (err) {
      console.error('Could not get product data', err);
      this.isLoading.set(false);
    }
  }
}
