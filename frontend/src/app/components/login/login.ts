import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login implements OnInit {
  loginForm!: FormGroup;
  successMessage = signal<string>('');
  errorMessage = signal<string>('');

  private fb = inject(FormBuilder);
  private authService = inject(Auth);
  protected router = inject(Router);

  ngOnInit(): void {
    this.loginForm = this.fb.group({
      username: ['', Validators.required],
      password: ['', Validators.required]
    });
  }

  onSubmit(): void {
    this.successMessage.set('');
    this.errorMessage.set('');

    if (this.loginForm.valid) {
      const { username, password } = this.loginForm.value;
      
      this.authService.login(username, password).subscribe({
        next: (res: any) => {
          console.log('Login successful!', res);
          this.successMessage.set('Login successful!');
          // Navigate to home or dashboard after success
          this.router.navigate(['/']); 
        },
        error: (err: any) => {
          console.error('Login failed', err);
          this.errorMessage.set('Invalid Credentials. Please try again.');
        }
      });
    }
  }
  
}
