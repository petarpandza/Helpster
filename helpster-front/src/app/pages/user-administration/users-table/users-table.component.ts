import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { Observable, of } from 'rxjs';
import { catchError, finalize, tap } from 'rxjs/operators';
import { UserService } from '../../../services/user.service';
import { UserResponse } from '../../../core/api/v1';

@Component({
  selector: 'app-users-table',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './users-table.component.html',
  styleUrl: './users-table.component.scss',
})
export class UsersTableComponent implements OnInit {
  users$: Observable<UserResponse[]> = of([]);
  isLoading = true;
  loadError: string | null = null;
  lastActionMsg: string | null = null;
  deletingIds = new Set<number>();

  constructor(private userService: UserService) {}

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.isLoading = true;
    this.users$ = this.userService.getAllUsers().pipe(
      tap(() => {
        this.loadError = null;
      }),
      catchError(() => {
        this.loadError = 'Failed to load users.';
        return of([]);
      }),
      finalize(() => {
        this.isLoading = false;
      })
    );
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

  deleteUser(u: UserResponse): void {
    this.lastActionMsg = null;

    const ok = window.confirm(
      `Delete user "${u.username}" (db id: ${u.id})?\n\nThis will delete the user from Keycloak and the database.`
    );
    if (!ok) return;

    this.deletingIds.add(u.id!);
    this.userService
      .deleteUser(u.id!)
      .pipe(
        finalize(() => {
          this.deletingIds.delete(u.id!);
        })
      )
      .subscribe({
        next: () => {
          this.lastActionMsg = `Deleted user #${u.id}.`;
          this.reload();
        },
        error: () => {
          this.lastActionMsg = `Failed to delete user #${u.id}.`;
        },
      });
  }
}


