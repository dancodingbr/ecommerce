import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';
import { Notification } from '../../services/notification';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule],
  templateUrl: './register.html',
  styleUrl: './register.scss',
})
export class Register implements OnInit {
  registerForm!: FormGroup;

  private authService = inject(Auth);
  protected router = inject(Router);
  private fb = inject(FormBuilder);
  private notificationService = inject(Notification);

  ngOnInit(): void {
    this.registerForm = this.fb.group({
      firstName: ['', Validators.required],
      lastName: ['', Validators.required],
      username: ['', Validators.required], // Used as login ID
      email: ['', [Validators.required, Validators.email]],
      password: ['', Validators.required],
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
          const fieldErrors: { field: string; message: string }[] = err.error?.errors ?? [];
          let detail: string | null;
          if (fieldErrors.length > 0) {
            detail = fieldErrors.map(e => `The ${e.field} ${e.message}.`).join(' ');
          } else {
            detail = err.error?.detail ?? null;
          }
          const message = detail
            ? `Registration failed. Please try again. Details: ${detail}`
            : 'Registration failed. Please try again.';
          this.notificationService.show(message, 'error');
        },
      });
    }
  }
}
