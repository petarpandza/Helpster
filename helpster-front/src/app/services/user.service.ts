import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CheckUserUniqueResponse, UserRequest, UserResponse, UserClientService } from '../core/api/v1';


@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly api = inject(UserClientService);

  checkUnique(
    email?: string,
    username?: string
  ): Observable<CheckUserUniqueResponse> {
    return this.api.checkUnique(email, username);
  }

  createUser(request: UserRequest): Observable<UserResponse> {
    return this.api.createUser(request);
  }

  getAllUsers(): Observable<UserResponse[]> {
    return this.api.getAllUsers();
  }

  deleteUser(userId: number): Observable<void> {
    return this.api.deleteUser(userId);
  }
}
