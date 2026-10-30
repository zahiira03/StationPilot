import { ValidatorFn } from '@angular/forms';
export const passwordPolicy: ValidatorFn = control => {
 const value=control.value as string;
 return value && value.length>=8 && new TextEncoder().encode(value).length<=72 && !/\s/.test(value)
  && /[A-Z]/.test(value) && /[a-z]/.test(value) && /[0-9]/.test(value) && /[^a-zA-Z0-9]/.test(value)
  ? null : {passwordPolicy:true};
};
