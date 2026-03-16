import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FieldValuesTableComponent } from '../field-values-table/field-values-table.component';

@Component({
  selector: 'app-project-field-values-tab',
  standalone: true,
  imports: [CommonModule, FieldValuesTableComponent],
  templateUrl: './project-field-values-tab.component.html',
  styleUrl: './project-field-values-tab.component.scss',
})
export class ProjectFieldValuesTabComponent {}


