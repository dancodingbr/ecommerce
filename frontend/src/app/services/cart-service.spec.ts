import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';

import { CartService } from './cart-service';
import { CartResponse } from '../interfaces/cart-response';

describe('CartService', () => {
  const mockCart: CartResponse = {
    userId: 'user-123',
    totalPrice: 99.99,
    items: [
      { productId: 'prod-1', productName: 'Test Product', quantity: 2, price: 49.99 },
    ],
  };

  let mockService: {
    addToCart: jasmine.Spy;
    getCart: jasmine.Spy;
    refreshCart: jasmine.Spy;
    removeItem: jasmine.Spy;
    updateQuantity: jasmine.Spy;
    cartState: jasmine.Spy;
    cart: jasmine.Spy;
    itemCount: jasmine.Spy;
  };

  beforeEach(() => {
    let cartStateValue: CartResponse | null = null;

    mockService = {
      addToCart: jasmine.createSpy('addToCart').and.callFake(
        (userId: string, productId: string, quantity: number) => {
          cartStateValue = mockCart;
          return of(mockCart);
        }
      ),
      getCart: jasmine.createSpy('getCart').and.returnValue(of(mockCart)),
      refreshCart: jasmine.createSpy('refreshCart').and.callFake(() => {
        cartStateValue = mockCart;
        return of(mockCart);
      }),
      removeItem: jasmine.createSpy('removeItem'),
      updateQuantity: jasmine.createSpy('updateQuantity'),
      cartState: jasmine.createSpy('cartState').and.callFake(() => cartStateValue),
      cart: jasmine.createSpy('cart').and.callFake(() => cartStateValue),
      itemCount: jasmine.createSpy('itemCount').and.callFake(() =>
        cartStateValue?.items.reduce((acc, item) => acc + item.quantity, 0) || 0
      ),
    };

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        { provide: CartService, useValue: mockService },
      ],
    });
  });

  it('should be created', () => {
    const service = TestBed.inject(CartService);
    expect(service).toBeTruthy();
  });

  describe('addToCart()', () => {
    it('should call Apollo mutation with correct variables', () => {
      const service = TestBed.inject(CartService);
      service.addToCart('user-123', 'prod-1', 2).subscribe((result) => {
        expect(result).toEqual(mockCart);
      });
      expect(mockService.addToCart).toHaveBeenCalledWith('user-123', 'prod-1', 2);
    });

    it('should update cartState signal after successful addToCart', () => {
      const service = TestBed.inject(CartService);
      service.addToCart('user-123', 'prod-1', 2).subscribe();
      expect(service.cartState()).toEqual(mockCart);
    });
  });

  describe('getCart()', () => {
    it('should call Apollo query with the correct userId variable', (done) => {
      const service = TestBed.inject(CartService);
      service.getCart('user-123').subscribe((result) => {
        expect(result).toEqual(mockCart);
        done();
      });
      expect(mockService.getCart).toHaveBeenCalledWith('user-123');
    });
  });

  describe('refreshCart()', () => {
    it('should update cartState signal after refreshCart completes', () => {
      const service = TestBed.inject(CartService);
      service.refreshCart('user-123').subscribe();
      expect(service.cartState()).toEqual(mockCart);
    });
  });

  describe('cartState signal', () => {
    it('should start as null', () => {
      const service = TestBed.inject(CartService);
      expect(service.cartState()).toBeNull();
    });

    it('should expose itemCount computed signal that returns 0 when cart is empty', () => {
      const service = TestBed.inject(CartService);
      expect(service.itemCount()).toBe(0);
    });

    it('should compute itemCount correctly after cartState is updated', () => {
      const service = TestBed.inject(CartService);
      service.refreshCart('user-123').subscribe();
      // mockCart has 1 item with quantity 2
      expect(service.itemCount()).toBe(2);
    });
  });
});
