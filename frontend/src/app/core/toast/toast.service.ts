import { Injectable, signal } from '@angular/core';
import { toProblem } from '../errors/problem';

export interface Toast {
  id: number;
  kind: 'success' | 'error' | 'info';
  message: string;
}

const DURATION = 5000;

@Injectable({ providedIn: 'root' })
export class ToastService {
  private nextId = 0;
  private readonly items = signal<Toast[]>([]);
  readonly toasts = this.items.asReadonly();

  success(message: string): void {
    this.show('success', message);
  }

  info(message: string): void {
    this.show('info', message);
  }

  error(message: string): void {
    this.show('error', message);
  }

  /** Shows the message of a failed request. */
  failure(error: unknown): void {
    this.error(toProblem(error).message);
  }

  dismiss(id: number): void {
    this.items.update((toasts) => toasts.filter((toast) => toast.id !== id));
  }

  private show(kind: Toast['kind'], message: string): void {
    const id = ++this.nextId;
    this.items.update((toasts) => [...toasts, { id, kind, message }]);
    setTimeout(() => this.dismiss(id), DURATION);
  }
}
