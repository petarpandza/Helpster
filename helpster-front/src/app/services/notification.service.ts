import { Injectable } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

type Severity = 'success' | 'info' | 'warn' | 'error';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  constructor(private readonly snackBar: MatSnackBar) {}

  success(message: string): void {
    this.show(message, 'success');
  }

  info(message: string): void {
    this.show(message, 'info');
  }

  warn(message: string): void {
    this.show(message, 'warn');
  }

  error(message: string): void {
    this.show(message, 'error');
  }

  private show(message: string, severity: Severity): void {
    this.snackBar.open(message, '✕', {
      duration: 4000,
      horizontalPosition: 'right',
      verticalPosition: 'bottom',
      panelClass: [`snackbar-${severity}`],
    });
  }
}
