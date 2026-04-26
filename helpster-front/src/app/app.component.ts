import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterOutlet } from '@angular/router';
import { OAuthService } from 'angular-oauth2-oidc';
import { NavbarComponent } from './layout/navbar/navbar.component';
import { AccessRightsService } from './services/access-rights.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, NavbarComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss',
})
export class AppComponent {
  constructor(
    private oauthService: OAuthService,
    private accessRightsService: AccessRightsService,
  ) {
    this.loadCurrentUserFunctionsIntoSession();
  }

  logout() {
    this.oauthService.logOut();
  }

  private loadCurrentUserFunctionsIntoSession(): void {
    this.accessRightsService.initializeForCurrentUser().subscribe({
      error: () => this.accessRightsService.clearSessionRights(),
    });
  }
}
