import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection, signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { Checkout } from './checkout';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { OrderService } from '../../services/order-service';
import { Notification } from '../../services/notification';
import { CartResponse } from '../../interfaces/cart-response';
import { OrderResponse } from '../../interfaces/order-response';

describe('Checkout', () => {
  let component: Checkout;
  let fixture: ComponentFixture<Checkout>;
  let orderServiceMock: any;
  let cartServiceMock: any;
  let notificationSpy: jasmine.SpyObj<Notification>;

  const mockCart: CartResponse = {
    userId: 'user-1',
    totalPrice: 50,
    items: [{ productId: 'p1', productName: 'Widget', quantity: 2, price: 25 }],
  };

  const mockOrder: OrderResponse = {
    orderId: 'order-1',
    orderReference: 'REF-001',
    userEmail: 'user@example.com',
  };

  beforeEach(async () => {
    const cartState = signal<CartResponse | null>(mockCart);

    cartServiceMock = {
      cart: cartState.asReadonly(),
      refreshCart: jasmine.createSpy('refreshCart').and.returnValue(of(mockCart)),
    };

    orderServiceMock = {
      isCheckoutProcessing: signal(false),
      checkout: jasmine.createSpy('checkout').and.returnValue(of(mockOrder)),
    };

    notificationSpy = jasmine.createSpyObj('Notification', ['show']);

    const authMock = {
      currentUser: jasmine.createSpy('currentUser').and.returnValue({ id: 'user-1' }),
    };

    await TestBed.configureTestingModule({
      imports: [Checkout],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authMock },
        { provide: CartService, useValue: cartServiceMock },
        { provide: OrderService, useValue: orderServiceMock },
        { provide: Notification, useValue: notificationSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Checkout);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should call orderService.checkout when placeOrder() is called', () => {
    component.placeOrder();
    expect(orderServiceMock.checkout).toHaveBeenCalledWith('user-1');
  });

  it('should show error notification when checkout fails', () => {
    orderServiceMock.checkout.and.returnValue(throwError(() => new Error('Server error')));
    component.placeOrder();
    expect(notificationSpy.show).toHaveBeenCalledWith(
      'Failed to place order. Please try again.',
      'error'
    );
  });

  it('should refresh cart after checkout (finalize)', () => {
    component.placeOrder();
    expect(cartServiceMock.refreshCart).toHaveBeenCalled();
  });
});
