import { Routes } from '@angular/router';

import { CreateTicketPageComponent } from './pages/create-ticket/create-ticket.page';
import { PlaceholderPageComponent } from './pages/placeholder/placeholder.page';
import { UserAdministrationPageComponent } from './pages/user-administration/user-administration.page';
import { CreateUserTabComponent } from './pages/user-administration/create-user-tab/create-user-tab.component';
import { UserListTabComponent } from './pages/user-administration/user-list-tab/user-list-tab.component';
import { UserFunctionsTabComponent } from './pages/user-administration/user-functions-tab/user-functions-tab.component';
import { ProjectAdministrationPageComponent } from './pages/project-administration/project-administration.page';
import { ProjectListTabComponent } from './pages/project-administration/project-list-tab/project-list-tab.component';
import { ProjectFieldValuesTabComponent } from './pages/project-administration/project-field-values-tab/project-field-values-tab.component';
import { AnswerTemplatesTabComponent } from './pages/project-administration/answer-templates-tab/answer-templates-tab.component';
import { TicketsPageComponent } from './pages/tickets/tickets.page';
import { TicketsListTabComponent } from './pages/tickets/tickets-list-tab/tickets-list-tab.component';
import { TicketsOverviewTabComponent } from './pages/tickets/tickets-overview-tab/tickets-overview-tab.component';
import { StatisticsPageComponent } from './pages/statistics/statistics.page';
import { ReportsPageComponent } from './pages/reports/reports.page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'tickets/list' },

  {
    path: 'tickets/create',
    component: CreateTicketPageComponent,
    title: 'Create Ticket',
  },
  {
    path: 'tickets',
    component: TicketsPageComponent,
    title: 'Tickets',
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'list' },
      {
        path: 'list',
        component: TicketsListTabComponent,
        title: 'Ticket List',
      },
      {
        path: 'overview',
        component: TicketsOverviewTabComponent,
        title: 'Ticket Overview',
      },
    ],
  },

  {
    path: 'admin/users',
    component: UserAdministrationPageComponent,
    title: 'User Administration',
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'create' },
      {
        path: 'create',
        component: CreateUserTabComponent,
        title: 'Create User',
      },
      {
        path: 'list',
        component: UserListTabComponent,
        title: 'User List',
      },
      {
        path: 'userFunctions',
        component: UserFunctionsTabComponent,
        title: 'User Functions',
      },
    ],
  },
  {
    path: 'admin/projects',
    component: ProjectAdministrationPageComponent,
    title: 'Project Administration',
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'list' },
      { path: 'list', component: ProjectListTabComponent, title: 'Projects' },
      {
        path: 'projectFieldValues',
        component: ProjectFieldValuesTabComponent,
        title: 'Project Field Values',
      },
      {
        path: 'answerTemplates',
        component: AnswerTemplatesTabComponent,
        title: 'Answer Templates',
      },
    ],
  },

  {
    path: 'statistics',
    component: StatisticsPageComponent,
    title: 'Statistics',
  },

  {
    path: 'reports',
    component: ReportsPageComponent,
    title: 'Reports',
  },

  {
    path: 'dummy-1',
    component: PlaceholderPageComponent,
    title: 'Dummy Page 1',
    data: { title: 'Dummy Page 1', subtitle: 'Coming soon.' },
  },
  {
    path: 'dummy-2',
    component: PlaceholderPageComponent,
    title: 'Dummy Page 2',
    data: { title: 'Dummy Page 2', subtitle: 'Coming soon.' },
  },
  {
    path: 'dummy-3',
    component: PlaceholderPageComponent,
    title: 'Dummy Page 3',
    data: { title: 'Dummy Page 3', subtitle: 'Coming soon.' },
  },
  {
    path: 'dummy-4',
    component: PlaceholderPageComponent,
    title: 'Dummy Page 4',
    data: { title: 'Dummy Page 4', subtitle: 'Coming soon.' },
  },

  { path: '**', redirectTo: 'tickets/list' },
];
