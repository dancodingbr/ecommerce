import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';

export interface ToastMessage {
  text: string;
  type: 'success' | 'error' | 'info';
}

@Injectable({
  providedIn: 'root',
})
export class Notification {

  private messageSource = new BehaviorSubject<ToastMessage | null>(null);
  message$ = this.messageSource.asObservable();

  show(text: string, type: 'success' | 'error' | 'info' = 'success') {
    this.messageSource.next({ text, type });
    // Auto-hide after 4 seconds
    setTimeout(() => this.clear(), 4000);
  }

  clear() {
    this.messageSource.next(null);
  }

}
