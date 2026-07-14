import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { BehaviorSubject, Observable, of } from 'rxjs';
import { catchError, finalize } from 'rxjs/operators';
import { UserResponse } from '../../../core/api/v1';
import { HelpsterConstants } from '../../../helpster.constants';
import { AccessRightsService } from '../../../services/access-rights.service';
import { NotificationService } from '../../../services/notification.service';
import { UserService } from '../../../services/user.service';
import {
  AssignUserProjectsModalComponent,
  AssignUserProjectsModalData,
  AssignUserProjectsModalResult,
} from '../assign-user-projects-modal/assign-user-projects-modal.component';

@Component({
  selector: 'app-users-table',
  standalone: true,
  imports: [CommonModule, MatTooltipModule],
  templateUrl: './users-table.component.html',
  styleUrl: './users-table.component.scss',
})
export class UsersTableComponent implements OnInit {
  private readonly userService = inject(UserService);
  private readonly dialog = inject(MatDialog);
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly notification = inject(NotificationService);

  private readonly usersSubject = new BehaviorSubject<UserResponse[]>([]);
  users$: Observable<UserResponse[]> = this.usersSubject.asObservable();

  isLoading = true;
  deletingIds = new Set<number>();

  readonly canManageProjectAssignments = this.accessRightsService.hasFunctionOnAnyProject(
    HelpsterConstants.FUNCTION_USER_ADMIN,
  );

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.isLoading = true;
    this.userService
      .getAllUsers()
      .pipe(
        catchError(() => {
          this.notification.error('Failed to load users.');
          return of([]);
        }),
        finalize(() => {
          this.isLoading = false;
        }),
      )
      .subscribe((users) => {
        this.usersSubject.next(users);
      });
  }

  fullName(u: UserResponse): string {
    return `${u.firstName ?? ''} ${u.lastName ?? ''}`.trim();
  }

  allocatedProjectsCount(u: UserResponse): number {
    return u.projectsIds?.length ?? 0;
  }

  trackById(_index: number, u: UserResponse): number {
    return u.id!;
  }

  openAssignProjects(u: UserResponse): void {
    if (!this.canManageProjectAssignments) {
      return;
    }

    const dialogRef = this.dialog.open<
      AssignUserProjectsModalComponent,
      AssignUserProjectsModalData,
      AssignUserProjectsModalResult
    >(AssignUserProjectsModalComponent, {
      width: '480px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: { user: u },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.updatedUser) {
        this.updateUserInTable(result.updatedUser);
        this.notification.success(
          `Updated project assignments for user #${result.updatedUser.id}.`,
        );
      }
    });
  }

  deleteUser(u: UserResponse): void {
    const ok = window.confirm(
      `Delete user "${u.username}" (db id: ${u.id})?\n\nThis will delete the user from Keycloak and the database.`,
    );
    if (!ok) return;

    this.deletingIds.add(u.id!);
    this.userService
      .deleteUser(u.id!)
      .pipe(
        finalize(() => {
          this.deletingIds.delete(u.id!);
        }),
      )
      .subscribe({
        next: () => {
          this.notification.success(`Deleted user #${u.id}.`);
          this.reload();
        },
        error: () => {
          this.notification.error(`Failed to delete user #${u.id}.`);
        },
      });
  }

  private updateUserInTable(updatedUser: UserResponse): void {
    const users = this.usersSubject.value.map((user) =>
      user.id === updatedUser.id ? updatedUser : user,
    );
    this.usersSubject.next(users);
  }
}
