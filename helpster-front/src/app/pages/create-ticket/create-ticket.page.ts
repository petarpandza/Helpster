import { Component, inject, OnInit } from '@angular/core';
import { AccessRightsService } from '../../services/access-rights.service';
import { CommonModule } from '@angular/common';
import {
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { TicketService } from '../../services/ticket.service';
import {
  ProjectService,
} from '../../services/project.service';
import { NotificationService } from '../../services/notification.service';
import { HelpsterConstants } from '../../helpster.constants';
import { ProjectFieldResponse } from '../../core/api/v1/model/projectFieldResponse';
import { ProjectResponse } from '../../core/api/v1';

type TicketFieldDef = {
  key?: string;
  label?: string;
  options: Array<{ id?: string; name?: string }>;
};

@Component({
  selector: 'app-create-ticket-page',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './create-ticket.page.html',
  styleUrl: './create-ticket.page.scss',
})
export class CreateTicketPageComponent implements OnInit {
  ngOnInit(): void {
    this.loadProjects();
  }

  constructor(
    private projectService: ProjectService,
    private ticketService: TicketService,
  ) {}
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly notificationService = inject(NotificationService);
  private readonly accessRightsService = inject(AccessRightsService);

  projects: ProjectResponse[] = [];
  selectedProjectId: number | null = null;
  selectedProject?: ProjectResponse;

  showProjectDropdown = false;
  isLoadingProjects = false;
  isLoadingProjectConfig = false;
  hasLoadFailure = false;

  fieldDefs: TicketFieldDef[] = [];

  fieldsForm: FormGroup<Record<string, FormControl<string>>> = this.fb.group(
    {} as Record<string, FormControl<string>>
  );

  form = this.fb.group({
    title: this.fb.control('', [
      Validators.required,
      Validators.maxLength(200),
    ]),
    description: this.fb.control('', [
      Validators.required,
      Validators.maxLength(10000),
    ]),
    fields: this.fieldsForm,
  });

  isSubmitting = false;

  get titleCount(): number {
    return this.form.controls.title.value.length;
  }

  get descriptionCount(): number {
    return this.form.controls.description.value.length;
  }

  private loadProjects(): void {
    this.isLoadingProjects = true;
    this.hasLoadFailure = false;

    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        const eligibleProjects = projects.filter(
          (p) =>
            p.id != null &&
            this.accessRightsService.hasFunctionOnProject(
              HelpsterConstants.FUNCTION_CREATE_TICKET,
              p.id,
            ),
        );
        this.projects = eligibleProjects;
        this.isLoadingProjects = false;
        this.showProjectDropdown = eligibleProjects.length >= 2;

        if (eligibleProjects.length === 1) {
          this.selectProject(eligibleProjects[0].id!);
        } else if (eligibleProjects.length === 0) {
          this.selectedProjectId = null;
          this.selectedProject = undefined;
        }
      },
      error: (err) => {
        this.notificationService.error(
          err?.message ?? 'Failed to load projects.',
        );
        this.hasLoadFailure = true;
        this.isLoadingProjects = false;
      },
    });
  }

  onProjectChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement | null)?.value);
    if (!Number.isFinite(value) || value <= 0) return;
    this.selectProject(value);
  }

  private selectProject(projectId: number): void {
    this.selectedProjectId = projectId;
    this.selectedProject =
      this.projects.find((p) => p.id === projectId) ?? undefined;

    this.hasLoadFailure = false;
    this.isLoadingProjectConfig = true;

    // Clear current dynamic fields while we load the new project config
    this.setFieldDefs([]);

    const fields = this.selectedProject?.fields ?? [];
    const fieldsWithoutValues = fields.filter((f) => !f.hasValues);
    if (fieldsWithoutValues.length > 0) {
      this.notificationService.error(
        'This project has fields without configured values. Ask an admin to add field values before creating tickets.',
      );
      this.hasLoadFailure = true;
      this.isLoadingProjectConfig = false;
      return;
    }

    this.projectService.getFieldValues(projectId).subscribe({
      next: (values) => {
        const nextDefs: TicketFieldDef[] = fields.map((f) => {
          const options = (values ?? [])
            .filter((v) => v.fieldName === f.name)
            .map((v) => ({ id: String(v.id), name: v.name }));
          return {
            key: f.name,
            label: f.name,
            options,
          };
        });

        this.setFieldDefs(nextDefs);
        this.resetForm();
        this.isLoadingProjectConfig = false;
      },
      error: (err) => {
        this.notificationService.error(
          err?.message ?? 'Failed to load project configuration.',
        );
        this.hasLoadFailure = true;
        this.isLoadingProjectConfig = false;
      },
    });
  }

  private setFieldDefs(defs: TicketFieldDef[]): void {
    this.fieldDefs = defs;

    const controls: Record<string, FormControl<string>> = {};
    for (const f of defs) {
      const initial = f.options.length === 1 ? f.options[0].id : '';
      controls[f.key!] = this.fb.control(initial!, [Validators.required]);
    }

    this.fieldsForm = this.fb.group(controls);
    this.form.setControl('fields', this.fieldsForm);
  }

  trackByKey(_index: number, f: TicketFieldDef): string {
    return f.key!;
  }

  resetForm(): void {
    this.form.controls.title.setValue('');
    this.form.controls.description.setValue('');
    for (const f of this.fieldDefs) {
      const initial = f.options.length === 1 ? f.options[0].id : '';
      this.fieldsForm.controls[f.key!]?.setValue(initial!);
    }
    this.form.markAsPristine();
    this.form.markAsUntouched();
  }

  createTicket(): void {
    if (!this.selectedProjectId) {
      this.notificationService.warn('Please select a project.');
      return;
    }
    if (this.isLoadingProjectConfig || this.hasLoadFailure) {
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload = {
      projectId: this.selectedProjectId!,
      title: this.form.controls.title.value,
      description: this.form.controls.description.value,
      fieldValueIds: this.fieldDefs.map((f) =>
        Number(this.fieldsForm.controls[f.key!].value)
      ),
    };

    this.isSubmitting = true;
    this.ticketService.createTicket(payload).subscribe({
      next: () => {
        this.isSubmitting = false;
        this.notificationService.success('Ticket created successfully.');
        this.resetForm();
      },
      error: (err) => {
        this.notificationService.error(
          err?.message ?? 'Failed to create ticket.',
        );
        this.isSubmitting = false;
      },
    });
  }
}
