import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { ProjectsTableComponent } from '../projects-table/projects-table.component';

@Component({
  selector: 'app-project-list-tab',
  standalone: true,
  imports: [CommonModule, ProjectsTableComponent],
  templateUrl: './project-list-tab.component.html',
  styleUrl: './project-list-tab.component.scss',
})
export class ProjectListTabComponent {}


