import { inject, Injectable } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { Observable } from 'rxjs/internal/Observable';

// Define the GraphQL Mutation
const ADD_TO_CART = gql`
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

@Injectable({
  providedIn: 'root',
})
export class CartService {
  private apollo = inject(Apollo);

  addToCart(userId: string, productId: string, quantity: number): Observable<any> {
    return this.apollo.mutate({
      mutation: ADD_TO_CART,
      variables: {
        input: {
          userId,
          productId,
          quantity,
        },
      },
    });
  }

}
