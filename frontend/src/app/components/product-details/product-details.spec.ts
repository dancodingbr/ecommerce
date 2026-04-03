import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { ActivatedRoute } from '@angular/router';
import { of } from 'rxjs';
import { ProductDetails } from './product-details';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { ProductService } from '../../services/product-service';
import { Notification } from '../../services/notification';
import { ProductResponse } from '../../interfaces/product-response';

describe('ProductDetails', () => {
  let component: ProductDetails;
  let fixture: ComponentFixture<ProductDetails>;
  let productServiceMock: any;
  let cartServiceMock: any;
  let authMock: any;
  let notificationSpy: jasmine.SpyObj<Notification>;

  const mockProduct: ProductResponse = {
    id: 'prod-1',
    name: 'Widget Pro',
    description: 'A great widget',
    price: 29.99,
    stockQuantity: 15,
  };

  beforeEach(async () => {
    productServiceMock = {
      getProductById: jasmine.createSpy('getProductById').and.returnValue(of(mockProduct)),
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
      imports: [ProductDetails],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authMock },
        { provide: CartService, useValue: cartServiceMock },
        { provide: ProductService, useValue: productServiceMock },
        { provide: Notification, useValue: notificationSpy },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { paramMap: { get: (key: string) => 'prod-1' } },
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ProductDetails);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should fetch product by id from route param on init', () => {
    expect(productServiceMock.getProductById).toHaveBeenCalledWith('prod-1');
    expect(component.product$).toBeTruthy();
  });

  it('should call cartService.addToCart when user is logged in', async () => {
    await component.handleAddToCart();
    expect(cartServiceMock.addToCart).toHaveBeenCalledWith('user-1', 'prod-1', 1);
  });

  it('should show success notification after adding product to cart', async () => {
    await component.handleAddToCart();
    expect(notificationSpy.show).toHaveBeenCalledWith('Product added to cart!', 'success');
  });

  it('should not display units available', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('units available');
  });
});
