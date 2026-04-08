import { inject, Injectable, signal } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { map, Observable } from 'rxjs';
import { OrderDetail } from '../interfaces/order-detail';
import { OrderResponse } from '../interfaces/order-response';
import { OrderSummary } from '../interfaces/order-summary';

const CHECKOUT_MUTATION = gql`
  mutation Checkout($input: CheckoutInput!) {
    checkout(input: $input) {
      orderId
      orderReference
      userEmail
    }
  }
`;

const MY_ORDERS_QUERY = gql`
  query MyOrders {
    myOrders {
      orderId
      orderReference
      orderDate
      status
    }
  }
`;

const ORDER_DETAIL_QUERY = gql`
  query OrderDetail($orderId: ID!) {
    orderDetail(orderId: $orderId) {
      orderId
      orderReference
      orderDate
      status
      total
      items {
        productId
        productName
        imageUrl
        price
        quantity
      }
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

  getMyOrders(): Observable<OrderSummary[]> {
    return this.apollo
      .query<{ myOrders: OrderSummary[] }>({
        query: MY_ORDERS_QUERY,
        fetchPolicy: 'network-only',
      })
      .pipe(map((result) => result.data?.myOrders ?? []));
  }

  getOrderDetail(orderId: string): Observable<OrderDetail> {
    return this.apollo
      .query<{ orderDetail: OrderDetail }>({
        query: ORDER_DETAIL_QUERY,
        variables: { orderId },
        fetchPolicy: 'network-only',
      })
      .pipe(map((result) => result.data?.orderDetail as OrderDetail));
  }
}
