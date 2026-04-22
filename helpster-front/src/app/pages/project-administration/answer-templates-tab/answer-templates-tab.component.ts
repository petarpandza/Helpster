import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { AnswerTemplatesTableComponent } from '../answer-templates-table/answer-templates-table.component';

@Component({
  selector: 'app-answer-templates-tab',
  standalone: true,
  imports: [CommonModule, AnswerTemplatesTableComponent],
  templateUrl: './answer-templates-tab.component.html',
  styleUrl: './answer-templates-tab.component.scss',
})
export class AnswerTemplatesTabComponent {}
