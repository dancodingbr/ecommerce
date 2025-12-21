import { Component, inject, OnInit } from '@angular/core';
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
  errorMessage: string = '';

  private fb = inject(FormBuilder);
  private authService = inject(Auth);
  private router = inject(Router);

  ngOnInit(): void {
    this.loginForm = this.fb.group({
      username: ['', Validators.required],
      password: ['', Validators.required]
    });
  }

  onSubmit(): void {
    if (this.loginForm.valid) {
      const { username, password } = this.loginForm.value;
      
      this.authService.login(username, password).subscribe({
        next: (res: any) => {
          console.log('Login successful!', res);
          // Navigate to home or dashboard after success
          this.router.navigate(['/']); 
        },
        error: (err: any) => {
          console.error('Login failed', err);
          this.errorMessage = 'Login failed. Please try again.';
        }
      });
    }
  }
  
}
