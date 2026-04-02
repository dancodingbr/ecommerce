import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { Notification } from './notification';

describe('Notification', () => {
  let service: Notification;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideZonelessChangeDetection(), Notification],
    });
    service = TestBed.inject(Notification);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should emit a message when show() is called', (done) => {
    service.message$.subscribe((msg) => {
      if (msg) {
        expect(msg.text).toBe('Hello');
        expect(msg.type).toBe('success');
        done();
      }
    });
    service.show('Hello', 'success');
  });

  it('should clear the message when clear() is called', (done) => {
    const messages: any[] = [];
    service.message$.subscribe((msg) => messages.push(msg));
    service.show('Test', 'info');
    service.clear();
    // After clear, last emission should be null
    setTimeout(() => {
      expect(messages).toContain(null);
      done();
    }, 0);
  });

  it('should default to success type when no type is provided', (done) => {
    service.message$.subscribe((msg) => {
      if (msg) {
        expect(msg.type).toBe('success');
        done();
      }
    });
    service.show('Default type');
  });
});
