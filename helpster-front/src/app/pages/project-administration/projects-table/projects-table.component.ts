import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { Observable, of } from 'rxjs';
import { catchError, finalize } from 'rxjs/operators';
import {
  ProjectService,
} from '../../../services/project.service';
import { NotificationService } from '../../../services/notification.service';
import { ProjectResponse } from '../../../core/api/v1';
import {
  ProjectFormModalComponent,
  ProjectFormSubmit,
  ProjectModalMode,
} from '../project-form-modal/project-form-modal.component';

@Component({
  selector: 'app-projects-table',
  standalone: true,
  imports: [CommonModule, ProjectFormModalComponent],
  templateUrl: './projects-table.component.html',
  styleUrl: './projects-table.component.scss',
})
export class ProjectsTableComponent implements OnInit {
  private readonly projectService = inject(ProjectService);
  private readonly notification = inject(NotificationService);

  projects$: Observable<ProjectResponse[]> = of([]);
  isLoading = true;
  deletingIds = new Set<number>();

  isCreateModalOpen = false;
  modalMode: ProjectModalMode = 'create';
  editingProject: ProjectResponse | null = null;
  isCreating = false;

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.isLoading = true;
    this.projects$ = this.projectService.getAllProjects().pipe(
      catchError(() => {
        this.notification.error('Failed to load projects.');
        return of([]);
      }),
      finalize(() => {
        this.isLoading = false;
      })
    );
  }

  trackById(_index: number, p: ProjectResponse): number {
    return p.id!;
  }

  editProject(p: ProjectResponse): void {
    this.openEditModal(p);
  }

  openCreateModal(): void {
    this.isCreateModalOpen = true;
    this.modalMode = 'create';
    this.editingProject = null;
  }

  closeCreateModal(): void {
    this.isCreateModalOpen = false;
    this.isCreating = false;
    this.modalMode = 'create';
    this.editingProject = null;
  }

  openEditModal(p: ProjectResponse): void {
    this.isCreateModalOpen = true;
    this.modalMode = 'edit';
    this.editingProject = p;
  }

  saveProject(event: ProjectFormSubmit): void {
    this.isCreating = true;

    if (this.modalMode === 'edit' && event.projectId != null) {
      this.projectService
        .updateProject(event.projectId, event.request)
        .pipe(
          finalize(() => {
            this.isCreating = false;
          })
        )
        .subscribe({
          next: () => {
            this.notification.success(`Updated project #${event.projectId}.`);
            this.closeCreateModal();
            this.reload();
          },
          error: (err: any) => {
            this.notification.error(
              err?.error?.message ?? err?.message ?? 'Failed to save project.'
            );
          },
        });
      return;
    }

    this.projectService
      .createProject(event.request)
      .pipe(
        finalize(() => {
          this.isCreating = false;
        })
      )
      .subscribe({
        next: (res) => {
          this.notification.success(`Created project #${res.id}.`);
          this.closeCreateModal();
          this.reload();
        },
        error: (err: any) => {
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to save project.'
          );
        },
      });
  }

  deleteProject(p: ProjectResponse): void {
    const ok = window.confirm(
      `Delete project "${p.shortName}" (id: ${p.id})?\n\nThis will permanently delete the project.`
    );
    if (!ok) return;

    this.deletingIds.add(p.id!);
    this.projectService
      .deleteProject(p.id!)
      .pipe(
        finalize(() => {
          this.deletingIds.delete(p.id!);
        })
      )
      .subscribe({
        next: () => {
          this.notification.success(`Deleted project #${p.id}.`);
          this.reload();
        },
        error: () => {
          this.notification.error(`Failed to delete project #${p.id}.`);
        },
      });
  }

}
