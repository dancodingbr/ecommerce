import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs/internal/Observable';
import { ProductResponse } from '../../interfaces/product-response';
import { ProductService } from '../../services/product-service';


@Component({
  selector: 'app-product-list',
  imports: [CommonModule, RouterLink],
  templateUrl: './product-list.html',
  styleUrl: './product-list.scss',
})
export class ProductList implements OnInit {

  private productService = inject(ProductService);

  products$!: Observable<ProductResponse[]>;

  ngOnInit(): void {
    this.products$ = this.productService.getAvailableProducts();
  }

}
