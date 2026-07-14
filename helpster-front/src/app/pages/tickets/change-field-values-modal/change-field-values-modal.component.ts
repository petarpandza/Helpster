import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import {
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { ProjectResponse, TicketResponse } from '../../../core/api/v1';
import { ProjectService } from '../../../services/project.service';
import { TicketService } from '../../../services/ticket.service';
import { NotificationService } from '../../../services/notification.service';

export interface ChangeFieldValuesModalData {
  ticket: TicketResponse;
  project: ProjectResponse;
}

export interface ChangeFieldValuesModalResult {
  updatedTicket: TicketResponse;
}

type TicketFieldDef = {
  key: string;
  label: string;
  options: Array<{ id: string; name?: string }>;
};

@Component({
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule],
  templateUrl: './change-field-values-modal.component.html',
  styleUrl: './change-field-values-modal.component.scss',
})
export class ChangeFieldValuesModalComponent implements OnInit {
  protected readonly data = inject<ChangeFieldValuesModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef =
    inject(MatDialogRef<ChangeFieldValuesModalComponent, ChangeFieldValuesModalResult>);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly projectService = inject(ProjectService);
  private readonly ticketService = inject(TicketService);
  private readonly notification = inject(NotificationService);

  fieldDefs: TicketFieldDef[] = [];
  fieldsForm: FormGroup<Record<string, FormControl<string>>> = this.fb.group(
    {} as Record<string, FormControl<string>>,
  );

  isLoadingConfig = false;
  hasLoadFailure = false;
  isSubmitting = false;
  private initialFieldValueIds: number[] = [];

  ngOnInit(): void {
    this.loadFieldConfig();
  }

  get hasChanges(): boolean {
    if (!this.fieldDefs.length || this.fieldsForm.invalid) {
      return false;
    }
    const selected = this.fieldDefs.map((f) =>
      Number(this.fieldsForm.controls[f.key].value),
    );
    if (selected.some((id) => !Number.isFinite(id) || id <= 0)) {
      return false;
    }
    const initial = [...this.initialFieldValueIds].sort((a, b) => a - b);
    const next = [...selected].sort((a, b) => a - b);
    return initial.length !== next.length || initial.some((id, i) => id !== next[i]);
  }

  trackByKey(_index: number, f: TicketFieldDef): string {
    return f.key;
  }

  close(): void {
    this.dialogRef.close();
  }

  onSubmit(): void {
    if (!this.hasChanges) {
      return;
    }
    if (this.fieldsForm.invalid) {
      this.fieldsForm.markAllAsTouched();
      return;
    }

    const fieldValueIds = this.fieldDefs.map((f) =>
      Number(this.fieldsForm.controls[f.key].value),
    );

    this.isSubmitting = true;
    this.ticketService
      .changeFieldValues({
        ticketId: this.data.ticket.id!,
        fieldValueIds,
      })
      .subscribe({
        next: (response) => {
          this.isSubmitting = false;
          const updatedTicket = response.ticketResponse;
          if (!updatedTicket) {
            this.notification.error('Failed to update ticket field values.');
            return;
          }
          this.notification.success('Ticket field values updated.');
          this.dialogRef.close({ updatedTicket });
        },
        error: (err: any) => {
          this.isSubmitting = false;
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to change field values.',
          );
        },
      });
  }

  private loadFieldConfig(): void {
    const projectId = this.data.ticket.projectId;
    if (projectId == null) {
      this.hasLoadFailure = true;
      this.notification.error('Ticket has no project.');
      return;
    }

    const fields = this.data.project.fields ?? [];
    const fieldsWithoutValues = fields.filter((f) => !f.hasValues);
    if (fieldsWithoutValues.length > 0) {
      this.hasLoadFailure = true;
      this.notification.error(
        'This project has fields without configured values. Ask an admin to add field values first.',
      );
      return;
    }
    if (!fields.length) {
      this.hasLoadFailure = true;
      this.notification.error('This project has no fields configured.');
      return;
    }

    this.isLoadingConfig = true;
    this.hasLoadFailure = false;

    this.projectService.getFieldValues(projectId).subscribe({
      next: (values) => {
        const currentByFieldId = new Map(
          (this.data.ticket.fieldValues ?? [])
            .filter((v) => v.fieldId != null)
            .map((v) => [v.fieldId!, v]),
        );

        this.initialFieldValueIds = (this.data.ticket.fieldValues ?? [])
          .map((v) => v.id)
          .filter((id): id is number => id != null);

        const defs: TicketFieldDef[] = fields.map((f) => {
          const fieldId = f.id!;
          const options = (values ?? [])
            .filter((v) => v.fieldId === fieldId)
            .map((v) => ({ id: String(v.id), name: v.name }));
          return {
            key: String(fieldId),
            label: f.name ?? `Field ${fieldId}`,
            options,
          };
        });

        this.setFieldDefs(defs, currentByFieldId);
        this.isLoadingConfig = false;
      },
      error: (err: any) => {
        this.isLoadingConfig = false;
        this.hasLoadFailure = true;
        this.notification.error(
          err?.error?.message ?? err?.message ?? 'Failed to load project field values.',
        );
      },
    });
  }

  private setFieldDefs(
    defs: TicketFieldDef[],
    currentByFieldId: Map<number, { id?: number }>,
  ): void {
    this.fieldDefs = defs;

    const controls: Record<string, FormControl<string>> = {};
    for (const f of defs) {
      const fieldId = Number(f.key);
      const current = currentByFieldId.get(fieldId);
      const initial =
        current?.id != null
          ? String(current.id)
          : f.options.length === 1
            ? f.options[0].id
            : '';
      controls[f.key] = this.fb.control(initial, [Validators.required]);
    }

    this.fieldsForm = this.fb.group(controls);
  }
}
