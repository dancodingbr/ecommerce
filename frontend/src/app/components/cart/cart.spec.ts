import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection, signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Cart } from './cart';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { Notification } from '../../services/notification';
import { CartResponse } from '../../interfaces/cart-response';

describe('Cart', () => {
  let component: Cart;
  let fixture: ComponentFixture<Cart>;
  let cartServiceMock: any;
  let notificationSpy: jasmine.SpyObj<Notification>;

  const mockCart: CartResponse = {
    userId: 'user-1',
    totalPrice: 30,
    items: [
      { productId: 'p1', productName: 'Product A', quantity: 2, price: 10 },
      { productId: 'p2', productName: 'Product B', quantity: 1, price: 10 },
    ],
  };

  beforeEach(async () => {
    const cartState = signal<CartResponse | null>(mockCart);

    cartServiceMock = {
      cart: cartState.asReadonly(),
      refreshCart: jasmine.createSpy('refreshCart').and.returnValue(of(mockCart)),
      removeItem: jasmine.createSpy('removeItem'),
      updateQuantity: jasmine.createSpy('updateQuantity'),
    };

    notificationSpy = jasmine.createSpyObj('Notification', ['show']);

    const authMock = {
      currentUser: jasmine.createSpy('currentUser').and.returnValue({ id: 'user-1' }),
    };

    await TestBed.configureTestingModule({
      imports: [Cart],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authMock },
        { provide: CartService, useValue: cartServiceMock },
        { provide: Notification, useValue: notificationSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Cart);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should call refreshCart on init', () => {
    expect(cartServiceMock.refreshCart).toHaveBeenCalled();
  });

  it('should call removeItem on cartService when removeItem() is called', () => {
    component.removeItem('p1');
    expect(cartServiceMock.removeItem).toHaveBeenCalledWith('user-1', 'p1');
  });

  it('should call updateQuantity when quantity > 0', () => {
    component.updateQuantity('p1', 3);
    expect(cartServiceMock.updateQuantity).toHaveBeenCalledWith('user-1', 'p1', 3);
  });

  it('should not call updateQuantity when quantity is 0', () => {
    component.updateQuantity('p1', 0);
    expect(cartServiceMock.updateQuantity).not.toHaveBeenCalled();
  });

  it('should show notification when cart is empty and proceedToCheckout is called', () => {
    const emptyCartState = signal<CartResponse | null>({ userId: 'user-1', items: [], totalPrice: 0 });
    cartServiceMock.cart = emptyCartState.asReadonly();
    (component as any).cartService = cartServiceMock;
    // Re-bind the cart reference
    (component as any).cart = emptyCartState.asReadonly();
    component.proceedToCheckout();
    expect(notificationSpy.show).toHaveBeenCalledWith('Your cart is empty!', 'error');
  });
});
