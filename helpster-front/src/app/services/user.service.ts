import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AssignUserToProjectsRequest,
  CheckUserUniqueResponse,
  CurrentUserResponse,
  UserRequest,
  UserResponse,
  UserClientService,
  UserFunctionOnProjectResponse,
  UserFunctionOnProjectRequest,
} from '../core/api/v1';


@Injectable({ providedIn: 'root' })
export class UserService {
  constructor(private readonly userClientService: UserClientService) {}

  checkUnique(
    email?: string,
    username?: string
  ): Observable<CheckUserUniqueResponse> {
    return this.userClientService.checkUnique(email, username);
  }

  createUser(request: UserRequest): Observable<UserResponse> {
    return this.userClientService.createUser(request);
  }

  getAllUsers(): Observable<UserResponse[]> {
    return this.userClientService.getAllUsers();
  }

  getUsersByProjectId(projectId: number): Observable<UserResponse[]> {
    return this.userClientService.getUsersByProjectId(projectId);
  }

  getAgentsForProject(projectId: number): Observable<UserResponse[]> {
    return this.userClientService.getAgentsForProject(projectId);
  }

  getTicketCreatorsForProject(projectId: number): Observable<UserResponse[]> {
    return this.userClientService.getTicketCreatorsForProject(projectId);
  }

  deleteUser(userId: number): Observable<void> {
    return this.userClientService.deleteUser(userId);
  }

  getUserFunctionsForUser(userId: number): Observable<UserFunctionOnProjectResponse[]> {
    return this.userClientService.getUserFunctionsForUser(userId);
  }

  getUserFunctionsForCurrentUser(): Observable<CurrentUserResponse> {
    return this.userClientService.getUserFunctionsForCurrentUser();
  }

  setUserFunctionsForUser(userId: number, requests: UserFunctionOnProjectRequest[]): Observable<UserFunctionOnProjectResponse[]> {
    return this.userClientService.setUserFunctionsForUser(userId, requests);
  }

  assignUserToProjects(request: AssignUserToProjectsRequest): Observable<UserResponse> {
    return this.userClientService.assignUserToProjects(request);
  }
}
