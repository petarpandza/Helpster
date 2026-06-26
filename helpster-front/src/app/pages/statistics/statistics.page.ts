import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { forkJoin, of } from 'rxjs';
import { finalize } from 'rxjs/operators';
import { ChartDataset } from 'chart.js';
import {
  AgentWorkloadEntry,
  FieldTicketDistribution,
  ProjectResponse,
  StatisticsRequest,
  TicketCreatorEntry,
  TicketStatusCount,
  TicketsCreatedDataPoint,
} from '../../core/api/v1';
import { AccessRightsService } from '../../services/access-rights.service';
import { HelpsterConstants } from '../../helpster.constants';
import { NotificationService } from '../../services/notification.service';
import { ProjectService } from '../../services/project.service';
import { StatisticsService } from '../../services/statistics.service';
import { StatisticsChartComponent } from './statistics-chart/statistics-chart.component';

type StatisticsView = 'my' | 'project';
type WorklogUnit = 'minutes' | 'hours' | 'days';

interface FieldChart {
  title: string;
  labels: string[];
  datasets: ChartDataset[];
}

@Component({
  selector: 'app-statistics-page',
  standalone: true,
  imports: [CommonModule, StatisticsChartComponent],
  templateUrl: './statistics.page.html',
  styleUrl: './statistics.page.scss',
})
export class StatisticsPageComponent implements OnInit {
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly notificationService = inject(NotificationService);
  private readonly projectService = inject(ProjectService);
  private readonly statisticsService = inject(StatisticsService);

  readonly palette = [
    '#8ea2ff',
    '#7ee7c7',
    '#f6c177',
    '#f28fad',
    '#c4a7e7',
    '#9ccfd8',
    '#eb6f92',
    '#31748f',
  ];

  activeView: StatisticsView = 'my';
  projects: ProjectResponse[] = [];
  selectedProjectId: number | null = null;
  selectedProject?: ProjectResponse;
  isLoadingProjects = false;
  isLoadingStatistics = false;
  projectsLoadError: string | null = null;
  statisticsLoadError: string | null = null;

  startDateInput = '';
  endDateInput = '';

  statusLabels: string[] = [];
  statusDatasets: ChartDataset[] = [];
  createdLabels: string[] = [];
  createdDatasets: ChartDataset[] = [];
  fieldCharts: FieldChart[] = [];
  workloadLabels: string[] = [];
  workloadDatasets: ChartDataset[] = [];
  creatorLabels: string[] = [];
  creatorDatasets: ChartDataset[] = [];

  totalTickets = 0;
  totalWorklogMinutes = 0;
  topCreator = '-';
  workloadSubtitle = 'Logged work by user';

  ngOnInit(): void {
    this.initializeDateRange();
    this.loadProjects();
  }

  get projectSelectValue(): string {
    return this.selectedProjectId != null ? String(this.selectedProjectId) : '';
  }

  get visibleProjects(): ProjectResponse[] {
    const functionId = this.activeView === 'my'
      ? HelpsterConstants.FUNCTION_MY_STATISTICS
      : HelpsterConstants.FUNCTION_PROJECT_STATISTICS;

    return this.projects.filter((project) =>
      project.id != null && this.accessRightsService.hasFunctionOnProject(functionId, project.id),
    );
  }

  get canViewMyStatistics(): boolean {
    return this.accessRightsService.hasFunctionOnAnyProject(HelpsterConstants.FUNCTION_MY_STATISTICS);
  }

  get canViewProjectStatistics(): boolean {
    return this.accessRightsService.hasFunctionOnAnyProject(
      HelpsterConstants.FUNCTION_PROJECT_STATISTICS,
    );
  }

  get showProjectDropdown(): boolean {
    return this.visibleProjects.length >= 2;
  }

  get hasSelectedProject(): boolean {
    return this.selectedProjectId != null && this.selectedProjectId > 0;
  }

  get isAgentOnSelectedProject(): boolean {
    return this.selectedProjectId != null && this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_ANSWER_TICKET,
      this.selectedProjectId,
    );
  }

  get showWorkloadGraph(): boolean {
    return this.isAgentOnSelectedProject;
  }

  get showTopCreatorsGraph(): boolean {
    return this.activeView === 'project' && this.isAgentOnSelectedProject;
  }

  get hiddenAgentGraphsMessage(): string | null {
    if (!this.hasSelectedProject || this.isAgentOnSelectedProject) {
      return null;
    }
    return 'Agent workload and creator rankings are hidden for non-agent project roles.';
  }

  get totalWorklogLabel(): string {
    return this.formatWorklogDuration(this.totalWorklogMinutes);
  }

  setActiveView(view: StatisticsView): void {
    if (this.activeView === view) {
      return;
    }
    this.activeView = view;
    this.selectFirstAvailableProject();
  }

  onProjectChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement | null)?.value);
    if (!Number.isFinite(value) || value <= 0) {
      return;
    }
    this.selectProject(value);
  }

  onDateRangeChange(): void {
    if (!this.startDateInput || !this.endDateInput || !this.hasSelectedProject) {
      return;
    }
    this.loadStatistics();
  }

  private initializeDateRange(): void {
    const end = new Date();
    const start = new Date();
    start.setDate(end.getDate() - 9);
    this.startDateInput = this.toDateInput(start);
    this.endDateInput = this.toDateInput(end);
  }

  private loadProjects(): void {
    this.isLoadingProjects = true;
    this.projectsLoadError = null;

    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        this.projects = projects ?? [];
        this.isLoadingProjects = false;

        if (!this.canViewMyStatistics && this.canViewProjectStatistics) {
          this.activeView = 'project';
        }
        this.selectFirstAvailableProject();
      },
      error: (err: any) => {
        this.projectsLoadError = err?.error?.message ?? err?.message ?? 'Failed to load projects.';
        this.isLoadingProjects = false;
      },
    });
  }

  private selectFirstAvailableProject(): void {
    const projects = this.visibleProjects;
    if (!projects.length) {
      this.selectedProjectId = null;
      this.selectedProject = undefined;
      this.clearChartData();
      return;
    }
    this.selectProject(projects[0].id!);
  }

  private selectProject(projectId: number): void {
    this.selectedProjectId = projectId;
    this.selectedProject = this.projects.find((project) => project.id === projectId);
    this.loadStatistics();
  }

  private loadStatistics(): void {
    if (!this.selectedProjectId) {
      return;
    }

    const request = this.buildRequest();
    if (!request) {
      return;
    }

    this.isLoadingStatistics = true;
    this.statisticsLoadError = null;

    forkJoin({
      statusDistribution: this.statisticsService.getTicketStatusDistribution(request),
      createdOverTime: this.statisticsService.getTicketsCreatedOverTime(request),
      ticketsByField: this.statisticsService.getTicketsByField(request),
      agentWorkload: this.showWorkloadGraph
        ? this.statisticsService.getAgentWorkload(request)
        : of(undefined),
      topTicketCreators: this.showTopCreatorsGraph
        ? this.statisticsService.getTopTicketCreators(request)
        : of(undefined),
    }).pipe(
      finalize(() => {
        this.isLoadingStatistics = false;
      }),
    ).subscribe({
      next: (response) => {
        this.applyStatusDistribution(response.statusDistribution.statuses ?? []);
        this.applyCreatedOverTime(response.createdOverTime.dataPoints ?? []);
        this.applyTicketsByField(response.ticketsByField.fields ?? []);
        this.applyAgentWorkload(response.agentWorkload?.agents ?? []);
        this.applyTopCreators(response.topTicketCreators?.creators ?? []);
      },
      error: (err: any) => {
        this.clearChartData();
        this.statisticsLoadError =
          err?.error?.message ?? err?.message ?? 'Failed to load statistics.';
        this.notificationService.error(this.statisticsLoadError ?? 'Failed to load statistics.');
      },
    });
  }

  private buildRequest(): StatisticsRequest | null {
    if (!this.selectedProjectId || !this.startDateInput || !this.endDateInput) {
      return null;
    }

    if (this.startDateInput > this.endDateInput) {
      this.statisticsLoadError = 'Start date must be before end date.';
      return null;
    }

    const request: StatisticsRequest = {
      projectId: this.selectedProjectId,
      startDate: this.toDayBoundaryIso(this.startDateInput, false),
      endDate: this.toDayBoundaryIso(this.endDateInput, true),
    };

    if (this.activeView === 'my') {
      const userId = this.accessRightsService.getCurrentUserId();
      if (!userId) {
        this.statisticsLoadError = 'Current user is not loaded.';
        return null;
      }
      request.userId = userId;
    }

    return request;
  }

  private applyStatusDistribution(statuses: TicketStatusCount[]): void {
    this.statusLabels = statuses.map((status) => status.statusName ?? 'Unknown');
    const data = statuses.map((status) => status.ticketCount ?? 0);
    this.totalTickets = data.reduce((sum, count) => sum + count, 0);
    this.statusDatasets = [{
      data,
      backgroundColor: this.colors(data.length),
      borderColor: 'rgba(255, 255, 255, 0.16)',
      borderWidth: 1,
    }];
  }

  private applyCreatedOverTime(dataPoints: TicketsCreatedDataPoint[]): void {
    this.createdLabels = dataPoints.map((point) => this.formatDateLabel(point.date));
    this.createdDatasets = [{
      label: 'Tickets',
      data: dataPoints.map((point) => point.ticketCount ?? 0),
      borderColor: '#8ea2ff',
      backgroundColor: 'rgba(142, 162, 255, 0.2)',
      tension: 0.35,
      fill: true,
    }];
  }

  private applyTicketsByField(fields: FieldTicketDistribution[]): void {
    this.fieldCharts = fields.map((field, index) => {
      const values = field.values ?? [];
      return {
        title: `Tickets by ${field.fieldName ?? 'field'}`,
        labels: values.map((value) => value.fieldValueName ?? 'Unknown'),
        datasets: [{
          label: 'Tickets',
          data: values.map((value) => value.ticketCount ?? 0),
          backgroundColor: this.colors(values.length, index),
          borderColor: 'rgba(255, 255, 255, 0.16)',
          borderWidth: 1,
        }],
      };
    });
  }

  private applyAgentWorkload(agents: AgentWorkloadEntry[]): void {
    this.workloadLabels = agents.map((agent) => agent.username ?? 'Unknown');
    this.totalWorklogMinutes = agents.reduce(
      (sum, agent) => sum + (agent.totalMinutes ?? 0),
      0,
    );
    const maxMinutes = Math.max(0, ...agents.map((agent) => Math.abs(agent.totalMinutes ?? 0)));
    const unit = this.resolveWorklogUnit(maxMinutes);
    this.workloadSubtitle = `Logged work by user in ${this.worklogUnitLabel(unit).toLowerCase()}`;
    this.workloadDatasets = [{
      label: this.worklogUnitLabel(unit),
      data: agents.map((agent) => this.convertWorklogValue(agent.totalMinutes ?? 0, unit)),
      backgroundColor: '#7ee7c7',
      borderColor: 'rgba(255, 255, 255, 0.16)',
      borderWidth: 1,
    }];
  }

  private applyTopCreators(creators: TicketCreatorEntry[]): void {
    this.creatorLabels = creators.map((creator) => creator.username ?? 'Unknown');
    this.topCreator = creators[0]?.username ?? '-';
    this.creatorDatasets = [{
      label: 'Tickets',
      data: creators.map((creator) => creator.ticketCount ?? 0),
      backgroundColor: '#f6c177',
      borderColor: 'rgba(255, 255, 255, 0.16)',
      borderWidth: 1,
    }];
  }

  private clearChartData(): void {
    this.statusLabels = [];
    this.statusDatasets = [];
    this.createdLabels = [];
    this.createdDatasets = [];
    this.fieldCharts = [];
    this.workloadLabels = [];
    this.workloadDatasets = [];
    this.creatorLabels = [];
    this.creatorDatasets = [];
    this.totalTickets = 0;
    this.totalWorklogMinutes = 0;
    this.topCreator = '-';
    this.workloadSubtitle = 'Logged work by user';
  }

  private colors(count: number, offset = 0): string[] {
    return Array.from(
      { length: count },
      (_value, index) => this.palette[(index + offset) % this.palette.length],
    );
  }

  private toDateInput(date: Date): string {
    return date.toISOString().slice(0, 10);
  }

  private toDayBoundaryIso(date: string, endOfDay: boolean): string {
    const time = endOfDay ? 'T23:59:59.999' : 'T00:00:00.000';
    return new Date(`${date}${time}`).toISOString();
  }

  private formatDateLabel(date?: string): string {
    if (!date) {
      return '';
    }
    return date.slice(5);
  }

  private resolveWorklogUnit(minutes: number): WorklogUnit {
    if (minutes < 120) {
      return 'minutes';
    }
    if (minutes <= 2880) {
      return 'hours';
    }
    return 'days';
  }

  private worklogUnitLabel(unit: WorklogUnit): string {
    if (unit === 'minutes') {
      return 'Minutes';
    }
    if (unit === 'hours') {
      return 'Hours';
    }
    return 'Days';
  }

  private convertWorklogValue(minutes: number, unit: WorklogUnit): number {
    if (unit === 'minutes') {
      return minutes;
    }
    if (unit === 'hours') {
      return Math.round((minutes / 60) * 10) / 10;
    }
    return Math.round((minutes / 1440) * 100) / 100;
  }

  private formatWorklogDuration(minutes: number): string {
    const sign = minutes < 0 ? '-' : '';
    const absoluteMinutes = Math.abs(minutes);
    const unit = this.resolveWorklogUnit(absoluteMinutes);

    if (unit === 'minutes') {
      return `${sign}${absoluteMinutes} min`;
    }
    if (unit === 'hours') {
      return `${sign}${Math.round((absoluteMinutes / 60) * 10) / 10} h`;
    }

    const days = Math.floor(absoluteMinutes / 1440);
    const remainingHours = Math.round((absoluteMinutes % 1440) / 60);
    if (remainingHours === 0) {
      return `${sign}${days} d`;
    }
    return `${sign}${days} d ${remainingHours} h`;
  }
}
