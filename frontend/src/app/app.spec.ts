import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { App } from './app';
import { Auth } from './services/auth';
import { CartService } from './services/cart-service';
import { Notification } from './services/notification';

describe('App', () => {
  beforeEach(async () => {
    const authMock = {
      currentUser: jasmine.createSpy('currentUser').and.returnValue(null),
      isLoggedIn: jasmine.createSpy('isLoggedIn').and.returnValue(false),
      isLoggedIn$: of(false),
      logout: jasmine.createSpy('logout'),
    };

    const cartMock = {
      itemCount: jasmine.createSpy('itemCount').and.returnValue(0),
      cart: jasmine.createSpy('cart').and.returnValue(null),
      refreshCart: jasmine.createSpy('refreshCart').and.returnValue(of(null)),
    };

    const notificationMock = {
      message$: of(null),
      show: jasmine.createSpy('show'),
      clear: jasmine.createSpy('clear'),
    };

    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authMock },
        { provide: CartService, useValue: cartMock },
        { provide: Notification, useValue: notificationMock },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should have a title signal set to frontend', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect((app as any).title()).toBe('frontend');
  });
});
