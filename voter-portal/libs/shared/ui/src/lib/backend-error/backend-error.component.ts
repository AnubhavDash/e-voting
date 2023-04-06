/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
import { Component, Input } from '@angular/core';
import { Store } from '@ngrx/store';
import { TranslateService } from '@ngx-translate/core';
import { ConfigurationService } from '@swiss-post/shared/configuration';
import { getDefinedBackendError, getLoading } from '@swiss-post/shared/state';
import { BackendError, ErrorMessage } from '@swiss-post/types';
import { Observable } from 'rxjs';
import { filter } from 'rxjs/operators';

@Component({
  selector: 'swp-backenderror',
  templateUrl: './backend-error.component.html',
  styleUrls: [ './backend-error.component.scss' ],
})
export class BackendErrorComponent {
  @Input() exclude: ErrorMessage | ErrorMessage[] = [];
  @Input() includeOnly: ErrorMessage | ErrorMessage[] = Object.values(ErrorMessage);
  @Input() alertId: string | undefined;
  loading$: Observable<boolean> = this.store.select(getLoading);
  error$: Observable<BackendError>;

  constructor(
    public readonly translate: TranslateService,
    private readonly configuration: ConfigurationService,
    private readonly store: Store,
  ) {
    this.error$ = this.store.pipe(
      getDefinedBackendError,
      filter(error => {
        return typeof this.includeOnly === 'string'
          ? error.validationErrorMsg === this.includeOnly
          : this.includeOnly.includes(error.validationErrorMsg as ErrorMessage);
      }),
      filter(error => {
        return typeof this.exclude === 'string'
          ? error.validationErrorMsg !== this.exclude
          : !this.exclude.includes(error.validationErrorMsg as ErrorMessage);
      }),
    );
  }

  getErrorMessageKey({ validationErrorMsg }: BackendError) {
    switch (validationErrorMsg) {
      case ErrorMessage.VOTE_ENDED:
      case ErrorMessage.SESSION_EXPIRED:
      case ErrorMessage.VOTE_NOT_STARTED:
      case ErrorMessage.AUTHENTICATION_BLOCKED:
      case ErrorMessage.VOTING_CARD_INACTIVE:
      case ErrorMessage.CONNECTION_ERROR:
      case ErrorMessage.BALLOT_CASTING_KEY_INCORRECT:
      case ErrorMessage.BALLOT_CASTING_KEY_INVALID:
      case ErrorMessage.BALLOT_CASTING_BLOCKED:
      case ErrorMessage.VOTE_INVALID:
      case ErrorMessage.INITIALIZATION_CODE_INVALID:
        return `backenderror.${validationErrorMsg}`;
      case ErrorMessage.IDENTIFICATION_INVALID:
        return `backenderror.IDENTIFICATION_INVALID.${this.configuration.identification}`;
      default:
        return `backenderror.default`;
    }
  }
}
