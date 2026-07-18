import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { OAuthService } from 'angular-oauth2-oidc';
import { HelpsterConstants } from '../../helpster.constants';
import { AccessRightsService } from '../../services/access-rights.service';

type NavItem = {
  label: string;
  icon: string;
  link: string;
  visible: () => boolean;
};

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.scss',
})
export class NavbarComponent implements OnInit {
  private readonly oauthService = inject(OAuthService);
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly allItems: NavItem[] = [
    {
      label: 'Create Ticket',
      icon: 'add_circle',
      link: '/tickets/create',
      visible: () =>
        this.accessRightsService.hasFunctionOnAnyProject(
          HelpsterConstants.FUNCTION_CREATE_TICKET,
        ),
    },
    {
      label: 'Tickets',
      icon: 'confirmation_number',
      link: '/tickets/list',
      visible: () =>
        this.accessRightsService.hasAnyFunctionOnAnyProject(
          HelpsterConstants.FUNCTION_TICKET_LIST,
          HelpsterConstants.FUNCTION_TICKET_OVERVIEW,
        ),
    },
    {
      label: 'Statistics',
      icon: 'query_stats',
      link: '/statistics',
      visible: () =>
        this.accessRightsService.hasAnyFunctionOnAnyProject(
          HelpsterConstants.FUNCTION_MY_STATISTICS,
          HelpsterConstants.FUNCTION_PROJECT_STATISTICS,
        ),
    },
    {
      label: 'Reports',
      icon: 'description',
      link: '/reports',
      visible: () =>
        this.accessRightsService.hasAnyFunctionOnAnyProject(
          HelpsterConstants.FUNCTION_TICKET_REGISTER_REPORT,
          HelpsterConstants.FUNCTION_AGENT_WORKLOAD_REPORT,
        ),
    },
    {
      label: 'User Admin',
      icon: 'manage_accounts',
      link: '/admin/users',
      visible: () =>
        this.accessRightsService.hasFunctionOnAnyProject(HelpsterConstants.FUNCTION_USER_ADMIN),
    },
    {
      label: 'Project Admin',
      icon: 'folder',
      link: '/admin/projects',
      visible: () =>
        this.accessRightsService.hasFunctionOnAnyProject(
          HelpsterConstants.FUNCTION_PROJECT_ADMIN,
        ),
    },
  ];

  items: Omit<NavItem, 'visible'>[] = [];

  ngOnInit(): void {
    this.refreshItems();
    this.accessRightsService.projectFunctions$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.refreshItems());
  }

  logout(): void {
    this.oauthService.logOut();
  }

  private refreshItems(): void {
    this.items = this.allItems
      .filter((item) => item.visible())
      .map(({ label, icon, link }) => ({ label, icon, link }));
  }
}
