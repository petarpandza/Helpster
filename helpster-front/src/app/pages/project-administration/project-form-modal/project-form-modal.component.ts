import { CommonModule } from '@angular/common';
import { Component, EventEmitter, inject, Input, OnInit, Output } from '@angular/core';
import {
  FormArray,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { ProjectFieldResponse, ProjectRequest, ProjectResponse } from '../../../core/api/v1';
import { ProjectService } from '../../../services/project.service';
import { ModalComponent } from '../../../ui/modal/modal.component';

export type ProjectModalMode = 'create' | 'edit';

export interface ProjectFormSubmit {
  projectId: number | null;
  request: ProjectRequest;
}

@Component({
  selector: 'app-project-form-modal',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ModalComponent],
  templateUrl: './project-form-modal.component.html',
  styleUrl: './project-form-modal.component.scss',
})
export class ProjectFormModalComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly projectService = inject(ProjectService);

  @Input() mode: ProjectModalMode = 'create';
  @Input() project: ProjectResponse | null = null;
  @Input() isSaving = false;

  @Output() closed = new EventEmitter<void>();
  @Output() submitted = new EventEmitter<ProjectFormSubmit>();

  editingFieldMeta: ProjectFieldResponse[] = [];
  isLoadingFields = false;

  readonly projectForm = this.fb.group({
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
    autoAssignEnabled: this.fb.control(false),
    autoAssignDelayMinutes: this.fb.control(60),
    autoCloseEnabled: this.fb.control(false),
    autoCloseDelayHours: this.fb.control(24),
  });

  ngOnInit(): void {
    this.syncAutoAssignDelayValidators();
    this.syncAutoCloseDelayValidators();
    this.projectForm.controls.autoAssignEnabled.valueChanges.subscribe(() => {
      this.syncAutoAssignDelayValidators();
    });
    this.projectForm.controls.autoCloseEnabled.valueChanges.subscribe(() => {
      this.syncAutoCloseDelayValidators();
    });
    this.initializeForm();
  }

  get title(): string {
    return this.mode === 'edit' ? 'Edit project' : 'Create project';
  }

  get shortNameCount(): number {
    return this.projectForm.controls.shortName.value.length;
  }

  get longNameCount(): number {
    return this.projectForm.controls.longName.value.length;
  }

  get projectFields(): FormArray {
    return this.projectForm.controls.fields as FormArray;
  }

  get autoAssignEnabled(): boolean {
    return this.projectForm.controls.autoAssignEnabled.value;
  }

  get autoCloseEnabled(): boolean {
    return this.projectForm.controls.autoCloseEnabled.value;
  }

  get hasLockedFields(): boolean {
    return (
      this.mode === 'edit' &&
      this.editingFieldMeta.some((f) => f.hasValues)
    );
  }

  addProjectField(): void {
    if (this.projectFields.length >= 6) return;
    this.projectFields.push(this.newProjectFieldControl());
    if (this.mode === 'edit') {
      this.editingFieldMeta = [...this.editingFieldMeta];
    }
  }

  removeProjectField(index: number): void {
    const meta = this.editingFieldMeta[index];
    if (this.mode === 'edit' && meta?.hasValues) return;
    if (this.projectFields.length <= 1) return;
    this.projectFields.removeAt(index);
    if (this.mode === 'edit') {
      this.editingFieldMeta = this.editingFieldMeta.filter(
        (_m, i) => i !== index
      );
    }
  }

  submitProject(): void {
    if (this.projectForm.invalid) {
      this.projectForm.markAllAsTouched();
      return;
    }

    const autoAssignEnabled = this.projectForm.controls.autoAssignEnabled.value;
    const autoCloseEnabled = this.projectForm.controls.autoCloseEnabled.value;
    this.submitted.emit({
      projectId: this.mode === 'edit' ? this.project?.id ?? null : null,
      request: {
        shortName: this.projectForm.controls.shortName.value,
        longName: this.projectForm.controls.longName.value,
        fields: this.projectFields.controls.map((c) => String(c.value ?? '')),
        autoAssignEnabled,
        autoAssignDelayMinutes: autoAssignEnabled
          ? this.projectForm.controls.autoAssignDelayMinutes.value
          : undefined,
        autoCloseDelayHours: autoCloseEnabled
          ? this.projectForm.controls.autoCloseDelayHours.value
          : undefined,
      },
    });
  }

  private initializeForm(): void {
    this.projectForm.controls.shortName.setValue(this.project?.shortName ?? '');
    this.projectForm.controls.longName.setValue(this.project?.longName ?? '');
    this.projectForm.controls.autoAssignEnabled.setValue(
      this.project?.autoAssignEnabled ?? false
    );
    this.projectForm.controls.autoAssignDelayMinutes.setValue(
      this.project?.autoAssignDelayMinutes ?? 60
    );
    const autoCloseDelayHours = this.project?.autoCloseDelayHours ?? null;
    this.projectForm.controls.autoCloseEnabled.setValue(autoCloseDelayHours != null);
    this.projectForm.controls.autoCloseDelayHours.setValue(autoCloseDelayHours ?? 24);
    this.syncAutoAssignDelayValidators();
    this.syncAutoCloseDelayValidators();

    if (this.mode === 'edit' && this.project?.id != null) {
      this.loadProjectFields(this.project.id);
      return;
    }

    this.projectFields.clear();
    this.projectFields.push(this.newProjectFieldControl());
    this.projectForm.markAsPristine();
    this.projectForm.markAsUntouched();
  }

  private loadProjectFields(projectId: number): void {
    this.isLoadingFields = true;
    this.editingFieldMeta = [];

    this.projectService.getProjectFields(projectId).subscribe({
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
        this.isLoadingFields = false;
        this.projectForm.markAsPristine();
        this.projectForm.markAsUntouched();
      },
      error: () => {
        this.projectFields.clear();
        this.projectFields.push(this.newProjectFieldControl());
        this.isLoadingFields = false;
      },
    });
  }

  private newProjectFieldControl(initialValue = '') {
    return this.fb.control(initialValue, [
      Validators.required,
      Validators.maxLength(100),
    ]);
  }

  private syncAutoAssignDelayValidators(): void {
    const delayControl = this.projectForm.controls.autoAssignDelayMinutes;
    if (this.autoAssignEnabled) {
      delayControl.setValidators([Validators.required, Validators.min(1)]);
    } else {
      delayControl.clearValidators();
    }
    delayControl.updateValueAndValidity({ emitEvent: false });
  }

  private syncAutoCloseDelayValidators(): void {
    const delayControl = this.projectForm.controls.autoCloseDelayHours;
    if (this.autoCloseEnabled) {
      delayControl.setValidators([Validators.required, Validators.min(1)]);
    } else {
      delayControl.clearValidators();
    }
    delayControl.updateValueAndValidity({ emitEvent: false });
  }
}
