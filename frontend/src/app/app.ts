import { Component, inject, OnInit, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Auth } from './services/auth';
import { CartService } from './services/cart-service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App implements OnInit {
  protected readonly title = signal('frontend');

  currentYear: number = new Date().getFullYear();

  private cartService = inject(CartService);

  // Mock User ID
  private authService = inject(Auth);
  userId = this.authService.currentUser().id;

  itemCount = this.cartService.itemCount;

  ngOnInit(): void {
    this.cartService.refreshCart(this.userId).subscribe({
      next: (data) => {},
      error: (err) => console.error('Failed to initialize cart:', err),
    });
  }
}
