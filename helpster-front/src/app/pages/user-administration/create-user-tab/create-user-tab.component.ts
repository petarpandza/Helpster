import { CommonModule } from '@angular/common';
import { Component, DestroyRef, inject } from '@angular/core';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { combineLatest } from 'rxjs';
import { debounceTime, distinctUntilChanged, startWith } from 'rxjs/operators';
import { NotificationService } from '../../../services/notification.service';
import { UserService } from '../../../services/user.service';

@Component({
  selector: 'app-create-user-tab',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './create-user-tab.component.html',
  styleUrl: './create-user-tab.component.scss',
})
export class CreateUserTabComponent {
  private readonly destroyRef = inject(DestroyRef);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly userService = inject(UserService);
  private readonly notification = inject(NotificationService);

  isSubmitting = false;
  isCheckingUnique = false;

  readonly createUserForm = this.fb.group({
    firstName: this.fb.control('', [
      Validators.required,
      Validators.maxLength(30),
    ]),
    lastName: this.fb.control('', [
      Validators.required,
      Validators.maxLength(30),
    ]),
    email: this.fb.control('', [
      Validators.required,
      Validators.email,
      Validators.maxLength(255),
    ]),
    username: this.fb.control('', [
      Validators.required,
      Validators.maxLength(255),
    ]),
  });

  constructor() {
    this.setupUniqueChecks();
  }

  submitCreateUser(): void {
    if (this.createUserForm.invalid) {
      this.createUserForm.markAllAsTouched();
      return;
    }

    this.isSubmitting = true;
    const payload = this.createUserForm.getRawValue();
    this.userService.createUser(payload).subscribe({
      next: (res) => {
        this.notification.success(`Created user (db id: ${res.id})`);
        this.isSubmitting = false;
      },
      error: (err) => {
        const body = err?.error;
        if (body?.error === 'USER_ALREADY_EXISTS') {
          if (body.emailTaken) this.addControlError('email', 'taken');
          if (body.usernameTaken) this.addControlError('username', 'taken');
          this.notification.error('Email and/or username already exists.');
        } else if (body?.error === 'VALIDATION_ERROR') {
          this.notification.error(body.message ?? 'Validation error.');
        } else {
          this.notification.error('Failed to create user.');
        }
        this.isSubmitting = false;
      },
    });
  }

  private setupUniqueChecks(): void {
    const email$ = this.createUserForm.controls.email.valueChanges.pipe(
      debounceTime(350),
      distinctUntilChanged(),
      startWith(this.createUserForm.controls.email.value)
    );
    const username$ = this.createUserForm.controls.username.valueChanges.pipe(
      debounceTime(350),
      distinctUntilChanged(),
      startWith(this.createUserForm.controls.username.value)
    );

    combineLatest([email$, username$])
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(([email, username]) => {
        // clear taken errors when fields become empty
        if (!email) this.removeControlError('email', 'taken');
        if (!username) this.removeControlError('username', 'taken');

        // only check when we have something meaningful (and email looks valid)
        const emailCtrl = this.createUserForm.controls.email;
        if (
          email &&
          (emailCtrl.hasError('email') || emailCtrl.hasError('maxlength'))
        )
          return;
        if (!email && !username) return;

        this.isCheckingUnique = true;
        this.userService
          .checkUnique(email ?? undefined, username ?? undefined)
          .subscribe({
            next: (res) => {
              if (email) {
                res.emailTaken
                  ? this.addControlError('email', 'taken')
                  : this.removeControlError('email', 'taken');
              }
              if (username) {
                res.usernameTaken
                  ? this.addControlError('username', 'taken')
                  : this.removeControlError('username', 'taken');
              }
              this.isCheckingUnique = false;
            },
            error: () => {
              // don't block typing if check fails
              this.isCheckingUnique = false;
            },
          });
      });
  }

  private addControlError(
    controlName: 'email' | 'username',
    key: string
  ): void {
    const ctrl = this.createUserForm.controls[controlName];
    ctrl.setErrors({ ...(ctrl.errors ?? {}), [key]: true });
  }

  private removeControlError(
    controlName: 'email' | 'username',
    key: string
  ): void {
    const ctrl = this.createUserForm.controls[controlName];
    if (!ctrl.errors?.[key]) return;
    const { [key]: _, ...rest } = ctrl.errors;
    ctrl.setErrors(Object.keys(rest).length ? rest : null);
  }
}


