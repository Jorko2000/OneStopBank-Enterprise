import { Component, inject } from '@angular/core';
import { KeycloakService } from '../auth/keycloak.service';

@Component({
  standalone: true,
  selector: 'osb-login',
  template: `
    <main class="login-shell">
      <section class="login-card">
        <div class="brand-mark">O</div>
        <p class="eyebrow">ONESTOPBANK · OPERATIONS</p>
        <h1>Secure operations workspace</h1>
        <p class="muted">Sign in through the central identity provider to manage banking operations.</p>
        <button (click)="signIn()">Continue with secure sign-in</button>
        <small>Protected by OpenID Connect and PKCE</small>
      </section>
    </main>`
})
export class LoginComponent {
  private readonly auth = inject(KeycloakService);
  async signIn(): Promise<void> { await this.auth.login(); }
}
