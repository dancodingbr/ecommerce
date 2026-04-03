import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { Login } from './login';
import { Auth } from '../../services/auth';
import { Notification } from '../../services/notification';

describe('Login', () => {
  let component: Login;
  let fixture: ComponentFixture<Login>;
  let authSpy: jasmine.SpyObj<Auth>;
  let notificationSpy: jasmine.SpyObj<Notification>;

  beforeEach(async () => {
    authSpy = jasmine.createSpyObj('Auth', ['login']);
    notificationSpy = jasmine.createSpyObj('Notification', ['show']);

    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        { provide: Auth, useValue: authSpy },
        { provide: Notification, useValue: notificationSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Login);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize loginForm with username and password controls', () => {
    expect(component.loginForm.contains('username')).toBeTrue();
    expect(component.loginForm.contains('password')).toBeTrue();
  });

  it('should not call auth.login when form is invalid', () => {
    component.loginForm.setValue({ username: '', password: '' });
    component.onSubmit();
    expect(authSpy.login).not.toHaveBeenCalled();
  });

  it('should call auth.login with credentials when form is valid', () => {
    authSpy.login.and.returnValue(of({ access_token: 'tok', refresh_token: 'ref' } as any));
    component.loginForm.setValue({ username: 'user1', password: 'pass123' });
    component.onSubmit();
    expect(authSpy.login).toHaveBeenCalledWith('user1', 'pass123');
  });

  it('should show error notification on login failure', () => {
    authSpy.login.and.returnValue(throwError(() => new Error('Unauthorized')));
    component.loginForm.setValue({ username: 'user1', password: 'wrongpass' });
    component.onSubmit();
    expect(notificationSpy.show).toHaveBeenCalledWith(
      'Invalid Credentials. Please try again.',
      'error'
    );
  });
});
