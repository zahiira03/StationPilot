import { passwordPolicy } from '../../../core/auth/password-policy';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';

import { TokenStorageService } from '../../../core/auth/token-storage';
import { AuthService } from '../services/auth';

@Component({
  selector: 'app-change-password',
  imports: [ReactiveFormsModule],
  templateUrl: './change-password.html',
  styleUrl: './change-password.scss'
})
export class ChangePassword {
  private readonly authService = inject(AuthService);
  private readonly tokenStorage = inject(TokenStorageService);
  private readonly router = inject(Router);

  isLoading = false;
  errorMessage = '';

  readonly passwordForm = new FormGroup({
    currentPassword: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required
      ]
    }),
    newPassword: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required,
        Validators.minLength(8), passwordPolicy
      ]
    }),
    confirmPassword: new FormControl('', {
      nonNullable: true,
      validators: [
        Validators.required
      ]
    })
  });

  submitPasswordChange(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const {
      currentPassword,
      newPassword,
      confirmPassword
    } = this.passwordForm.getRawValue();

    if (newPassword !== confirmPassword) {
      this.errorMessage =
        'La confirmation ne correspond pas au nouveau mot de passe.';
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService
      .changePassword({
        currentPassword,
        newPassword
      })
      .pipe(
        finalize(() => {
          this.isLoading = false;
        })
      )
      .subscribe({
        next: () => {
          this.tokenStorage.clear();

          void this.router.navigate(
            ['/login'],
            {
              queryParams: {
                passwordChanged: 'true'
              }
            }
          );
        },
        error: (error: HttpErrorResponse) => {
          if (error.status === 400) {
            this.errorMessage =
              'Le mot de passe actuel est incorrect ou le nouveau mot de passe est invalide.';
            return;
          }

          this.errorMessage =
            'Impossible de modifier le mot de passe. Veuillez réessayer.';
        }
      });
  }
}