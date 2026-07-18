import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { finalize } from 'rxjs/operators';
import { ProjectResponse, ReportRequest } from '../../core/api/v1';
import { AccessRightsService } from '../../services/access-rights.service';
import { HelpsterConstants } from '../../helpster.constants';
import { NotificationService } from '../../services/notification.service';
import { ProjectService } from '../../services/project.service';
import { ReportsService } from '../../services/reports.service';

type ReportType = 'ticketRegister' | 'agentWorkload';

interface ReportTypeOption {
  value: ReportType;
  label: string;
  description: string;
  functionId: number;
  filenamePrefix: string;
}

@Component({
  selector: 'app-reports-page',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './reports.page.html',
  styleUrl: './reports.page.scss',
})
export class ReportsPageComponent implements OnInit {
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly notificationService = inject(NotificationService);
  private readonly projectService = inject(ProjectService);
  private readonly reportsService = inject(ReportsService);

  private readonly allReportTypes: ReportTypeOption[] = [
    {
      value: 'ticketRegister',
      label: 'Ticket register',
      description: 'Excel report listing tickets created in the selected date range.',
      functionId: HelpsterConstants.FUNCTION_TICKET_REGISTER_REPORT,
      filenamePrefix: 'ticket-register',
    },
    {
      value: 'agentWorkload',
      label: 'Agent workload detail',
      description:
        'Excel report of assigned tickets by agent: tickets handled, worklog minutes (including zero), averages, and status breakdown.',
      functionId: HelpsterConstants.FUNCTION_AGENT_WORKLOAD_REPORT,
      filenamePrefix: 'agent-workload',
    },
  ];

  selectedReportType: ReportType = 'ticketRegister';
  projects: ProjectResponse[] = [];
  selectedProjectId: number | null = null;
  selectedProject?: ProjectResponse;

  startDateInput = '';
  endDateInput = '';

  isLoadingProjects = false;
  isGenerating = false;

  ngOnInit(): void {
    this.initializeDateRange();
    this.loadProjects();
  }

  get reportTypes(): ReportTypeOption[] {
    if (this.selectedProjectId == null) {
      return this.allReportTypes.filter((type) =>
        this.accessRightsService.hasFunctionOnAnyProject(type.functionId),
      );
    }

    return this.allReportTypes.filter((type) =>
      this.accessRightsService.hasFunctionOnProject(type.functionId, this.selectedProjectId!),
    );
  }

  get projectSelectValue(): string {
    return this.selectedProjectId != null ? String(this.selectedProjectId) : '';
  }

  get visibleProjects(): ProjectResponse[] {
    return this.projects.filter(
      (project) =>
        project.id != null &&
        this.allReportTypes.some((type) =>
          this.accessRightsService.hasFunctionOnProject(type.functionId, project.id!),
        ),
    );
  }

  get canCreateReports(): boolean {
    return this.allReportTypes.some((type) =>
      this.accessRightsService.hasFunctionOnAnyProject(type.functionId),
    );
  }

  get showProjectDropdown(): boolean {
    return this.visibleProjects.length >= 2;
  }

  get hasSelectedProject(): boolean {
    return this.selectedProjectId != null && this.selectedProjectId > 0;
  }

  get selectedReportDescription(): string {
    return (
      this.reportTypes.find((type) => type.value === this.selectedReportType)?.description ?? ''
    );
  }

  onProjectChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement | null)?.value);
    if (!Number.isFinite(value) || value <= 0) {
      return;
    }
    this.selectProject(value);
  }

  onReportTypeChange(event: Event): void {
    const value = (event.target as HTMLSelectElement | null)?.value as ReportType;
    if (!this.reportTypes.some((type) => type.value === value)) {
      return;
    }
    this.selectedReportType = value;
  }

  generateReport(): void {
    const request = this.buildRequest();
    if (!request) {
      return;
    }

    const reportType = this.reportTypes.find((type) => type.value === this.selectedReportType);
    if (!reportType) {
      this.notificationService.warn('Selected report type is not available.');
      return;
    }

    this.isGenerating = true;

    this.exportForType(reportType.value, request)
      .pipe(finalize(() => {
        this.isGenerating = false;
      }))
      .subscribe({
        next: (response) => {
          void this.handleExportResponse(response, reportType.filenamePrefix);
        },
        error: (err: unknown) => {
          void this.handleExportError(err);
        },
      });
  }

  private exportForType(
    type: ReportType,
    request: ReportRequest,
  ): Observable<HttpResponse<Blob>> {
    if (type === 'agentWorkload') {
      return this.reportsService.exportAgentWorkload(request);
    }
    return this.reportsService.exportTicketRegister(request);
  }

  private loadProjects(): void {
    this.isLoadingProjects = true;

    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        this.projects = projects ?? [];
        this.isLoadingProjects = false;
        this.selectFirstAvailableProject();
      },
      error: (err: any) => {
        this.notificationService.error(
          err?.error?.message ?? err?.message ?? 'Failed to load projects.',
        );
        this.isLoadingProjects = false;
      },
    });
  }

  private selectFirstAvailableProject(): void {
    const projects = this.visibleProjects;
    if (!projects.length) {
      this.selectedProjectId = null;
      this.selectedProject = undefined;
      return;
    }
    this.selectProject(projects[0].id!);
  }

  private selectProject(projectId: number): void {
    this.selectedProjectId = projectId;
    this.selectedProject = this.projects.find((project) => project.id === projectId);
    this.ensureSelectedReportTypeIsAvailable();
  }

  private ensureSelectedReportTypeIsAvailable(): void {
    const available = this.reportTypes;
    if (!available.length) {
      return;
    }
    if (!available.some((type) => type.value === this.selectedReportType)) {
      this.selectedReportType = available[0].value;
    }
  }

  private buildRequest(): ReportRequest | null {
    if (!this.selectedProjectId || !this.startDateInput || !this.endDateInput) {
      this.notificationService.warn('Project and date range are required.');
      return null;
    }

    if (this.startDateInput > this.endDateInput) {
      this.notificationService.warn('Start date must be before end date.');
      return null;
    }

    return {
      projectId: this.selectedProjectId,
      startDate: this.toDayBoundaryIso(this.startDateInput, false),
      endDate: this.toDayBoundaryIso(this.endDateInput, true),
    };
  }

  private async handleExportResponse(
    response: HttpResponse<Blob>,
    filenamePrefix: string,
  ): Promise<void> {
    const blob = response.body;
    if (!blob) {
      this.notificationService.error('Report file was empty.');
      return;
    }

    if (this.isJsonBlob(blob)) {
      const message = await this.readBlobErrorMessage(blob);
      this.notificationService.error(message);
      return;
    }

    const fallbackFilename = `${filenamePrefix}-${this.selectedProject?.shortName ?? 'project'}-${this.startDateInput}-${this.endDateInput}.xlsx`;
    const filename = this.filenameFromDisposition(response.headers.get('Content-Disposition')) ?? fallbackFilename;
    this.downloadBlob(blob, filename);
    this.notificationService.success('Report downloaded.');
  }

  private async handleExportError(err: any): Promise<void> {
    let message = 'Failed to generate report.';

    if (err?.error instanceof Blob) {
      message = await this.readBlobErrorMessage(err.error);
    } else {
      message = err?.error?.message ?? err?.message ?? message;
    }

    this.notificationService.error(message);
  }

  private isJsonBlob(blob: Blob): boolean {
    return blob.type.includes('json') || blob.type.includes('problem+json');
  }

  private filenameFromDisposition(header: string | null): string | null {
    if (!header) {
      return null;
    }

    const utf8Match = /filename\*=UTF-8''([^;]+)/i.exec(header);
    if (utf8Match?.[1]) {
      return decodeURIComponent(utf8Match[1]);
    }

    const match = /filename="?([^";]+)"?/i.exec(header);
    return match?.[1] ?? null;
  }

  private async readBlobErrorMessage(blob: Blob): Promise<string> {
    try {
      const text = await blob.text();
      const parsed = JSON.parse(text) as { message?: string };
      return parsed.message ?? 'Failed to generate report.';
    } catch {
      return 'Failed to generate report.';
    }
  }

  private downloadBlob(blob: Blob, filename: string): void {
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = filename;
    link.click();
    window.URL.revokeObjectURL(url);
  }

  private initializeDateRange(): void {
    const end = new Date();
    const start = new Date();
    start.setDate(end.getDate() - 9);
    this.startDateInput = this.toDateInput(start);
    this.endDateInput = this.toDateInput(end);
  }

  private toDateInput(date: Date): string {
    return date.toISOString().slice(0, 10);
  }

  private toDayBoundaryIso(date: string, endOfDay: boolean): string {
    const time = endOfDay ? 'T23:59:59.999' : 'T00:00:00.000';
    return new Date(`${date}${time}`).toISOString();
  }
}
