import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import {
  FormArray,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Observable, of } from 'rxjs';
import { catchError, finalize, tap } from 'rxjs/operators';
import {
  ProjectService,
} from '../../../services/project.service';
import { ModalComponent } from '../../../ui/modal/modal.component';
import { ProjectResponse, ProjectFieldResponse, CreateProjectRequest } from '../../../core/api/v1';

type ProjectModalMode = 'create' | 'edit';

@Component({
  selector: 'app-projects-table',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ModalComponent],
  templateUrl: './projects-table.component.html',
  styleUrl: './projects-table.component.scss',
})
export class ProjectsTableComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);

  projects$: Observable<ProjectResponse[]> = of([]);
  isLoading = true;
  loadError: string | null = null;
  lastActionMsg: string | null = null;
  deletingIds = new Set<number>();

  isCreateModalOpen = false;
  modalMode: ProjectModalMode = 'create';
  editingProjectId: number | null = null;
  editingFieldMeta: ProjectFieldResponse[] = [];
  isLoadingEditFields = false;
  isCreating = false;

  readonly createProjectForm = this.fb.group({
    shortName: this.fb.control('', [
      Validators.required,
      Validators.maxLength(15),
    ]),
    longName: this.fb.control('', [
      Validators.required,
      Validators.maxLength(100),
    ]),
    fields: this.fb.array(
      [this.newProjectFieldControl()],
      [Validators.minLength(1), Validators.maxLength(6)]
    ),
  });

  constructor(private projectService: ProjectService) {}

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    this.isLoading = true;
    this.projects$ = this.projectService.getAllProjects().pipe(
      tap(() => {
        this.loadError = null;
      }),
      catchError(() => {
        this.loadError = 'Failed to load projects.';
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
    this.editingProjectId = null;
    this.editingFieldMeta = [];
    this.isLoadingEditFields = false;
  }

  closeCreateModal(): void {
    this.isCreateModalOpen = false;
    this.resetCreateProjectForm();
  }

  openEditModal(p: ProjectResponse): void {
    this.isCreateModalOpen = true;
    this.modalMode = 'edit';
    this.editingProjectId = p.id!;
    this.isLoadingEditFields = true;
    this.editingFieldMeta = [];

    this.createProjectForm.controls.shortName.setValue(p.shortName ?? '');
    this.createProjectForm.controls.longName.setValue(p.longName ?? '');

    this.projectService.getProjectFields(p.id!).subscribe({
      next: (fields) => {
        this.editingFieldMeta = fields;
        this.projectFields.clear();
        if (!fields.length) {
          this.projectFields.push(this.newProjectFieldControl());
        } else {
          for (const f of fields) {
            this.projectFields.push(this.newProjectFieldControl(f.name ?? ''));
          }
        }
        this.isLoadingEditFields = false;
      },
      error: () => {
        this.projectFields.clear();
        this.projectFields.push(this.newProjectFieldControl());
        this.isLoadingEditFields = false;
        this.lastActionMsg = 'Failed to load project fields.';
      },
    });
  }

  submitCreateProject(): void {
    if (this.createProjectForm.invalid) {
      this.createProjectForm.markAllAsTouched();
      return;
    }

    this.isCreating = true;

    const payload: CreateProjectRequest = {
      shortName: this.createProjectForm.controls.shortName.value,
      longName: this.createProjectForm.controls.longName.value,
      fields: this.projectFields.controls.map((c) => String(c.value ?? '')),
    };

    if (this.modalMode === 'edit' && this.editingProjectId != null) {
      this.projectService
        .updateProject(this.editingProjectId, payload)
        .pipe(
          finalize(() => {
            this.isCreating = false;
          })
        )
        .subscribe({
          next: () => {
            this.lastActionMsg = `Updated project #${this.editingProjectId}.`;
            this.closeCreateModal();
            this.reload();
          },
          error: (err: any) => {
            const msg =
              err?.error?.message ?? err?.message ?? 'Failed to save project.';
            this.lastActionMsg = msg;
          },
        });
      return;
    }

    this.projectService
      .createProject(payload)
      .pipe(
        finalize(() => {
          this.isCreating = false;
        })
      )
      .subscribe({
        next: (res) => {
          this.lastActionMsg = `Created project #${res.id}.`;
          this.closeCreateModal();
          this.reload();
        },
        error: (err: any) => {
          const msg =
            err?.error?.message ?? err?.message ?? 'Failed to save project.';
          this.lastActionMsg = msg;
        },
      });
  }

  get shortNameCount(): number {
    return this.createProjectForm.controls.shortName.value.length;
  }

  get longNameCount(): number {
    return this.createProjectForm.controls.longName.value.length;
  }

  get projectFields(): FormArray {
    return this.createProjectForm.controls.fields as FormArray;
  }

  get hasLockedFields(): boolean {
    return (
      this.modalMode === 'edit' &&
      this.editingFieldMeta.some((f) => f.hasValues)
    );
  }

  addProjectField(): void {
    if (this.projectFields.length >= 6) return;
    this.projectFields.push(this.newProjectFieldControl());
    if (this.modalMode === 'edit') {
      // keep meta aligned with controls; new fields have no meta
      this.editingFieldMeta = [...this.editingFieldMeta];
    }
  }

  removeProjectField(index: number): void {
    const meta = this.editingFieldMeta[index];
    if (this.modalMode === 'edit' && meta?.hasValues) return;
    if (this.projectFields.length <= 1) return;
    this.projectFields.removeAt(index);
    if (this.modalMode === 'edit') {
      this.editingFieldMeta = this.editingFieldMeta.filter(
        (_m, i) => i !== index
      );
    }
  }

  deleteProject(p: ProjectResponse): void {
    this.lastActionMsg = null;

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
          this.lastActionMsg = `Deleted project #${p.id}.`;
          this.reload();
        },
        error: () => {
          this.lastActionMsg = `Failed to delete project #${p.id}.`;
        },
      });
  }

  private resetCreateProjectForm(): void {
    this.createProjectForm.controls.shortName.setValue('');
    this.createProjectForm.controls.longName.setValue('');
    this.projectFields.clear();
    this.projectFields.push(this.newProjectFieldControl());
    this.isCreating = false;
    this.modalMode = 'create';
    this.editingProjectId = null;
    this.editingFieldMeta = [];
    this.isLoadingEditFields = false;
    this.createProjectForm.markAsPristine();
    this.createProjectForm.markAsUntouched();
  }

  private newProjectFieldControl(initialValue = '') {
    return this.fb.control(initialValue, [
      Validators.required,
      Validators.maxLength(100),
    ]);
  }
}
