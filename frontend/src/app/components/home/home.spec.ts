import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Home } from './home';
import { Auth } from '../../services/auth';
import { CartService } from '../../services/cart-service';
import { ProductService } from '../../services/product-service';
import { Notification } from '../../services/notification';

describe('Home', () => {
  let component: Home;
  let fixture: ComponentFixture<Home>;

  beforeEach(async () => {
    const authMock = {
      currentUser: jasmine.createSpy('currentUser').and.returnValue(null),
      isLoggedIn: jasmine.createSpy('isLoggedIn').and.returnValue(false),
      isLoggedIn$: of(false),
    };

    const productServiceMock = {
      getAvailableProducts: jasmine.createSpy('getAvailableProducts').and.returnValue(of([])),
    };

    const cartServiceMock = {
      cart: jasmine.createSpy('cart').and.returnValue(null),
      addToCart: jasmine.createSpy('addToCart').and.returnValue(of({})),
    };

    const notificationMock = jasmine.createSpyObj('Notification', ['show']);

    await TestBed.configureTestingModule({
      imports: [Home],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authMock },
        { provide: ProductService, useValue: productServiceMock },
        { provide: CartService, useValue: cartServiceMock },
        { provide: Notification, useValue: notificationMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Home);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should expose the current year', () => {
    const currentYear = new Date().getFullYear();
    expect(component.currentYear).toBe(currentYear);
  });
});
