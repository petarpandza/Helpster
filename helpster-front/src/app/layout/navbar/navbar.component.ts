import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { OAuthService } from 'angular-oauth2-oidc';

type NavItem = {
  label: string;
  icon: string;
  link: string;
};

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.scss',
})
export class NavbarComponent {
  private readonly oauthService = inject(OAuthService);

  readonly items: NavItem[] = [
    { label: 'Create Ticket', icon: 'add_circle', link: '/tickets/create' },
    { label: 'Tickets', icon: 'confirmation_number', link: '/tickets/list' },
    // { label: 'Dummy 1', icon: 'dashboard', link: '/dummy-1' },
    // { label: 'Dummy 2', icon: 'assignment', link: '/dummy-2' },
    { label: 'User Admin', icon: 'manage_accounts', link: '/admin/users' },
    { label: 'Project Admin', icon: 'folder', link: '/admin/projects' },
    // { label: 'Dummy 4', icon: 'settings', link: '/dummy-4' },
  ];

  logout(): void {
    this.oauthService.logOut();
  }
}
