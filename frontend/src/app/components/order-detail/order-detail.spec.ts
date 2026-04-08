import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { ActivatedRoute, provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { OrderDetailComponent } from './order-detail';
import { OrderService } from '../../services/order-service';
import { OrderDetail } from '../../interfaces/order-detail';

const MOCK_ORDER: OrderDetail = {
  orderId: '1',
  orderReference: 'ORD-2026-0000001',
  orderDate: '2026-04-07T10:00:00',
  status: 'DELIVERED',
  total: 19.98,
  items: [
    { productId: 'p1', productName: 'Widget', imageUrl: '', price: 9.99, quantity: 2 },
  ],
};

function buildTestBed(orderServiceSpy: jasmine.SpyObj<OrderService>, orderId = '1') {
  return TestBed.configureTestingModule({
    imports: [OrderDetailComponent],
    providers: [
      provideZonelessChangeDetection(),
      provideRouter([]),
      { provide: OrderService, useValue: orderServiceSpy },
      {
        provide: ActivatedRoute,
        useValue: { snapshot: { paramMap: { get: () => orderId } } },
      },
    ],
  }).compileComponents();
}

describe('OrderDetailComponent', () => {
  let component: OrderDetailComponent;
  let fixture: ComponentFixture<OrderDetailComponent>;
  let orderServiceSpy: jasmine.SpyObj<OrderService>;
  let router: Router;

  describe('when order loads successfully', () => {
    beforeEach(async () => {
      orderServiceSpy = jasmine.createSpyObj('OrderService', ['checkout', 'getMyOrders', 'getOrderDetail']);
      orderServiceSpy.getOrderDetail.and.returnValue(of(MOCK_ORDER));

      await buildTestBed(orderServiceSpy);

      fixture = TestBed.createComponent(OrderDetailComponent);
      component = fixture.componentInstance;
      router = TestBed.inject(Router);
      fixture.detectChanges();
    });

    it('should create', () => {
      expect(component).toBeTruthy();
    });

    it('should display order reference', () => {
      expect(fixture.nativeElement.textContent).toContain('ORD-2026-0000001');
    });

    it('should display item product name', () => {
      expect(fixture.nativeElement.textContent).toContain('Widget');
    });

    it('should display order total', () => {
      expect(fixture.nativeElement.textContent).toContain('19.98');
    });

    it('should navigate to /dashboard when goBack() is called', () => {
      const navigateSpy = spyOn(router, 'navigate');
      component.goBack();
      expect(navigateSpy).toHaveBeenCalledWith(['/dashboard']);
    });
  });

  describe('when order fetch fails', () => {
    beforeEach(async () => {
      orderServiceSpy = jasmine.createSpyObj('OrderService', ['checkout', 'getMyOrders', 'getOrderDetail']);
      orderServiceSpy.getOrderDetail.and.returnValue(throwError(() => new Error('403')));

      await buildTestBed(orderServiceSpy);

      fixture = TestBed.createComponent(OrderDetailComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });

    it('should show error message', () => {
      expect(fixture.nativeElement.textContent).toContain('Unable to load order details');
    });

    it('should not show loading indicator', () => {
      expect(fixture.nativeElement.textContent).not.toContain('Loading order');
    });
  });
});
