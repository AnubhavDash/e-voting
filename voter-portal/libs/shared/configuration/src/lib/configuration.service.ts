/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { environment } from '@swiss-post/backend';
import {
  IContestsCapabilities,
  Identification,
  IHeaderConfig,
  ITranslatePlaceholders,
  IVoterPortalConfig,
} from '@swiss-post/types';
import { tap } from 'rxjs/operators';

@Injectable({
  providedIn: 'root',
})
export class ConfigurationService implements IVoterPortalConfig {
  contestsCapabilities!: IContestsCapabilities;
  header!: IHeaderConfig;
  identification!: Identification;
  platformRootCA!: string;
  translatePlaceholders?: ITranslatePlaceholders;

  constructor(
    private readonly http: HttpClient,
  ) {
  }

  fetchPortalConfiguration(): Promise<IVoterPortalConfig> {
    return this.http
      .get<IVoterPortalConfig>(environment.voterPortalConfig)
      .pipe(tap(configuration => Object.assign(this, configuration)))
      .toPromise();
  }
}
