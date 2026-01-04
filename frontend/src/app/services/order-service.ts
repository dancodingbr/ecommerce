import { inject, Injectable, signal } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { map, Observable } from 'rxjs';
import { OrderResponse } from '../interfaces/order-response';

const CHECKOUT_MUTATION = gql`
  mutation Checkout($input: CheckoutInput!) {
    checkout(input: $input) {
      orderId
      orderReference
      userEmail
    }
  }
`;

@Injectable({
  providedIn: 'root',
})
export class OrderService {
  private apollo = inject(Apollo);

  // Track loading state globally or locally
  readonly isCheckoutProcessing = signal(false);

  checkout(userId: string): Observable<OrderResponse> {
    return this.apollo
      .mutate<{ checkout: OrderResponse }>({
        mutation: CHECKOUT_MUTATION,
        variables: {
          input: {
            userId: userId,
          }
        },
      })
      .pipe(map((result) => result.data?.checkout as OrderResponse));
  }
}
