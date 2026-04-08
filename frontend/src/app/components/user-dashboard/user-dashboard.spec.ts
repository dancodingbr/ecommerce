import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter, Router, RouterLink } from '@angular/router';
import { of, throwError } from 'rxjs';
import { UserDashboard } from './user-dashboard';
import { Auth } from '../../services/auth';
import { OrderService } from '../../services/order-service';
import { UserProfileService } from '../../services/user-profile.service';
import { OrderSummary } from '../../interfaces/order-summary';

describe('UserDashboard', () => {
  let component: UserDashboard;
  let fixture: ComponentFixture<UserDashboard>;
  let authSpy: jasmine.SpyObj<Auth>;
  let orderServiceSpy: jasmine.SpyObj<OrderService>;
  let userProfileServiceSpy: jasmine.SpyObj<UserProfileService>;
  let router: Router;

  function createComponent(
    orders: OrderSummary[] = [],
    memberSince = 'Apr 2026',
  ) {
    authSpy = jasmine.createSpyObj('Auth', ['logout', 'currentUser']);
    authSpy.currentUser.and.returnValue({
      id: 'user-1',
      username: 'john',
      firstName: 'John',
      lastName: 'Doe',
      email: 'john@example.com',
    });

    orderServiceSpy = jasmine.createSpyObj('OrderService', [
      'checkout',
      'getMyOrders',
    ]);
    orderServiceSpy.getMyOrders.and.returnValue(of(orders));

    userProfileServiceSpy = jasmine.createSpyObj('UserProfileService', [
      'getProfile',
    ]);
    userProfileServiceSpy.getProfile.and.returnValue(of({ memberSince }));

    TestBed.configureTestingModule({
      imports: [UserDashboard],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authSpy },
        { provide: OrderService, useValue: orderServiceSpy },
        { provide: UserProfileService, useValue: userProfileServiceSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UserDashboard);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  }

  it('should create', () => {
    createComponent();
    expect(component).toBeTruthy();
  });

  it('should call authService.logout() when logout() is invoked', () => {
    createComponent();
    component.logout();
    expect(authSpy.logout).toHaveBeenCalled();
  });

  it('should navigate to /login after logout', async () => {
    createComponent();
    const navigateSpy = spyOn(router, 'navigate');
    component.logout();
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
  });

  it('should display memberSince from profile service', () => {
    createComponent([], 'Jan 2026');
    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('Jan 2026');
  });

  it('should show empty state when user has no orders', () => {
    createComponent([]);
    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('No orders yet');
  });

  it('should render order rows when orders are returned', () => {
    const orders: OrderSummary[] = [
      {
        orderId: '1',
        orderReference: 'ORD-2026-0000001',
        orderDate: '2026-03-12T10:00:00',
        status: 'DELIVERED',
      },
      {
        orderId: '2',
        orderReference: 'ORD-2026-0000002',
        orderDate: '2026-04-01T09:00:00',
        status: 'DELIVERED',
      },
    ];
    createComponent(orders);
    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).toContain('ORD-2026-0000001');
    expect(el.textContent).toContain('ORD-2026-0000002');
    expect(el.textContent).not.toContain('No orders yet');
  });

  it('should stop loading and show empty state when order fetch fails', () => {
    authSpy = jasmine.createSpyObj('Auth', ['logout', 'currentUser']);
    authSpy.currentUser.and.returnValue({ id: 'user-1', username: 'john' });

    orderServiceSpy = jasmine.createSpyObj('OrderService', [
      'checkout',
      'getMyOrders',
    ]);
    orderServiceSpy.getMyOrders.and.returnValue(throwError(() => new Error('network error')));

    userProfileServiceSpy = jasmine.createSpyObj('UserProfileService', [
      'getProfile',
    ]);
    userProfileServiceSpy.getProfile.and.returnValue(of({ memberSince: '' }));

    TestBed.configureTestingModule({
      imports: [UserDashboard],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authSpy },
        { provide: OrderService, useValue: orderServiceSpy },
        { provide: UserProfileService, useValue: userProfileServiceSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UserDashboard);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.textContent).not.toContain('Loading orders');
    expect(el.textContent).toContain('No orders yet');
  });
});
