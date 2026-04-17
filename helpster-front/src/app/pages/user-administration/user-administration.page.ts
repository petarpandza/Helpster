import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ProjectResponse } from '../../core/api/v1/model/projectResponse';
import { CreateUserTabComponent } from './create-user-tab/create-user-tab.component';
import { UserListTabComponent } from './user-list-tab/user-list-tab.component';
import { UserFunctionsTabComponent } from './user-functions-tab/user-functions-tab.component';
import { ProjectService } from '../../services/project.service';

@Component({
  selector: 'app-user-administration-page',
  standalone: true,
  imports: [
    CommonModule,
    CreateUserTabComponent,
    UserListTabComponent,
    UserFunctionsTabComponent,
  ],
  templateUrl: './user-administration.page.html',
  styleUrl: './user-administration.page.scss',
})
export class UserAdministrationPageComponent implements OnInit {
  projects: ProjectResponse[] = [];
  activeTab: 'createUser' | 'userList' | 'userFunctions' = 'createUser';

  constructor(private projectService: ProjectService) {}

  ngOnInit(): void {
    this.projectService.getAllocatedProjects().subscribe((projects) => {
      this.projects = projects;
    });
  }
}
