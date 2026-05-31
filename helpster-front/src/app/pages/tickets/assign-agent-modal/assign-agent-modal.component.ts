import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { UserResponse, TicketResponse } from '../../../core/api/v1';
import { UserService } from '../../../services/user.service';
import { TicketService } from '../../../services/ticket.service';
import { NotificationService } from '../../../services/notification.service';
import { AccessRightsService } from '../../../services/access-rights.service';

export interface AssignAgentModalData {
  ticket: TicketResponse;
}

export interface AssignAgentModalResult {
  updatedTicket: TicketResponse;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, MatDialogModule, MatTooltipModule],
  templateUrl: './assign-agent-modal.component.html',
  styleUrl: './assign-agent-modal.component.scss',
})
export class AssignAgentModalComponent implements OnInit {
  protected readonly data = inject<AssignAgentModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<AssignAgentModalComponent, AssignAgentModalResult>);
  private readonly userService = inject(UserService);
  private readonly ticketService = inject(TicketService);
  private readonly notification = inject(NotificationService);
  private readonly accessRightsService = inject(AccessRightsService);

  agents: UserResponse[] = [];
  selectedAgentId: number | null = null;
  assignMessage = '';
  isLoadingAgents = false;
  isSubmitting = false;

  readonly maxMessageLength = 5000;

  get canAssignToMyself(): boolean {
    if (this.isLoadingAgents || this.isSubmitting) {
      return false;
    }
    const currentUserId = this.accessRightsService.getCurrentUserId();
    return currentUserId != null && this.agents.some((a) => a.id === currentUserId);
  }

  get assignToMyselfTooltip(): string {
    if (this.isLoadingAgents) {
      return 'Loading agents…';
    }
    if (this.isSubmitting) {
      return 'Assignment in progress…';
    }
    const currentUserId = this.accessRightsService.getCurrentUserId();
    if (currentUserId != null && this.data.ticket.agentId === currentUserId) {
      return 'You are already assigned to this ticket.';
    }
    if (!this.canAssignToMyself) {
      return 'You are not available as an agent for this project.';
    }
    return 'Assign to myself';
  }

  ngOnInit(): void {
    this.loadAgents();
  }

  onAssignToMyself(): void {
    if (!this.canAssignToMyself) {
      return;
    }
    const currentUserId = this.accessRightsService.getCurrentUserId();
    this.selectedAgentId = currentUserId;
  }

  onSubmit(): void {
    if (this.selectedAgentId == null) {
      this.notification.warn('Please select an agent.');
      return;
    }

    this.isSubmitting = true;
    this.ticketService
      .assignAgent({
        ticketId: this.data.ticket.id!,
        agentId: this.selectedAgentId,
        assignMessage: this.assignMessage.trim() || undefined,
      })
      .subscribe({
        next: (updatedTicket) => {
          this.isSubmitting = false;
          this.notification.success('Agent assigned successfully.');
          this.dialogRef.close({ updatedTicket });
        },
        error: (err: any) => {
          this.isSubmitting = false;
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to assign agent.',
          );
        },
      });
  }

  close(): void {
    this.dialogRef.close();
  }

  private loadAgents(): void {
    const projectId = this.data.ticket.projectId;
    if (projectId == null) {
      this.agents = [];
      return;
    }

    this.isLoadingAgents = true;
    this.userService.getAgentsForProject(projectId).subscribe({
      next: (agents) => {
        const currentAgentId = this.data.ticket.agentId;
        this.agents = (agents ?? []).filter((a) => a.id !== currentAgentId);
        this.isLoadingAgents = false;
      },
      error: (err: any) => {
        this.isLoadingAgents = false;
        this.notification.error(
          err?.error?.message ?? err?.message ?? 'Failed to load agents.',
        );
      },
    });
  }

}
