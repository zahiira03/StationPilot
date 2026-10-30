import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import {
  ActivatedRoute,
  Router, RouterLink
} from '@angular/router';
import { finalize } from 'rxjs';
import { LucideArrowRight, LucideLock, LucideShieldCheck, LucideUser } from '@lucide/angular';

import { TokenStorageService } from '../../../core/auth/token-storage';
import { AuthService } from '../services/auth';

@Component({
  selector: 'app-login',
  imports: [RouterLink, ReactiveFormsModule, LucideArrowRight, LucideLock, LucideShieldCheck, LucideUser],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class Login {
  private readonly authService = inject(AuthService);
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  isLoading = false;
  errorMessage = '';
  readonly passwordChanged =
    this.route.snapshot.queryParamMap.get(
      'passwordChanged'
    ) === 'true';

  readonly loginForm = new FormGroup({
    username: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required
      ]
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(8)
      ]
    })
  });

  submitLogin(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService
      .login(this.loginForm.getRawValue())
      .pipe(
        finalize(() => {
          this.isLoading = false;
        })
      )
      .subscribe({
        next: (response) => {
          this.tokenStorage.saveToken(
            response.accessToken,
            response.expiresIn
          );

          const user = this.tokenStorage.getCurrentUser();
          const cashierOnly = user?.roles.includes('CASHIER')
            && !user.roles.includes('ADMIN')
            && !user.roles.includes('OPERATOR');
          const destination = response.mustChangePassword
            ? '/change-password'
            : cashierOnly
              ? '/caisse'
              : '/dashboard';

          void this.router.navigate([destination]);
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 401) {
            this.errorMessage =
              'Nom d’utilisateur ou mot de passe incorrect.';
            return;
          }

          this.errorMessage =
            'Une erreur est survenue. Veuillez réessayer.';
        }
      });
  }
}
