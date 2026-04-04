import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { OrderSuccess } from './order-success';

describe('OrderSuccess', () => {
  let component: OrderSuccess;
  let fixture: ComponentFixture<OrderSuccess>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [OrderSuccess],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(OrderSuccess);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should read orderInfo from window.history.state on init', () => {
    const mockOrder = { orderId: 'order-42', orderReference: 'REF-042' };
    spyOnProperty(window, 'history', 'get').and.returnValue({
      state: { orderResponse: mockOrder },
    } as any);

    const freshFixture = TestBed.createComponent(OrderSuccess);
    const freshComponent = freshFixture.componentInstance;
    freshFixture.detectChanges();

    expect(freshComponent.orderInfo).toEqual(mockOrder);
  });

  it('should have undefined orderInfo when no state is present', () => {
    // Default window.history.state has no orderResponse key
    // component was created in beforeEach without special state
    expect(component.orderInfo).toBeUndefined();
  });

  it('should not display View Receipt button', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('View Receipt');
  });
});
