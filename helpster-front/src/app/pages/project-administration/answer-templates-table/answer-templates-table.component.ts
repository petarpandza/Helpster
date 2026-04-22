import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Observable, of } from 'rxjs';
import { catchError, finalize } from 'rxjs/operators';
import {
  AllocatedProjectResponse,
  ProjectService,
} from '../../../services/project.service';
import { AnswerTemplateService } from '../../../services/answer-template.service';
import { NotificationService } from '../../../services/notification.service';
import { ModalComponent } from '../../../ui/modal/modal.component';
import {
  ConfirmModalComponent,
  ConfirmModalData,
} from '../../../ui/confirm-modal/confirm-modal.component';
import { AnswerTemplateResponse } from '../../../core/api/v1';

type ModalMode = 'create' | 'edit';

const STATUS_ACTIVE = 1;
const STATUS_DEACTIVATED = 2;

@Component({
  selector: 'app-answer-templates-table',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ModalComponent],
  templateUrl: './answer-templates-table.component.html',
  styleUrl: './answer-templates-table.component.scss',
})
export class AnswerTemplatesTableComponent implements OnInit {
  isLoading = true;

  projects: AllocatedProjectResponse[] = [];
  selectedProjectId: number | null = null;

  templates$: Observable<AnswerTemplateResponse[]> = of([]);

  togglingIds = new Set<number>();
  deletingIds = new Set<number>();

  modalMode: ModalMode = 'create';
  isModalOpen = false;
  isSaving = false;
  editingTemplateId: number | null = null;

  readonly templateForm = this.fb.group({
    name: this.fb.control('', [Validators.required, Validators.maxLength(100)]),
    content: this.fb.control('', [Validators.required, Validators.maxLength(10000)]),
  });

  constructor(
    private readonly fb: NonNullableFormBuilder,
    private readonly dialog: MatDialog,
    private readonly projectService: ProjectService,
    private readonly templateService: AnswerTemplateService,
    private readonly notification: NotificationService,
  ) {}

  ngOnInit(): void {
    this.loadProjectsAndData();
  }

  get showProjectDropdown(): boolean {
    return this.projects.length >= 2;
  }

  setProject(value: string): void {
    const projectId = Number(value);
    if (!Number.isFinite(projectId) || projectId <= 0) return;
    this.selectedProjectId = projectId;
    this.reload();
  }

  reload(): void {
    if (this.selectedProjectId == null) {
      this.templates$ = of([]);
      this.isLoading = false;
      return;
    }
    this.isLoading = true;
    this.templates$ = this.templateService
      .getTemplatesForProjectAdmin(this.selectedProjectId)
      .pipe(
        catchError(() => {
          this.notification.error('Failed to load answer templates.');
          return of([]);
        }),
        finalize(() => {
          this.isLoading = false;
        })
      );
  }

  trackById(_index: number, t: AnswerTemplateResponse): number {
    return t.id!;
  }

  isActive(t: AnswerTemplateResponse): boolean {
    return t.active === STATUS_ACTIVE;
  }

  statusLabel(t: AnswerTemplateResponse): string {
    return this.isActive(t) ? 'Active' : 'Deactivated';
  }

  contentPreview(content: string | undefined): string {
    if (!content) return '';
    const max = 80;
    return content.length > max ? content.slice(0, max) + '…' : content;
  }

  openCreateModal(): void {
    if (this.selectedProjectId == null) return;
    this.modalMode = 'create';
    this.isModalOpen = true;
    this.editingTemplateId = null;
    this.templateForm.reset({ name: '', content: '' });
    this.templateForm.markAsPristine();
    this.templateForm.markAsUntouched();
  }

  openEditModal(t: AnswerTemplateResponse): void {
    this.modalMode = 'edit';
    this.isModalOpen = true;
    this.editingTemplateId = t.id!;
    this.templateForm.reset({
      name: t.name ?? '',
      content: t.content ?? '',
    });
    this.templateForm.markAsPristine();
    this.templateForm.markAsUntouched();
  }

  closeModal(): void {
    this.isModalOpen = false;
    this.isSaving = false;
    this.editingTemplateId = null;
  }

  submitTemplate(): void {
    if (this.templateForm.invalid) {
      this.templateForm.markAllAsTouched();
      return;
    }
    if (this.selectedProjectId == null) return;

    const name = this.templateForm.controls.name.value;
    const content = this.templateForm.controls.content.value;

    this.isSaving = true;

    if (this.modalMode === 'edit' && this.editingTemplateId != null) {
      this.templateService
        .updateAnswerTemplate({
          id: this.editingTemplateId,
          name,
          content,
          projectId: this.selectedProjectId,
        })
        .pipe(finalize(() => (this.isSaving = false)))
        .subscribe({
          next: () => {
            this.notification.success(`Updated template #${this.editingTemplateId}.`);
            this.closeModal();
            this.reload();
          },
          error: (err: any) => {
            this.notification.error(
              err?.error?.message ?? err?.message ?? 'Failed to update template.');
          },
        });
      return;
    }

    this.templateService
      .createAnswerTemplate({
        name,
        content,
        projectId: this.selectedProjectId,
      })
      .pipe(finalize(() => (this.isSaving = false)))
      .subscribe({
        next: (res) => {
          this.notification.success(`Created template #${res.id}.`);
          this.closeModal();
          this.reload();
        },
        error: (err: any) => {
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to create template.');
        },
      });
  }

  toggleStatus(t: AnswerTemplateResponse): void {
    if (t.id == null) return;
    this.togglingIds.add(t.id);
    this.templateService
      .toggleAnswerTemplateStatus(t.id)
      .pipe(finalize(() => this.togglingIds.delete(t.id!)))
      .subscribe({
        next: (res) => {
          this.notification.success(`Template #${res.id} is now ${
            res.active === STATUS_ACTIVE ? 'active' : 'deactivated'
          }.`);
          this.reload();
        },
        error: (err: any) => {
          this.notification.error(
            err?.error?.message ??
            err?.message ??
            `Failed to toggle template #${t.id}.`);
        },
      });
  }

  requestDelete(t: AnswerTemplateResponse): void {
    if (t.id == null) return;
    const dialogRef = this.dialog.open<ConfirmModalComponent, ConfirmModalData, boolean>(
      ConfirmModalComponent,
      {
        width: '440px',
        maxWidth: 'calc(100vw - 2rem)',
        panelClass: 'app-dialog',
        autoFocus: 'dialog',
        restoreFocus: true,
        data: {
          title: 'Delete answer template',
          description: `Delete answer template "${t.name}" (id: ${t.id})?\n\nThe template will be hidden from all listings.`,
          confirmLabel: 'Delete',
          confirmIcon: 'delete',
          tone: 'danger',
        },
      }
    );

    dialogRef.afterClosed().subscribe((confirmed) => {
      if (confirmed !== true) return;
      this.deleteTemplate(t);
    });
  }

  private deleteTemplate(t: AnswerTemplateResponse): void {
    this.deletingIds.add(t.id!);

    this.templateService
      .deleteAnswerTemplate(t.id!)
      .pipe(finalize(() => this.deletingIds.delete(t.id!)))
      .subscribe({
        next: () => {
          this.notification.success(`Deleted template #${t.id}.`);
          this.reload();
        },
        error: (err: any) => {
          this.notification.error(
            err?.error?.message ??
            err?.message ??
            `Failed to delete template #${t.id}.`);
        },
      });
  }

  private loadProjectsAndData(): void {
    this.isLoading = true;
    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        this.projects = projects ?? [];
        if (this.projects.length === 0) {
          this.selectedProjectId = null;
          this.isLoading = false;
          this.notification.warn('No projects available.');
          return;
        }
        this.selectedProjectId = this.projects[0].id!;
        this.reload();
      },
      error: (err: any) => {
        this.notification.error(
          err?.error?.message ?? err?.message ?? 'Failed to load projects.');
        this.isLoading = false;
      },
    });
  }
}
