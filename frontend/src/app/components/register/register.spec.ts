import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { Register } from './register';
import { Auth } from '../../services/auth';
import { Notification } from '../../services/notification';

describe('Register', () => {
  let component: Register;
  let fixture: ComponentFixture<Register>;
  let authSpy: jasmine.SpyObj<Auth>;
  let notificationSpy: jasmine.SpyObj<Notification>;

  beforeEach(async () => {
    authSpy = jasmine.createSpyObj('Auth', ['register']);
    notificationSpy = jasmine.createSpyObj('Notification', ['show']);

    await TestBed.configureTestingModule({
      imports: [Register],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authSpy },
        { provide: Notification, useValue: notificationSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Register);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize registerForm with required fields', () => {
    expect(component.registerForm.contains('firstName')).toBeTrue();
    expect(component.registerForm.contains('lastName')).toBeTrue();
    expect(component.registerForm.contains('username')).toBeTrue();
    expect(component.registerForm.contains('email')).toBeTrue();
    expect(component.registerForm.contains('password')).toBeTrue();
  });

  it('should not call auth.register when form is invalid', () => {
    component.registerForm.setValue({
      firstName: '',
      lastName: '',
      username: '',
      email: '',
      password: '',
    });
    component.onRegister();
    expect(authSpy.register).not.toHaveBeenCalled();
  });

  it('should call auth.register with form values when form is valid', () => {
    authSpy.register.and.returnValue(of({}));
    component.registerForm.setValue({
      firstName: 'John',
      lastName: 'Doe',
      username: 'johndoe',
      email: 'john@example.com',
      password: 'secret123',
    });
    component.onRegister();
    expect(authSpy.register).toHaveBeenCalled();
  });

  it('should show field-level validation errors from RFC 9457 errors array', () => {
    authSpy.register.and.returnValue(
      throwError(() => ({
        error: {
          detail: 'Validation failed',
          errors: [{ field: 'password', message: 'size must be between 8 and 100' }],
        },
      }))
    );
    component.registerForm.setValue({
      firstName: 'Jane',
      lastName: 'Doe',
      username: 'jane',
      email: 'jane@example.com',
      password: 'secret123',
    });
    component.onRegister();
    expect(notificationSpy.show).toHaveBeenCalledWith('password: size must be between 8 and 100', 'error');
  });

  it('should fall back to detail message when no field errors are present', () => {
    authSpy.register.and.returnValue(
      throwError(() => ({ error: { detail: 'Username already exists.' } }))
    );
    component.registerForm.setValue({
      firstName: 'Jane',
      lastName: 'Doe',
      username: 'jane',
      email: 'jane@example.com',
      password: 'secret123',
    });
    component.onRegister();
    expect(notificationSpy.show).toHaveBeenCalledWith('Username already exists.', 'error');
  });

  it('should fall back to generic message when error has no detail or errors', () => {
    authSpy.register.and.returnValue(
      throwError(() => ({ error: {} }))
    );
    component.registerForm.setValue({
      firstName: 'Jane',
      lastName: 'Doe',
      username: 'jane',
      email: 'jane@example.com',
      password: 'secret123',
    });
    component.onRegister();
    expect(notificationSpy.show).toHaveBeenCalledWith('Registration failed. Please try again.', 'error');
  });

  it('should require password to be at least 8 characters', () => {
    component.registerForm.get('password')!.setValue('short');
    expect(component.registerForm.get('password')!.valid).toBeFalse();

    component.registerForm.get('password')!.setValue('longenough');
    expect(component.registerForm.get('password')!.valid).toBeTrue();
  });
});
