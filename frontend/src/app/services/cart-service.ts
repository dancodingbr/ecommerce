import { computed, inject, Injectable, signal } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { Observable } from 'rxjs/internal/Observable';
import { map } from 'rxjs/internal/operators/map';
import { CartResponse } from '../interfaces/cart-response';

// Define the GraphQL Mutation
const ADD_TO_CART_MUTATION = gql`
  mutation AddToCart($input: AddToCartInput!) {
    addToCart(input: $input) {
      userId
      items {
        productId
        quantity
      }
    }
  }
`;

// Define the GraphQL Query
const GET_CART_QUERY = gql`
  query GetCart($userId: String!) {
    cart(userId: $userId) {
      userId
      totalPrice
      items {
        productId
        productName
        quantity
        price
      }
    }
  }
`;

@Injectable({
  providedIn: 'root',
})
export class CartService {

  private apollo = inject(Apollo);

  // Create a signal to hold the state
  private cartState = signal<CartResponse | null>(null);

  // Expose read-only signals for components
  public cart = this.cartState.asReadonly();

  // Expose a computed signal for the item count
  public itemCount = computed(() => {
    return this.cart()?.items.reduce((acc, item) => acc + item.quantity, 0) || 0;
  });  

  addToCart(userId: string, productId: string, quantity: number): Observable<any> {
    return this.apollo.mutate({
      mutation: ADD_TO_CART_MUTATION,
      variables: {
        input: {
          userId,
          productId,
          quantity,
        },
      },
    });
  }

  getCart(userId: string): Observable<CartResponse> {
    return this.apollo
      .watchQuery<{ cart: CartResponse }>({
        query: GET_CART_QUERY,
        variables: { userId },
        fetchPolicy: 'network-only',
      })
      .valueChanges.pipe(map((result) => result.data?.cart as CartResponse));
  }

  refreshCart(userId: string) {
    this.getCart(userId).subscribe(result => {
      this.cartState.set(result);
    });
  }

}
