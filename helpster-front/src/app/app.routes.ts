import { Routes } from '@angular/router';

import { CreateTicketPageComponent } from './pages/create-ticket/create-ticket.page';
import { PlaceholderPageComponent } from './pages/placeholder/placeholder.page';
import { UserAdministrationPageComponent } from './pages/user-administration/user-administration.page';
import { CreateUserTabComponent } from './pages/user-administration/create-user-tab/create-user-tab.component';
import { UserListTabComponent } from './pages/user-administration/user-list-tab/user-list-tab.component';
import { ProjectAdministrationPageComponent } from './pages/project-administration/project-administration.page';
import { ProjectListTabComponent } from './pages/project-administration/project-list-tab/project-list-tab.component';
import { ProjectFieldValuesTabComponent } from './pages/project-administration/project-field-values-tab/project-field-values-tab.component';
import { TicketsPageComponent } from './pages/tickets/tickets.page';
import { TicketsListTabComponent } from './pages/tickets/tickets-list-tab/tickets-list-tab.component';
import { TicketsOverviewTabComponent } from './pages/tickets/tickets-overview-tab/tickets-overview-tab.component';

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
      { path: '', pathMatch: 'full', redirectTo: 'createUser' },
      {
        path: 'createUser',
        component: CreateUserTabComponent,
        title: 'Create User',
      },
      { path: 'userList', component: UserListTabComponent, title: 'User List' },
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
    ],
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
