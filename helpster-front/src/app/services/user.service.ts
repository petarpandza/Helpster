import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CheckUserUniqueResponse, CreateUserRequest, CreateUserResponse, UserClientService, UserResponse } from '../core/api/v1';


@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly api = inject(UserClientService);

  checkUnique(
    email?: string,
    username?: string
  ): Observable<CheckUserUniqueResponse> {
    return this.api.checkUnique(email, username);
  }

  createUser(request: CreateUserRequest): Observable<CreateUserResponse> {
    return this.api.createUser(request);
  }

  getAllUsers(): Observable<UserResponse[]> {
    return this.api.getAllUsers();
  }

  deleteUser(userId: number): Observable<void> {
    return this.api.deleteUser(userId);
  }
}
