import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs/internal/Observable';

@Injectable({
  providedIn: 'root',
})
export class CartService {
  
  private apiUrl = 'http://localhost:8084/api/cart';

  private http = inject(HttpClient);
  
  addToCart(userId: string, productId: string, quantity: number): Observable<any> {
    return this.http.post(`${this.apiUrl}/${userId}/items`, {
      productId,
      quantity,
    });
  }
}
