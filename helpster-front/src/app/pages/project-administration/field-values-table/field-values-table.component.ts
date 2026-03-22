import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Observable, of } from 'rxjs';
import { catchError, finalize, tap } from 'rxjs/operators';
import {
  AllocatedProjectResponse,
  ProjectService,
} from '../../../services/project.service';
import { ModalComponent } from '../../../ui/modal/modal.component';
import { FieldValueAdminResponse, ProjectFieldResponse } from '../../../core/api/v1';

type ProjectFilter = { kind: 'all' } | { kind: 'project'; projectId: number };
type ModalMode = 'create' | 'edit';

@Component({
  selector: 'app-field-values-table',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ModalComponent],
  templateUrl: './field-values-table.component.html',
  styleUrl: './field-values-table.component.scss',
})
export class FieldValuesTableComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly projectService = inject(ProjectService);

  isLoading = true;
  loadError: string | null = null;
  lastActionMsg: string | null = null;

  projects: AllocatedProjectResponse[] = [];
  filter: ProjectFilter = { kind: 'all' };

  fieldValues$: Observable<FieldValueAdminResponse[]> = of([]);

  deletingIds = new Set<number>();

  // modal (create/edit)
  modalMode: ModalMode = 'create';
  isModalOpen = false;
  isCreating = false;
  isLoadingFields = false;
  fields: ProjectFieldResponse[] = [];
  editingValueId: number | null = null;
  editingProjectShortName: string | null = null;
  editingFieldName: string | null = null;

  readonly createValueForm = this.fb.group({
    projectId: this.fb.control<number | null>(null, [Validators.required]),
    fieldId: this.fb.control<number | null>(null, [Validators.required]),
    name: this.fb.control('', [Validators.required, Validators.maxLength(100)]),
  });

  readonly editValueForm = this.fb.group({
    name: this.fb.control('', [Validators.required, Validators.maxLength(100)]),
  });

  ngOnInit(): void {
    this.loadProjectsAndData();
  }

  get showProjectDropdown(): boolean {
    return this.projects.length >= 2;
  }

  get selectedProjectId(): number | null {
    return this.filter.kind === 'project' ? this.filter.projectId : null;
  }

  get filterSelectValue(): string {
    return this.filter.kind === 'project' ? String(this.filter.projectId) : 'all';
  }

  setFilter(value: string): void {
    if (value === 'all') {
      this.filter = { kind: 'all' };
    } else {
      const projectId = Number(value);
      this.filter = { kind: 'project', projectId };
    }
    this.reload();
  }

  reload(): void {
    this.isLoading = true;
    this.fieldValues$ = this.projectService
      .getFieldValues(
        this.filter.kind === 'project' ? this.filter.projectId : undefined
      )
      .pipe(
        tap(() => {
          this.loadError = null;
        }),
        catchError(() => {
          this.loadError = 'Failed to load field values.';
          return of([]);
        }),
        finalize(() => {
          this.isLoading = false;
        })
      );
  }

  trackById(_index: number, v: FieldValueAdminResponse): number {
    return v.id!;
  }

  openCreateModal(): void {
    this.modalMode = 'create';
    this.isModalOpen = true;
    this.lastActionMsg = null;
    this.editingValueId = null;
    this.editingProjectShortName = null;
    this.editingFieldName = null;

    // default project in modal
    const defaultProjectId =
      this.filter.kind === 'project'
        ? this.filter.projectId
        : this.projects[0]?.id ?? null;
    this.createValueForm.controls.projectId.setValue(defaultProjectId);
    this.createValueForm.controls.fieldId.setValue(null);
    this.createValueForm.controls.name.setValue('');
    this.createValueForm.markAsPristine();
    this.createValueForm.markAsUntouched();

    if (defaultProjectId != null) {
      this.loadFieldsForProject(defaultProjectId);
    } else {
      this.fields = [];
    }
  }

  openEditModal(v: FieldValueAdminResponse): void {
    this.modalMode = 'edit';
    this.isModalOpen = true;
    this.lastActionMsg = null;

    this.editingValueId = v.id!;
    this.editingProjectShortName = v.projectShortName!;
    this.editingFieldName = v.fieldName!;

    this.editValueForm.controls.name.setValue(v.name ?? '');
    this.editValueForm.markAsPristine();
    this.editValueForm.markAsUntouched();
  }

  closeModal(): void {
    this.isModalOpen = false;
    this.isCreating = false;
    this.isLoadingFields = false;
    this.fields = [];
    this.editingValueId = null;
    this.editingProjectShortName = null;
    this.editingFieldName = null;
  }

  onModalProjectChange(projectIdRaw: string): void {
    const projectId = projectIdRaw ? Number(projectIdRaw) : null;
    this.createValueForm.controls.projectId.setValue(projectId);
    this.createValueForm.controls.fieldId.setValue(null);
    this.fields = [];
    if (projectId != null) {
      this.loadFieldsForProject(projectId);
    }
  }

  submitCreateValue(): void {
    if (this.createValueForm.invalid) {
      this.createValueForm.markAllAsTouched();
      return;
    }

    const fieldId = this.createValueForm.controls.fieldId.value!;
    const name = this.createValueForm.controls.name.value;

    this.isCreating = true;
    this.projectService
      .createFieldValue({ fieldId, name })
      .pipe(
        finalize(() => {
          this.isCreating = false;
        })
      )
      .subscribe({
        next: (res) => {
          this.lastActionMsg = `Created value #${res.id}.`;
          this.closeModal();
          this.reload();
        },
        error: (err: any) => {
          this.lastActionMsg =
            err?.error?.message ?? err?.message ?? 'Failed to create value.';
        },
      });
  }

  submitEditValue(): void {
    if (this.editValueForm.invalid) {
      this.editValueForm.markAllAsTouched();
      return;
    }
    if (this.editingValueId == null) return;

    const name = this.editValueForm.controls.name.value;
    this.isCreating = true;
    this.projectService
      .updateFieldValue(this.editingValueId, { name })
      .pipe(
        finalize(() => {
          this.isCreating = false;
        })
      )
      .subscribe({
        next: () => {
          this.lastActionMsg = `Updated value #${this.editingValueId}.`;
          this.closeModal();
          this.reload();
        },
        error: (err: any) => {
          this.lastActionMsg =
            err?.error?.message ?? err?.message ?? 'Failed to update value.';
        },
      });
  }

  deleteValue(v: FieldValueAdminResponse): void {
    this.lastActionMsg = null;
    const ok = window.confirm(`Delete value "${v.name}" (id: ${v.id})?`);
    if (!ok) return;

    this.deletingIds.add(v.id!);
    this.projectService
      .deleteFieldValue(v.id!)
      .pipe(
        finalize(() => {
          this.deletingIds.delete(v.id!);
        })
      )
      .subscribe({
        next: () => {
          this.lastActionMsg = `Deleted value #${v.id}.`;
          this.reload();
        },
        error: (err: any) => {
          this.lastActionMsg =
            err?.error?.message ?? err?.message ?? `Failed to delete value #${v.id}.`;
        },
      });
  }

  editValue(v: FieldValueAdminResponse): void {
    this.openEditModal(v);
  }

  private loadProjectsAndData(): void {
    this.isLoading = true;
    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        this.projects = projects ?? [];

        // decide initial filter
        if (this.projects.length === 1) {
          this.filter = { kind: 'project', projectId: this.projects[0].id! };
        } else {
          this.filter = { kind: 'all' };
        }
        this.reload();
      },
      error: (err: any) => {
        this.loadError =
          err?.error?.message ?? err?.message ?? 'Failed to load projects.';
        this.isLoading = false;
      },
    });
  }

  private loadFieldsForProject(projectId: number): void {
    this.isLoadingFields = true;
    this.projectService.getProjectFields(projectId).subscribe({
      next: (fields) => {
        this.fields = fields ?? [];
        // auto-select if exactly one field
        if (this.fields.length === 1) {
          this.createValueForm.controls.fieldId.setValue(this.fields[0].id!);
        }
        this.isLoadingFields = false;
      },
      error: () => {
        this.fields = [];
        this.isLoadingFields = false;
      },
    });
  }
}


