import { AsyncPipe, NgClass } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';
import { Notification } from '../../services/notification';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, AsyncPipe, NgClass],
  templateUrl: './register.html',
  styleUrl: './register.scss',
})
export class Register implements OnInit {
  registerForm!: FormGroup;

  private authService = inject(Auth);
  protected router = inject(Router);
  private fb = inject(FormBuilder);
  private notificationService = inject(Notification);
  notification$ = this.notificationService.message$;

  ngOnInit(): void {
    this.registerForm = this.fb.group({
      firstName: ['', Validators.required],
      lastName: ['', Validators.required],
      username: ['', Validators.required], // Used as login ID
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
    });
  }

  onRegister() {
    if (this.registerForm.valid) {
      this.authService.register(this.registerForm.value).subscribe({
        next: (res: any) => {
          this.notificationService.show('User created successfully! Login to buy.', 'success');
          this.router.navigate(['/login'], { queryParams: { registered: 'true' } });
        },
        error: (err: any) => {
          const backendMessage = err.error?.message || err.statusText;
          const fullMessage = `Registration failed. Please try again. Details: ${backendMessage}`;
          this.notificationService.show(fullMessage, 'error');
        },
      });
    }
  }
}
