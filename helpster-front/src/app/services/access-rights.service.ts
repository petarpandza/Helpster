import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, map, tap } from 'rxjs';
import { CurrentUserResponse, UserFunctionOnProjectResponse } from '../core/api/v1';
import { UserService } from './user.service';

type ProjectFunctionsMap = Record<number, UserFunctionOnProjectResponse[]>;

export interface CurrentUserInfo {
  userId: number;
  username: string;
  firstName: string;
  lastName: string;
}

@Injectable({ providedIn: 'root' })
export class AccessRightsService {
  private static readonly SESSION_KEY = 'currentUserProjectFunctions';
  private static readonly USER_SESSION_KEY = 'currentUserInfo';
  private currentUserProjectFunctions: ProjectFunctionsMap = {};
  private currentUserInfo: CurrentUserInfo | null = null;
  private readonly projectFunctionsChanged = new BehaviorSubject<void>(undefined);
  readonly projectFunctions$ = this.projectFunctionsChanged.asObservable();

  constructor(private readonly userService: UserService) {
    this.currentUserProjectFunctions = this.readFromSession();
    this.currentUserInfo = this.readUserInfoFromSession();
  }

  initializeForUser(userId: number): Observable<ProjectFunctionsMap> {
    return this.userService.getUserFunctionsForUser(userId).pipe(
      map((functions) => this.buildProjectFunctionsMap(functions ?? [])),
      tap((projectFunctionsMap) => this.setProjectFunctionsMap(projectFunctionsMap)),
    );
  }

  initializeForCurrentUser(): Observable<ProjectFunctionsMap> {
    return this.userService.getUserFunctionsForCurrentUser().pipe(
      tap((response: CurrentUserResponse) => this.setCurrentUserInfo(response)),
      map((response: CurrentUserResponse) => this.buildProjectFunctionsMap(response.functions ?? [])),
      tap((projectFunctionsMap) => this.setProjectFunctionsMap(projectFunctionsMap)),
    );
  }

  getCurrentUserId(): number | null {
    return this.currentUserInfo?.userId ?? null;
  }

  getCurrentUserInfo(): CurrentUserInfo | null {
    return this.currentUserInfo;
  }

  setUserFunctionsForSession(functions: UserFunctionOnProjectResponse[]): void {
    const projectFunctionsMap = this.buildProjectFunctionsMap(functions ?? []);
    this.setProjectFunctionsMap(projectFunctionsMap);
  }

  getProjectFunctionsMap(): ProjectFunctionsMap {
    return this.currentUserProjectFunctions;
  }

  getProjectFunctionsAsMap(): Map<number, UserFunctionOnProjectResponse[]> {
    return new Map(
      Object.entries(this.currentUserProjectFunctions).map(([projectId, functions]) => [
        Number(projectId),
        functions,
      ]),
    );
  }

  getFunctionsForProject(projectId: number): UserFunctionOnProjectResponse[] {
    return this.currentUserProjectFunctions[projectId] ?? [];
  }

  hasFunctionOnProject(functionId: number, projectId: number): boolean {
    return this.getFunctionsForProject(projectId).some(
      (f) => f.userFunctionId === functionId && f.selected !== false,
    );
  }

  hasFunctionOnAnyProject(functionId: number): boolean {
    return Object.values(this.currentUserProjectFunctions).some((functions) =>
      functions.some((f) => f.userFunctionId === functionId && f.selected !== false),
    );
  }

  hasAnyFunctionOnAnyProject(...functionIds: number[]): boolean {
    return functionIds.some((functionId) => this.hasFunctionOnAnyProject(functionId));
  }

  hasFunctionNameOnProject(projectId: number, functionName: string): boolean {
    const normalizedFunctionName = functionName.trim().toLowerCase();
    if (!normalizedFunctionName) {
      return false;
    }

    return this.getFunctionsForProject(projectId).some(
      (f) =>
        (f.userFunctionName ?? '').trim().toLowerCase() === normalizedFunctionName &&
        f.selected !== false,
    );
  }

  clearSessionRights(): void {
    this.currentUserProjectFunctions = {};
    this.currentUserInfo = null;
    sessionStorage.removeItem(AccessRightsService.SESSION_KEY);
    sessionStorage.removeItem(AccessRightsService.USER_SESSION_KEY);
    this.projectFunctionsChanged.next();
  }

  private setProjectFunctionsMap(projectFunctionsMap: ProjectFunctionsMap): void {
    this.currentUserProjectFunctions = projectFunctionsMap;
    sessionStorage.setItem(
      AccessRightsService.SESSION_KEY,
      JSON.stringify(this.currentUserProjectFunctions),
    );
    this.projectFunctionsChanged.next();
  }

  private buildProjectFunctionsMap(
    functions: UserFunctionOnProjectResponse[],
  ): ProjectFunctionsMap {
    return functions.reduce<ProjectFunctionsMap>((acc, item) => {
      const projectId = item.projectId;
      if (projectId === null || projectId === undefined || item.selected === false) {
        return acc;
      }

      if (!acc[projectId]) {
        acc[projectId] = [];
      }
      acc[projectId].push(item);
      return acc;
    }, {});
  }

  private setCurrentUserInfo(response: CurrentUserResponse): void {
    if (response.userId != null) {
      this.currentUserInfo = {
        userId: response.userId,
        username: response.username ?? '',
        firstName: response.firstName ?? '',
        lastName: response.lastName ?? '',
      };
      sessionStorage.setItem(
        AccessRightsService.USER_SESSION_KEY,
        JSON.stringify(this.currentUserInfo),
      );
    }
  }

  private readFromSession(): ProjectFunctionsMap {
    const raw = sessionStorage.getItem(AccessRightsService.SESSION_KEY);
    if (!raw) {
      return {};
    }

    try {
      return JSON.parse(raw) as ProjectFunctionsMap;
    } catch {
      return {};
    }
  }

  private readUserInfoFromSession(): CurrentUserInfo | null {
    const raw = sessionStorage.getItem(AccessRightsService.USER_SESSION_KEY);
    if (!raw) {
      return null;
    }

    try {
      return JSON.parse(raw) as CurrentUserInfo;
    } catch {
      return null;
    }
  }
}
