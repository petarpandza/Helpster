import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { ProjectResponse, UserResponse } from '../../../core/api/v1';
import { HelpsterConstants } from '../../../helpster.constants';
import { AccessRightsService } from '../../../services/access-rights.service';
import { NotificationService } from '../../../services/notification.service';
import { ProjectService } from '../../../services/project.service';
import { UserService } from '../../../services/user.service';

export interface AssignUserProjectsModalData {
  user: UserResponse;
}

export interface AssignUserProjectsModalResult {
  updatedUser: UserResponse;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, MatDialogModule],
  templateUrl: './assign-user-projects-modal.component.html',
  styleUrl: './assign-user-projects-modal.component.scss',
})
export class AssignUserProjectsModalComponent implements OnInit {
  protected readonly data = inject<AssignUserProjectsModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef =
    inject(MatDialogRef<AssignUserProjectsModalComponent, AssignUserProjectsModalResult>);
  private readonly userService = inject(UserService);
  private readonly projectService = inject(ProjectService);
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly notification = inject(NotificationService);

  adminProjects: ProjectResponse[] = [];
  checkedByProjectId = new Map<number, boolean>();
  originallyAssigned = new Set<number>();
  isLoadingProjects = false;
  isSubmitting = false;

  ngOnInit(): void {
    const assignedIds = new Set(this.data.user.projectsIds ?? []);
    this.originallyAssigned = new Set(
      [...assignedIds].filter((id) => this.canAdminProject(id)),
    );

    this.isLoadingProjects = true;
    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        this.adminProjects = (projects ?? []).filter((p) =>
          this.canAdminProject(p.id!),
        );
        for (const project of this.adminProjects) {
          const projectId = project.id!;
          this.checkedByProjectId.set(projectId, assignedIds.has(projectId));
        }
        this.isLoadingProjects = false;
      },
      error: (err: unknown) => {
        this.isLoadingProjects = false;
        this.notification.error(this.extractErrorMessage(err, 'Failed to load projects.'));
      },
    });
  }

  isChecked(projectId: number): boolean {
    return this.checkedByProjectId.get(projectId) ?? false;
  }

  toggleProject(projectId: number, checked: boolean): void {
    this.checkedByProjectId.set(projectId, checked);
  }

  onSubmit(): void {
    const selectedProjectIds: number[] = [];
    const deselectedProjectIds: number[] = [];

    for (const project of this.adminProjects) {
      const projectId = project.id!;
      const checked = this.isChecked(projectId);
      const wasAssigned = this.originallyAssigned.has(projectId);

      if (checked && !wasAssigned) {
        selectedProjectIds.push(projectId);
      } else if (!checked && wasAssigned) {
        deselectedProjectIds.push(projectId);
      }
    }

    if (selectedProjectIds.length === 0 && deselectedProjectIds.length === 0) {
      this.notification.warn('No project assignment changes to apply.');
      return;
    }

    this.isSubmitting = true;
    this.userService
      .assignUserToProjects({
        userId: this.data.user.id!,
        selectedProjectIds,
        deselectedProjectIds,
      })
      .subscribe({
        next: (updatedUser) => {
          this.isSubmitting = false;
          this.notification.success('Project assignments updated.');
          this.dialogRef.close({ updatedUser });
        },
        error: (err: unknown) => {
          this.isSubmitting = false;
          this.notification.error(
            this.extractErrorMessage(err, 'Failed to update project assignments.'),
          );
        },
      });
  }

  close(): void {
    this.dialogRef.close();
  }

  private canAdminProject(projectId: number): boolean {
    return this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_USER_ADMIN,
      projectId,
    );
  }

  private extractErrorMessage(err: unknown, fallback: string): string {
    const e = err as { error?: { message?: string }; message?: string };
    return e?.error?.message ?? e?.message ?? fallback;
  }
}
