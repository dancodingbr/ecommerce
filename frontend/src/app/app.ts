import {
  Component,
  ElementRef,
  HostListener,
  inject,
  OnInit,
  signal,
  ViewChild,
} from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs/internal/operators/filter';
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
  private router = inject(Router);

  // Mock User ID
  authService = inject(Auth);

  itemCount = this.cartService.itemCount;

  // Reference to the profile div specifically
  @ViewChild('profileMenu') profileMenu!: ElementRef;
  isMenuOpen = false;

  constructor() {
    // This watches for every page change and closes the profile menu
    this.router.events.pipe(filter((event) => event instanceof NavigationEnd)).subscribe(() => {
      this.isMenuOpen = false;
    });
  }

  ngOnInit(): void {
    const currentUserId = this.authService.currentUser()?.id;
    if (currentUserId) {
      this.cartService.refreshCart(currentUserId).subscribe({
        next: (data) => {},
        error: (err) => console.error('Failed to initialize cart:', err),
      });
    }
  }

  toggleMenu() {
    this.isMenuOpen = !this.isMenuOpen;
  }

  logout() {
    this.authService.logout();
    this.isMenuOpen = false;
    this.router.navigate(['/']); // Redirect to /products after logout
  }

  // Closes the menu if a click occurs outside the navbar
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent) {
    // If the menu is closed, do nothing
    if (!this.isMenuOpen) return;

    // Check if the click was outside the profileMenu div
    if (this.profileMenu && !this.profileMenu.nativeElement.contains(event.target)) {
      this.isMenuOpen = false;
    }
  }
}
