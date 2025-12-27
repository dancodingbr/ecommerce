import { inject, Injectable } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { Observable } from 'rxjs/internal/Observable';
import { map } from 'rxjs/internal/operators/map';
import { Product } from '../interfaces/product';

// Define the GraphQL Query
const GET_PRODUCTS = gql`
  query GetProducts {
    products {
      id
      name
      price
      description
      stockQuantity
    }
  }
`;

const GET_PRODUCT_BY_ID = gql`
  query GetProduct($id: ID!) {
    productById(id: $id) {
      id
      name
      description
      price
      stockQuantity
      category
    }
  }
`;

@Injectable({
  providedIn: 'root',
})
export class ProductService {
  private apollo = inject(Apollo);

  getAvailableProducts(): Observable<Product[]> {
    return this.apollo
      .watchQuery<{ products: Product[] }>({
        query: GET_PRODUCTS,
        fetchPolicy: 'network-only', // Ensures always get fresh data from the server
      })
      .valueChanges.pipe(map((result) => result.data?.products as Product[]));
  }

  getProductById(id: string): Observable<Product> {
    return this.apollo
      .query<{ productById: Product }>({
        query: GET_PRODUCT_BY_ID,
        variables: { id },
      })
      .pipe(map((result) => result.data?.productById as Product));
  }
}
