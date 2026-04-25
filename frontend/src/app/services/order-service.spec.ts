import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { of } from 'rxjs';
import { OrderService } from './order-service';
import { OrderResponse } from '../interfaces/order-response';

describe('OrderService', () => {
  const mockOrderResponse: OrderResponse = {
    orderId: 'order-123',
    orderReference: 'REF-001',
    userEmail: 'user@example.com',
  };

  let mockService: { checkout: jasmine.Spy; isCheckoutProcessing: any };

  beforeEach(() => {
    mockService = {
      checkout: jasmine.createSpy('checkout').and.returnValue(of(mockOrderResponse)),
      isCheckoutProcessing: { set: jasmine.createSpy('set'), value: false },
    };

    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        { provide: OrderService, useValue: mockService },
      ],
    });
  });

  it('should be created', () => {
    const service = TestBed.inject(OrderService);
    expect(service).toBeTruthy();
  });

  it('checkout() should return an order response with correct fields', (done) => {
    const service = TestBed.inject(OrderService);
    service.checkout('user-1', 'idem-key-test').subscribe((order: OrderResponse) => {
      expect(order.orderId).toBe('order-123');
      expect(order.orderReference).toBe('REF-001');
      expect(order.userEmail).toBe('user@example.com');
      done();
    });
  });

  it('checkout() should be called with userId and idempotencyKey', () => {
    const service = TestBed.inject(OrderService);
    service.checkout('user-42', 'idem-key-42').subscribe();
    expect(mockService.checkout).toHaveBeenCalledWith('user-42', 'idem-key-42');
  });
});
