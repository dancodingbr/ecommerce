import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule],
  templateUrl: './register.html',
  styleUrl: './register.scss',
})
export class Register implements OnInit {
  registerForm!: FormGroup;
  errorMessage = signal<string>('');

  private authService = inject(Auth);
  protected router = inject(Router);
  private fb = inject(FormBuilder);

  ngOnInit(): void {
    this.registerForm = this.fb.group({
      firstName: ['', Validators.required],
      lastName: ['', Validators.required],
      username: ['', Validators.required], // Used as login ID
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  onRegister() {
    this.errorMessage.set('');

    if (this.registerForm.valid) {
      this.authService.register(this.registerForm.value).subscribe({
        next: (res: any) => {
          console.log('User created successfully!', res);
          // Success! Redirect to login
          this.router.navigate(['/login'], { queryParams: { registered: 'true' } });
        },
        error: (err: any) => {
          this.errorMessage.set('Registration failed. Please try again.');
        }
      });
    }
  }

}
