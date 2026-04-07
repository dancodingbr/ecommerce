import { computed, inject, Injectable, signal } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { Observable } from 'rxjs/internal/Observable';
import { map } from 'rxjs/internal/operators/map';
import { tap } from 'rxjs/internal/operators/tap';
import { CartResponse } from '../interfaces/cart-response';

// Define the GraphQL Mutations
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

const REMOVE_ITEM_MUTATION = gql`
  mutation RemoveItem($userId: String!, $productId: String!) {
    removeItem(userId: $userId, productId: $productId) {
      userId
      totalPrice
      items {
        productId
        productName
        quantity
        price
        imageUrl
      }
    }
  }
`;

const UPDATE_QUANTITY_MUTATION = gql`
  mutation UpdateQuantity($userId: String!, $productId: String!, $quantity: Int!) {
    updateQuantity(userId: $userId, productId: $productId, quantity: $quantity) {
      userId
      totalPrice
      items {
        productId
        productName
        quantity
        price
        imageUrl
      }
    }
  }
`;

// Define the GraphQL Queries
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
        imageUrl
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
  cartState = signal<CartResponse | null>(null);

  // Expose read-only signals for components
  public cart = this.cartState.asReadonly();

  // Expose a computed signal for the item count
  public itemCount = computed(() => {
    return this.cart()?.items.reduce((acc, item) => acc + item.quantity, 0) || 0;
  });

  addToCart(userId: string, productId: string, quantity: number): Observable<CartResponse> {
    return this.apollo
      .mutate<{ addToCart: CartResponse }>({
        mutation: ADD_TO_CART_MUTATION,
        variables: {
          input: {
            userId,
            productId,
            quantity,
          },
        },
      })
      .pipe(
        tap((result) => {
          if (result.data?.addToCart) {
            this.cartState.set(result.data?.addToCart);
          }
        }),
        map((result) => result.data!.addToCart)
      );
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

  refreshCart(userId: string): Observable<CartResponse> {
    return this.getCart(userId).pipe(
      tap((result: CartResponse) => {
        this.cartState.set(result);
      })
    );
  }

  removeItem(userId: string, productId: string) {
    this.apollo
      .mutate<{ removeItem: CartResponse }>({
        mutation: REMOVE_ITEM_MUTATION,
        variables: { userId, productId },
      })
      .subscribe((result) => {
        if (result.data?.removeItem) {
          this.cartState.set(result.data?.removeItem);
        }
      });
  }

  updateQuantity(userId: string, productId: string, quantity: number) {
    this.apollo
      .mutate<{ updateQuantity: CartResponse }>({
        mutation: UPDATE_QUANTITY_MUTATION,
        variables: { userId, productId, quantity },
      })
      .subscribe((result) => {
        if (result.data?.updateQuantity) {
          this.cartState.set(result.data?.updateQuantity);
        }
      });
  }
}
