import { CommonModule } from '@angular/common';
import { Component, DestroyRef, Input, OnChanges, OnInit, SimpleChanges } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ProjectResponse } from '../../../core/api/v1/model/projectResponse';
import { UserResponse } from '../../../core/api/v1/model/userResponse';
import { UserFunctionResponse } from '../../../core/api/v1/model/userFunctionResponse';
import { UserFunctionOnProjectResponse } from '../../../core/api/v1/model/userFunctionOnProjectResponse';
import { UserFunctionOnProjectRequest } from '../../../core/api/v1/model/userFunctionOnProjectRequest';
import { CodebookService } from '../../../services/codebook.service';
import { UserService } from '../../../services/user.service';

export interface FunctionCheckbox {
  function: UserFunctionResponse;
  checked: boolean;
}

@Component({
  selector: 'app-user-functions-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './user-functions-tab.component.html',
  styleUrl: './user-functions-tab.component.scss',
})
export class UserFunctionsTabComponent implements OnInit, OnChanges {

  constructor(
    private readonly codebookService: CodebookService,
    private readonly userService: UserService,
    private readonly destroyRef: DestroyRef,
  ) {}

  @Input() projects: ProjectResponse[] = [];

  selectedProjectId: number | null = null;

  usersOnProject: UserResponse[] = [];
  selectedUserId: number | null = null;

  allFunctions: UserFunctionResponse[] = [];
  userFunctionsOnProject: UserFunctionOnProjectResponse[] = [];
  functionCheckboxes: FunctionCheckbox[] = [];

  isSaving = false;
  saveOk: string | null = null;
  saveError: string | null = null;

  get singleProject(): boolean {
    return this.projects.length === 1;
  }

  ngOnInit(): void {
    this.loadAllFunctions();
    this.autoSelectSingleProject();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['projects']) {
      this.autoSelectSingleProject();
    }
  }

  onProjectChange(): void {
    this.selectedUserId = null;
    this.userFunctionsOnProject = [];
    this.functionCheckboxes = this.allFunctions.map(f => ({ function: f, checked: false }));
    this.clearStatus();
    if (this.selectedProjectId) {
      this.loadUsersOnProject(this.selectedProjectId);
    } else {
      this.usersOnProject = [];
    }
  }

  onUserChange(): void {
    this.clearStatus();
    if (this.selectedUserId) {
      this.loadUserFunctions(this.selectedUserId);
    } else {
      this.userFunctionsOnProject = [];
      this.functionCheckboxes = this.allFunctions.map(f => ({ function: f, checked: false }));
    }
  }

  confirmChanges(): void {
    if (!this.selectedUserId || !this.selectedProjectId) return;

    this.isSaving = true;
    this.clearStatus();

    const requests: UserFunctionOnProjectRequest[] = this.functionCheckboxes.map(item => ({
      userId: this.selectedUserId!,
      projectId: this.selectedProjectId!,
      userFunctionId: item.function.id,
      selected: item.checked,
    }));

    this.userService
      .setUserFunctionsForUser(this.selectedUserId, requests)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.userFunctionsOnProject = updated;
          this.refreshCheckboxes();
          this.isSaving = false;
          this.saveOk = 'User functions saved successfully.';
        },
        error: () => {
          this.isSaving = false;
          this.saveError = 'Failed to save user functions.';
        },
      });
  }

  private loadAllFunctions(): void {
    this.codebookService
      .getUserFunctions()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((functions) => {
        this.allFunctions = functions;
      });
  }

  private loadUsersOnProject(projectId: number): void {
    this.userService
      .getUsersByProjectId(projectId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((users) => {
        this.usersOnProject = users;
      });
  }

  private loadUserFunctions(userId: number): void {
    this.userService
      .getUserFunctionsForUser(userId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((ufps) => {
        this.userFunctionsOnProject = ufps;
        this.refreshCheckboxes();
      });
  }

  private autoSelectSingleProject(): void {
    if (this.singleProject) {
      this.selectedProjectId = this.projects[0].id!;
      this.onProjectChange();
    }
  }

  private refreshCheckboxes(): void {
    const activeIds = new Set(
      this.userFunctionsOnProject
        .filter(ufp => ufp.userId === this.selectedUserId && ufp.projectId === this.selectedProjectId)
        .map(ufp => ufp.userFunctionId)
    );
    this.functionCheckboxes = this.allFunctions.map(f => ({
      function: f,
      checked: activeIds.has(f.id),
    }));
  }

  private clearStatus(): void {
    this.saveOk = null;
    this.saveError = null;
  }
}
