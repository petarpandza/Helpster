import { Injectable } from '@angular/core';
import { Observable, map, tap } from 'rxjs';
import { UserFunctionOnProjectResponse } from '../core/api/v1';
import { UserService } from './user.service';

type ProjectFunctionsMap = Record<number, UserFunctionOnProjectResponse[]>;

@Injectable({ providedIn: 'root' })
export class AccessRightsService {
  private static readonly SESSION_KEY = 'currentUserProjectFunctions';
  private currentUserProjectFunctions: ProjectFunctionsMap = {};

  constructor(private readonly userService: UserService) {
    this.currentUserProjectFunctions = this.readFromSession();
  }

  initializeForUser(userId: number): Observable<ProjectFunctionsMap> {
    return this.userService.getUserFunctionsForUser(userId).pipe(
      map((functions) => this.buildProjectFunctionsMap(functions ?? [])),
      tap((projectFunctionsMap) => this.setProjectFunctionsMap(projectFunctionsMap)),
    );
  }

  initializeForCurrentUser(): Observable<ProjectFunctionsMap> {
    return this.userService.getUserFunctionsForCurrentUser().pipe(
      map((functions) => this.buildProjectFunctionsMap(functions ?? [])),
      tap((projectFunctionsMap) => this.setProjectFunctionsMap(projectFunctionsMap)),
    );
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

  hasFunctionOnProject(projectId: number, functionId: number): boolean {
    return this.getFunctionsForProject(projectId).some(
      (f) => f.userFunctionId === functionId && f.selected !== false,
    );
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
    sessionStorage.removeItem(AccessRightsService.SESSION_KEY);
  }

  private setProjectFunctionsMap(projectFunctionsMap: ProjectFunctionsMap): void {
    this.currentUserProjectFunctions = projectFunctionsMap;
    sessionStorage.setItem(
      AccessRightsService.SESSION_KEY,
      JSON.stringify(this.currentUserProjectFunctions),
    );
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
}
