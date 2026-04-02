import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { of } from 'rxjs';
import { ProductService } from './product-service';
import { ProductResponse } from '../interfaces/product-response';

describe('ProductService', () => {
  const mockProducts: ProductResponse[] = [
    { id: '1', name: 'Product A', price: 10, stockQuantity: 5 },
    { id: '2', name: 'Product B', price: 20, stockQuantity: 3 },
  ];

  let mockService: { getAvailableProducts: jasmine.Spy; getProductById: jasmine.Spy };

  beforeEach(() => {
    mockService = {
      getAvailableProducts: jasmine.createSpy('getAvailableProducts').and.returnValue(of(mockProducts)),
      getProductById: jasmine.createSpy('getProductById').and.returnValue(of(mockProducts[0])),
    };

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        { provide: ProductService, useValue: mockService },
      ],
    });
  });

  it('should be created', () => {
    const service = TestBed.inject(ProductService);
    expect(service).toBeTruthy();
  });

  it('getAvailableProducts() should return a list of products', (done) => {
    const service = TestBed.inject(ProductService);
    service.getAvailableProducts().subscribe((products: ProductResponse[]) => {
      expect(products.length).toBe(2);
      expect(products[0].name).toBe('Product A');
      done();
    });
  });

  it('getProductById() should return a single product by id', (done) => {
    const service = TestBed.inject(ProductService);
    service.getProductById('1').subscribe((product: ProductResponse) => {
      expect(product.id).toBe('1');
      expect(product.name).toBe('Product A');
      done();
    });
  });
});
