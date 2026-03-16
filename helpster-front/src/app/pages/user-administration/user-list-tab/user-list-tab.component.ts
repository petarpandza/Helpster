import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { UsersTableComponent } from '../users-table/users-table.component';

@Component({
  selector: 'app-user-list-tab',
  standalone: true,
  imports: [CommonModule, UsersTableComponent],
  templateUrl: './user-list-tab.component.html',
  styleUrl: './user-list-tab.component.scss',
})
export class UserListTabComponent {}


