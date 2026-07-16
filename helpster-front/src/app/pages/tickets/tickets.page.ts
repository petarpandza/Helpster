import { Component, DestroyRef, inject, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ActivatedRoute, Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TicketResponse, TicketFilter, TicketSort, TicketStatusResponse, ProjectResponse, UserResponse } from '../../core/api/v1';
import { TicketService } from '../../services/ticket.service';
import { NotificationService } from '../../services/notification.service';
import { AccessRightsService } from '../../services/access-rights.service';
import { ArticleService } from '../../services/article.service';
import { CodebookService } from '../../services/codebook.service';
import { ProjectService } from '../../services/project.service';
import { UserService } from '../../services/user.service';
import { TicketsListTabComponent } from './tickets-list-tab/tickets-list-tab.component';
import { TicketsOverviewTabComponent } from './tickets-overview-tab/tickets-overview-tab.component';
import {
  AssignAgentModalComponent,
  AssignAgentModalData,
  AssignAgentModalResult,
} from './assign-agent-modal/assign-agent-modal.component';
import {
  SendToDevelopmentModalComponent,
  SendToDevelopmentModalData,
  SendToDevelopmentModalResult,
} from './send-to-development-modal/send-to-development-modal.component';
import {
  AddNoteModalComponent,
  AddNoteModalData,
  AddNoteModalResult,
} from './add-note-modal/add-note-modal.component';
import {
  AddWorklogModalComponent,
  AddWorklogModalData,
  AddWorklogModalResult,
} from './add-worklog-modal/add-worklog-modal.component';
import {
  TicketFiltersModalComponent,
  TicketFiltersModalData,
  TicketFiltersModalResult,
} from './ticket-filters-modal/ticket-filters-modal.component';
import {
  ChangeFieldValuesModalComponent,
  ChangeFieldValuesModalData,
  ChangeFieldValuesModalResult,
} from './change-field-values-modal/change-field-values-modal.component';
import { HelpsterConstants } from '../../helpster.constants';

type TicketsView = 'list' | 'overview';
type TicketActionKey =
  | 'addNote'
  | 'addWorklog'
  | 'answerTicket'
  | 'supplementTicket'
  | 'changeTicketInfo'
  | 'assignAgent'
  | 'sendToDevelopment'
  | 'printTicket';

interface TicketActionState {
  show: boolean;
  disabled: boolean;
}

@Component({
  selector: 'app-tickets-page',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatTooltipModule,
    TicketsListTabComponent,
    TicketsOverviewTabComponent,
  ],
  templateUrl: './tickets.page.html',
  styleUrl: './tickets.page.scss',
})
export class TicketsPageComponent implements OnInit {
  private readonly ticketService = inject(TicketService);
  private readonly notificationService = inject(NotificationService);
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly articleService = inject(ArticleService);
  private readonly codebookService = inject(CodebookService);
  private readonly projectService = inject(ProjectService);
  private readonly userService = inject(UserService);
  private readonly dialog = inject(MatDialog);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  @ViewChild(TicketsOverviewTabComponent)
  private readonly overviewTabComponent?: TicketsOverviewTabComponent;

  activeView: TicketsView = 'list';
  tickets: TicketResponse[] = [];
  selectedOverviewTicket: TicketResponse | null = null;
  isLoadingTickets = false;
  isLoadingProjects = false;
  projects: ProjectResponse[] = [];
  selectedProjectId: number | null = null;
  selectedProject?: ProjectResponse;
  showProjectDropdown = false;
  readonly pageSize = 25;
  pageIndex = 0;
  totalCount = 0;
  sort: TicketSort = {
    field: TicketSort.FieldEnum.CreatedAt,
    direction: TicketSort.DirectionEnum.Desc,
  };
  filter: TicketFilter = {};
  searchTerm = '';
  ticketStatuses: TicketStatusResponse[] = [];
  ticketCreators: UserResponse[] = [];
  ticketAgents: UserResponse[] = [];
  readonly actionOrder: TicketActionKey[] = [
    'supplementTicket',
    'assignAgent',
    'sendToDevelopment',
    'changeTicketInfo',
    'addWorklog',
    'addNote',
    'answerTicket',
    'printTicket',
  ];
  readonly actionMeta: Record<TicketActionKey, { icon: string; label: string }> = {
    addNote: { icon: 'note_add', label: 'Add note' },
    addWorklog: { icon: 'timer', label: 'Add worklog' },
    answerTicket: { icon: 'reply', label: 'Answer ticket' },
    supplementTicket: { icon: 'post_add', label: 'Supplement ticket' },
    changeTicketInfo: { icon: 'edit_square', label: 'Change ticket info' },
    assignAgent: { icon: 'person_add', label: 'Assign agent' },
    sendToDevelopment: { icon: 'bug_report', label: 'Send to development' },
    printTicket: { icon: 'print', label: 'Print ticket' },
  };
  actionStates: Record<TicketActionKey, TicketActionState> = this.createDefaultActionStates();
  private pendingRouteTicketId: number | null = null;
  private loadedRouteTicketId: number | null = null;
  private routeSelectionTicketId: number | null = null;

  ngOnInit(): void {
    this.watchRoute();
    this.loadTicketStatuses();
    this.loadProjects();
  }

  get projectSelectValue(): string {
    return this.selectedProjectId != null ? String(this.selectedProjectId) : '';
  }

  get hasActiveFilters(): boolean {
    return this.hasAnyFilter(this.filter);
  }

  private watchRoute(): void {
    this.route.paramMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const view = this.parseViewParam(params.get('view'));
        if (!view) {
          void this.router.navigate(['/tickets', 'list'], { replaceUrl: true });
          return;
        }
        this.activeView = view;
      });

    this.route.queryParamMap
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((params) => {
        const ticketId = this.parseTicketIdParam(params.get('ticketId'));
        this.pendingRouteTicketId = ticketId;

        if (ticketId === null) {
          this.loadedRouteTicketId = null;
          this.routeSelectionTicketId = null;
          return;
        }

        if (this.route.snapshot.paramMap.get('view') !== 'overview') {
          void this.router.navigate(['/tickets', 'overview'], {
            queryParams: { ticketId },
            replaceUrl: true,
          });
        }

        this.activeView = 'overview';
        if (ticketId === this.selectedOverviewTicket?.id) {
          this.loadedRouteTicketId = ticketId;
          this.routeSelectionTicketId = null;
          return;
        }
        this.routeSelectionTicketId = ticketId;
        if (this.projects.length && this.loadedRouteTicketId !== ticketId) {
          this.loadTicketFromRoute(ticketId);
        }
      });
  }

  private parseViewParam(view: string | null): TicketsView | null {
    return view === 'list' || view === 'overview' ? view : null;
  }

  private parseTicketIdParam(value: string | null): number | null {
    if (!value) {
      return null;
    }
    const ticketId = Number(value);
    return Number.isInteger(ticketId) && ticketId > 0 ? ticketId : null;
  }

  openFiltersModal(): void {
    if (!this.selectedProjectId || !this.ticketStatuses.length) {
      return;
    }

    const dialogRef = this.dialog.open<
      TicketFiltersModalComponent,
      TicketFiltersModalData,
      TicketFiltersModalResult
    >(TicketFiltersModalComponent, {
      width: '540px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: {
        statuses: this.ticketStatuses,
        selectedStatusIds: [...(this.filter.statusIds ?? [])],
        creators: this.ticketCreators,
        selectedClientIds: [...(this.filter.clientIds ?? [])],
        agents: this.ticketAgents,
        selectedAgentIds: [...(this.filter.agentIds ?? [])],
        selectedCreatedAtStart: this.dateTimeToDateInput(this.filter.createdAtStart),
        selectedCreatedAtEnd: this.dateTimeToDateInput(this.filter.createdAtEnd),
        showAgentFilter: this.accessRightsService.hasFunctionOnProject(
          HelpsterConstants.FUNCTION_ANSWER_TICKET,
          this.selectedProjectId,
        ),
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (!result) {
        return;
      }

      this.filter = this.buildTicketFilter(result);
      this.pageIndex = 0;
      this.loadTickets();
    });
  }

  onProjectChange(event: Event): void {
    const value = Number((event.target as HTMLSelectElement | null)?.value);
    if (!Number.isFinite(value) || value <= 0) {
      return;
    }
    this.selectProject(value);
  }

  setActiveView(view: TicketsView): void {
    this.activeView = view;
    const queryParams =
      view === 'overview' && this.selectedOverviewTicket?.id
        ? { ticketId: this.selectedOverviewTicket.id }
        : {};
    void this.router.navigate(['/tickets', view], { queryParams });
  }

  onPageChange(pageIndex: number): void {
    this.pageIndex = pageIndex;
    this.loadTickets();
  }

  onSortChange(sort: TicketSort): void {
    this.sort = sort;
    this.pageIndex = 0;
    this.loadTickets();
  }

  applySearch(): void {
    const search = this.searchTerm.trim();
    this.filter = { ...this.filter };

    if (search) {
      this.filter.search = search;
    } else {
      delete this.filter.search;
    }

    this.pageIndex = 0;
    this.loadTickets();
  }

  onSearchInput(): void {
    if (!this.searchTerm.trim() && this.filter.search?.trim()) {
      this.applySearch();
    }
  }

  onOverviewTicketSelected(ticket: TicketResponse | null): void {
    if (
      this.routeSelectionTicketId !== null &&
      ticket?.id !== this.routeSelectionTicketId
    ) {
      return;
    }

    if (ticket?.id === this.routeSelectionTicketId) {
      this.routeSelectionTicketId = null;
    }

    this.selectedOverviewTicket = ticket;
    this.updateActionStates(ticket);
    this.updateOverviewTicketUrl(ticket);
  }

  onOverviewTicketUpdated(updated: TicketResponse): void {
    const id = updated.id;
    if (id !== null && id !== undefined) {
      const idx = this.tickets.findIndex((t) => t.id === id);
      if (idx !== -1) {
        this.tickets[idx] = updated;
        this.tickets = [...this.tickets];
      }
    }
    if (this.selectedOverviewTicket?.id === updated.id) {
      this.selectedOverviewTicket = updated;
      this.updateActionStates(updated);
    }
  }

  getActionState(action: TicketActionKey): TicketActionState {
    return this.actionStates[action];
  }

  onAction(action: TicketActionKey): void {
    if (action === 'addNote') {
      this.openAddNoteModal();
      return;
    }
    if (action === 'addWorklog') {
      this.openAddWorklogModal();
      return;
    }
    if (action === 'answerTicket') {
      this.createAnswerDraftArticle();
      return;
    }
    if (action === 'supplementTicket') {
      this.createSupplementDraftArticle();
      return;
    }
    if (action === 'assignAgent') {
      this.openAssignAgentModal();
      return;
    }
    if (action === 'sendToDevelopment') {
      this.openSendToDevelopmentModal();
      return;
    }
    if (action === 'changeTicketInfo') {
      this.openChangeFieldValuesModal();
      return;
    }
    if (action === 'printTicket') {
      this.openTicketPdf();
    }
  }

  private openAssignAgentModal(): void {
    if (!this.selectedOverviewTicket) return;

    const dialogRef = this.dialog.open<
      AssignAgentModalComponent,
      AssignAgentModalData,
      AssignAgentModalResult
    >(AssignAgentModalComponent, {
      width: '540px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: { ticket: this.selectedOverviewTicket },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.updatedTicket) {
        const idx = this.tickets.findIndex((t) => t.id === result.updatedTicket.id);
        if (idx !== -1) {
          this.tickets[idx] = result.updatedTicket;
          this.tickets = [...this.tickets];
        }
        if (this.selectedOverviewTicket?.id === result.updatedTicket.id) {
          this.selectedOverviewTicket = result.updatedTicket;
          this.updateActionStates(result.updatedTicket);
        }
      }
    });
  }

  private loadTicketStatuses(): void {
    this.codebookService.getTicketStatuses().subscribe({
      next: (statuses) => {
        this.ticketStatuses = statuses ?? [];
      },
      error: () => {
        this.ticketStatuses = [];
      },
    });
  }

  private loadFilterUsers(projectId: number): void {
    this.userService.getTicketCreatorsForProject(projectId).subscribe({
      next: (creators) => {
        this.ticketCreators = creators ?? [];
      },
      error: () => {
        this.ticketCreators = [];
        this.notificationService.error('Failed to load ticket creators.');
      },
    });

    if (!this.accessRightsService.hasFunctionOnProject(HelpsterConstants.FUNCTION_ANSWER_TICKET, projectId)) {
      this.ticketAgents = [];
      return;
    }

    this.userService.getAgentsForProject(projectId).subscribe({
      next: (agents) => {
        this.ticketAgents = agents ?? [];
      },
      error: () => {
        this.ticketAgents = [];
        this.notificationService.error('Failed to load ticket agents.');
      },
    });
  }

  private buildTicketFilter(result: TicketFiltersModalResult): TicketFilter {
    const filter: TicketFilter = {};
    const search = this.searchTerm.trim();

    if (search) {
      filter.search = search;
    }

    if (result.statusIds.length) {
      filter.statusIds = result.statusIds;
    }
    if (result.createdAtStart) {
      filter.createdAtStart = this.toDayBoundaryIso(result.createdAtStart, false);
    }
    if (result.createdAtEnd) {
      filter.createdAtEnd = this.toDayBoundaryIso(result.createdAtEnd, true);
    }
    if (result.clientIds.length) {
      filter.clientIds = result.clientIds;
    }
    if (result.agentIds.length) {
      filter.agentIds = result.agentIds;
    }

    return filter;
  }

  private hasAnyFilter(filter?: TicketFilter): boolean {
    return !!filter && (
      (filter.statusIds?.length ?? 0) > 0 ||
      !!filter.createdAtStart ||
      !!filter.createdAtEnd ||
      (filter.clientIds?.length ?? 0) > 0 ||
      (filter.agentIds?.length ?? 0) > 0 ||
      !!filter.search?.trim()
    );
  }

  private dateTimeToDateInput(value?: string): string {
    return value?.slice(0, 10) ?? '';
  }

  private toDayBoundaryIso(date: string, endOfDay: boolean): string {
    const time = endOfDay ? 'T23:59:59.999' : 'T00:00:00.000';
    return new Date(`${date}${time}`).toISOString();
  }

  private loadProjects(): void {
    this.isLoadingProjects = true;

    this.projectService.getAllocatedProjects().subscribe({
      next: (projects) => {
        this.projects = projects ?? [];
        this.isLoadingProjects = false;
        this.showProjectDropdown = this.projects.length >= 2;

        if (this.pendingRouteTicketId !== null) {
          this.loadTicketFromRoute(this.pendingRouteTicketId);
          return;
        }

        if (this.projects.length === 1) {
          this.selectProject(this.projects[0].id!);
          return;
        }

        this.clearProjectSelection();
      },
      error: (err: any) => {
        this.notificationService.error(
          err?.error?.message ?? err?.message ?? 'Failed to load projects.',
        );
        this.isLoadingProjects = false;
      },
    });
  }

  private selectProject(projectId: number, keepSelectedTicket = false): void {
    const projectChanged = this.selectedProjectId !== projectId;
    this.selectedProjectId = projectId;
    this.selectedProject = this.projects.find((project) => project.id === projectId);
    this.pageIndex = 0;
    if (projectChanged) {
      this.filter = {};
      this.searchTerm = '';
      this.ticketCreators = [];
      this.ticketAgents = [];
      if (!keepSelectedTicket) {
        this.pendingRouteTicketId = null;
        this.loadedRouteTicketId = null;
        this.routeSelectionTicketId = null;
        this.selectedOverviewTicket = null;
        this.actionStates = this.createDefaultActionStates();
        this.updateOverviewTicketUrl(null);
      }
    }
    this.loadFilterUsers(projectId);
    this.loadTickets();
  }

  private loadTickets(): void {
    if (this.selectedProjectId == null || this.selectedProjectId <= 0) {
      return;
    }

    this.isLoadingTickets = true;
    const request = {
      projectId: this.selectedProjectId,
      offset: this.pageIndex * this.pageSize,
      limit: this.pageSize,
      sort: this.sort,
      filter: this.hasAnyFilter(this.filter) ? this.filter : undefined,
    };

    this.ticketService.getTickets(request).subscribe({
      next: (response) => {
        this.tickets = response.tickets ?? [];
        this.totalCount = response.totalCount ?? this.tickets.length;
        this.isLoadingTickets = false;

        const selectedId = this.selectedOverviewTicket?.id;
        if (selectedId !== null && selectedId !== undefined) {
          const selectedTicketOnPage = this.tickets.find((ticket) => ticket.id === selectedId);
          if (selectedTicketOnPage) {
            this.selectedOverviewTicket = selectedTicketOnPage;
            this.updateActionStates(selectedTicketOnPage);
          }
        }

        if (!this.tickets.length && !this.selectedOverviewTicket) {
          this.selectedOverviewTicket = null;
          this.actionStates = this.createDefaultActionStates();
        }
      },
      error: (err: any) => {
        const errorMessage =
          err?.error?.message ?? err?.message ?? 'Failed to load tickets.';
        this.notificationService.error(errorMessage);
        this.isLoadingTickets = false;
      },
    });
  }

  private loadTicketFromRoute(ticketId: number): void {
    this.loadedRouteTicketId = ticketId;
    this.routeSelectionTicketId = ticketId;
    this.isLoadingTickets = true;

    this.ticketService.getTicket(ticketId).subscribe({
      next: (ticket) => {
        if (this.pendingRouteTicketId !== ticketId) {
          return;
        }

        const projectId = ticket.projectId;
        if (projectId === null || projectId === undefined) {
          this.isLoadingTickets = false;
          this.routeSelectionTicketId = null;
          this.notificationService.error('Ticket link is missing project information.');
          this.selectDefaultProject();
          return;
        }

        const project = this.projects.find((p) => p.id === projectId);
        if (!project) {
          this.isLoadingTickets = false;
          this.routeSelectionTicketId = null;
          this.notificationService.error('Ticket is not available in your allocated projects.');
          this.selectDefaultProject();
          return;
        }

        this.selectedOverviewTicket = ticket;
        this.updateActionStates(ticket);
        this.isLoadingTickets = false;
        this.selectProject(projectId, true);
      },
      error: (err: any) => {
        if (this.pendingRouteTicketId !== ticketId) {
          return;
        }

        this.loadedRouteTicketId = null;
        this.routeSelectionTicketId = null;
        this.isLoadingTickets = false;
        const errorMessage =
          err?.error?.message ?? err?.message ?? 'Failed to load ticket from link.';
        this.notificationService.error(errorMessage);
        this.selectDefaultProject();
      },
    });
  }

  private selectDefaultProject(): void {
    if (this.projects.length === 1 && this.projects[0].id) {
      this.selectProject(this.projects[0].id);
      return;
    }

    this.clearProjectSelection();
  }

  private clearProjectSelection(): void {
    this.selectedProjectId = null;
    this.selectedProject = undefined;
    this.tickets = [];
    this.totalCount = 0;
    this.selectedOverviewTicket = null;
    this.ticketCreators = [];
    this.ticketAgents = [];
    this.actionStates = this.createDefaultActionStates();
  }

  private updateOverviewTicketUrl(ticket: TicketResponse | null): void {
    if (this.activeView !== 'overview') {
      return;
    }

    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ticketId: ticket?.id ?? null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  private createDefaultActionStates(): Record<TicketActionKey, TicketActionState> {
    return {
      addNote: { show: false, disabled: true },
      answerTicket: { show: false, disabled: true },
      supplementTicket: { show: false, disabled: true },
      changeTicketInfo: { show: false, disabled: true },
      addWorklog: { show: false, disabled: true },
      assignAgent: { show: false, disabled: true },
      sendToDevelopment: { show: false, disabled: true },
      printTicket: { show: false, disabled: true },
    };
  }

  private updateActionStates(ticket: TicketResponse | null): void {
    if (!ticket) {
      this.actionStates = this.createDefaultActionStates();
      return;
    }

    const isClosedTicket =
      ticket.statusId === HelpsterConstants.STATUS_CLOSED ||
      ticket.statusId === HelpsterConstants.STATUS_CANCELLED;
    const isNewTicket = ticket.statusId === HelpsterConstants.STATUS_NEW_TICKET;
    const currentUserId = this.accessRightsService.getCurrentUserId();
    const isCurrentAgent = currentUserId !== null && ticket.agentId === currentUserId;
    const canAnswerTicket = this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_ANSWER_TICKET,
      ticket.projectId!,
    );
    const canAssignAgent = this.accessRightsService.hasFunctionOnProject(HelpsterConstants.FUNCTION_ASSIGN_AGENT, ticket.projectId!);
    const canSendToDevelopment = this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_SEND_TO_DEVELOPMENT,
      ticket.projectId!,
    );
    const canAddNote =
      this.accessRightsService.hasFunctionOnProject(HelpsterConstants.FUNCTION_ADD_NOTE, ticket.projectId!) ||
      this.accessRightsService.hasFunctionOnProject(HelpsterConstants.FUNCTION_ANSWER_TICKET, ticket.projectId!);
    const canSupplementTicket = this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_SUPPLEMENT_TICKET,
      ticket.projectId!,
    );
    const isTicketAuthor = currentUserId !== null && ticket.clientId === currentUserId;
    const canChangeTicketFields = this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_CHANGE_TICKET_FIELDS,
      ticket.projectId!,
    );
    const canAddWorklog = this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_ADD_WORKLOG,
      ticket.projectId!,
    );
    const canPrintTicket = this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_PRINT_TICKET,
      ticket.projectId!,
    );
    const isAssigned = ticket.agentId !== null && ticket.agentId !== undefined;

    this.actionStates = {
      addNote: { show: canAddNote, disabled: isClosedTicket || isNewTicket },
      addWorklog: { show: canAddWorklog, disabled: !isAssigned },
      answerTicket: { show: canAnswerTicket, disabled: isClosedTicket || !isCurrentAgent },
      supplementTicket: { show: canSupplementTicket && isTicketAuthor, disabled: isClosedTicket },
      changeTicketInfo: { show: canChangeTicketFields, disabled: isClosedTicket },
      assignAgent: { show: canAssignAgent, disabled: false },
      sendToDevelopment: {
        show: canSendToDevelopment,
        disabled: isClosedTicket || isNewTicket,
      },
      printTicket: { show: canPrintTicket, disabled: false },
    };
  }

  private openTicketPdf(): void {
    const ticket = this.selectedOverviewTicket;
    if (!ticket?.id) {
      return;
    }

    const target = window.open('', '_blank');
    if (!target) {
      this.notificationService.error('Please allow pop-ups to open the ticket PDF.');
      return;
    }
    target.opener = null;

    this.ticketService.printTicket({ ticketId: ticket.id }).subscribe({
      next: async (response) => {
        const blob = response.body;
        if (!blob) {
          target.close();
          this.notificationService.error('Ticket PDF was empty.');
          return;
        }

        if (this.isJsonBlob(blob)) {
          target.close();
          const message = await this.readBlobErrorMessage(blob);
          this.notificationService.error(message);
          return;
        }

        const pdfBlob = blob.type === 'application/pdf'
          ? blob
          : new Blob([blob], { type: 'application/pdf' });
        const url = window.URL.createObjectURL(pdfBlob);
        target.location.href = url;
        window.setTimeout(() => window.URL.revokeObjectURL(url), 60_000);
      },
      error: async (err: any) => {
        target.close();
        const message = err?.error instanceof Blob
          ? await this.readBlobErrorMessage(err.error)
          : err?.error?.message ?? err?.message ?? 'Failed to open ticket PDF.';
        this.notificationService.error(message);
      },
    });
  }

  private isJsonBlob(blob: Blob): boolean {
    return blob.type.includes('json') || blob.type.includes('problem+json');
  }

  private async readBlobErrorMessage(blob: Blob): Promise<string> {
    try {
      const text = await blob.text();
      const parsed = JSON.parse(text) as { message?: string };
      return parsed.message ?? 'Failed to open ticket PDF.';
    } catch {
      return 'Failed to open ticket PDF.';
    }
  }

  private openChangeFieldValuesModal(): void {
    if (!this.selectedOverviewTicket || !this.selectedProject) {
      return;
    }

    const dialogRef = this.dialog.open<
      ChangeFieldValuesModalComponent,
      ChangeFieldValuesModalData,
      ChangeFieldValuesModalResult
    >(ChangeFieldValuesModalComponent, {
      width: '540px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: {
        ticket: this.selectedOverviewTicket,
        project: this.selectedProject,
      },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.updatedTicket) {
        const idx = this.tickets.findIndex((t) => t.id === result.updatedTicket.id);
        if (idx !== -1) {
          this.tickets[idx] = result.updatedTicket;
          this.tickets = [...this.tickets];
        }
        if (this.selectedOverviewTicket?.id === result.updatedTicket.id) {
          this.selectedOverviewTicket = result.updatedTicket;
          this.updateActionStates(result.updatedTicket);
        }
        this.overviewTabComponent?.refreshSelectedTicketArticles();
      }
    });
  }

  private openAddNoteModal(): void {
    if (!this.selectedOverviewTicket) return;

    const dialogRef = this.dialog.open<
      AddNoteModalComponent,
      AddNoteModalData,
      AddNoteModalResult
    >(AddNoteModalComponent, {
      width: '540px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: { ticket: this.selectedOverviewTicket },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.success) {
        this.overviewTabComponent?.refreshSelectedTicketArticles();
      }
    });
  }

  private openAddWorklogModal(): void {
    if (!this.selectedOverviewTicket) return;

    const dialogRef = this.dialog.open<
      AddWorklogModalComponent,
      AddWorklogModalData,
      AddWorklogModalResult
    >(AddWorklogModalComponent, {
      width: '640px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: { ticket: this.selectedOverviewTicket },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.success) {
        this.overviewTabComponent?.refreshSelectedTicketArticles();
      }
    });
  }

  private openSendToDevelopmentModal(): void {
    if (!this.selectedOverviewTicket) return;

    const dialogRef = this.dialog.open<
      SendToDevelopmentModalComponent,
      SendToDevelopmentModalData,
      SendToDevelopmentModalResult
    >(SendToDevelopmentModalComponent, {
      width: '540px',
      maxWidth: 'calc(100vw - 2rem)',
      panelClass: 'app-dialog',
      autoFocus: 'dialog',
      restoreFocus: true,
      data: { ticket: this.selectedOverviewTicket },
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.updatedTicket) {
        const idx = this.tickets.findIndex((t) => t.id === result.updatedTicket.id);
        if (idx !== -1) {
          this.tickets[idx] = result.updatedTicket;
          this.tickets = [...this.tickets];
        }
        if (this.selectedOverviewTicket?.id === result.updatedTicket.id) {
          this.selectedOverviewTicket = result.updatedTicket;
          this.updateActionStates(result.updatedTicket);
        }
      }
    });
  }

  private createAnswerDraftArticle(): void {
    const ticket = this.selectedOverviewTicket;
    if (!ticket?.id) {
      return;
    }

    this.articleService
      .createArticle({
        ticketId: ticket.id,
        articleTypeId: HelpsterConstants.ARTICLE_ANSWER_DRAFT,
        title: 'Answer draft',
        description: '',
      })
      .subscribe({
        next: () => {
          this.notificationService.success('Answer draft article created.');
          this.overviewTabComponent?.refreshSelectedTicketArticles();
        },
        error: (err: any) => {
          const errorMessage =
            err?.error?.message ?? err?.message ?? 'Failed to create answer draft article.';
          this.notificationService.error(errorMessage);
        },
      });
  }

  private createSupplementDraftArticle(): void {
    const ticket = this.selectedOverviewTicket;
    if (!ticket?.id) {
      return;
    }

    this.articleService
      .createArticle({
        ticketId: ticket.id,
        articleTypeId: HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT,
        title: 'Additional info draft',
        description: '',
      })
      .subscribe({
        next: () => {
          this.notificationService.success('Additional info draft created.');
          this.overviewTabComponent?.refreshSelectedTicketArticles();
        },
        error: (err: any) => {
          const errorMessage =
            err?.error?.message ?? err?.message ?? 'Failed to create additional info draft.';
          this.notificationService.error(errorMessage);
        },
      });
  }
}
