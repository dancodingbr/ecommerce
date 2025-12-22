import { AsyncPipe, NgClass } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Auth } from '../../services/auth';
import { Notification } from '../../services/notification';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, AsyncPipe, NgClass],
  templateUrl: './login.html',
  styleUrl: './login.scss',
})
export class Login implements OnInit {
  loginForm!: FormGroup;

  private fb = inject(FormBuilder);
  private authService = inject(Auth);
  protected router = inject(Router);
  private notificationService = inject(Notification);
  notification$ = this.notificationService.message$;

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
          this.notificationService.show('Login successful!', 'success');
          // Navigate to home or dashboard after success
          this.router.navigate(['/']); 
        },
        error: (err: any) => {
          this.notificationService.show('Invalid Credentials. Please try again.', 'error');
        }
      });
    }
  }
  
}
