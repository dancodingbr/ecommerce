import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ProductList } from './product-list';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { ProductService } from '../../services/product-service';
import { Notification } from '../../services/notification';
import { ProductResponse } from '../../interfaces/product-response';

describe('ProductList', () => {
  let component: ProductList;
  let fixture: ComponentFixture<ProductList>;
  let productServiceMock: any;
  let cartServiceMock: any;
  let authMock: any;
  let notificationSpy: jasmine.SpyObj<Notification>;

  const mockProducts: ProductResponse[] = [
    { id: '1', name: 'Widget', price: 9.99, stockQuantity: 10 },
    { id: '2', name: 'Gadget', price: 19.99, stockQuantity: 5 },
  ];

  beforeEach(async () => {
    productServiceMock = {
      getAvailableProducts: jasmine.createSpy('getAvailableProducts').and.returnValue(of(mockProducts)),
    };

    cartServiceMock = {
      addToCart: jasmine.createSpy('addToCart').and.returnValue(of({})),
    };

    authMock = {
      currentUser: jasmine.createSpy('currentUser').and.returnValue({ id: 'user-1' }),
      isLoggedIn: jasmine.createSpy('isLoggedIn').and.returnValue(true),
    };

    notificationSpy = jasmine.createSpyObj('Notification', ['show']);

    await TestBed.configureTestingModule({
      imports: [ProductList],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authMock },
        { provide: CartService, useValue: cartServiceMock },
        { provide: ProductService, useValue: productServiceMock },
        { provide: Notification, useValue: notificationSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ProductList);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should load products on init via productService.getAvailableProducts()', () => {
    expect(productServiceMock.getAvailableProducts).toHaveBeenCalled();
    expect(component.products$).toBeTruthy();
  });

  it('should call cartService.addToCart when user is logged in and adds a product', async () => {
    const product = mockProducts[0];
    await component.handleAddToCart(product);
    expect(cartServiceMock.addToCart).toHaveBeenCalledWith('user-1', '1', 1);
  });

  it('should show success notification after adding to cart', async () => {
    await component.handleAddToCart(mockProducts[0]);
    expect(notificationSpy.show).toHaveBeenCalledWith('Product added to cart!', 'success');
  });
});
