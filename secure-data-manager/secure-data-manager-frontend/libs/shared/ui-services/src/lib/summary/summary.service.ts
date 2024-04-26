/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import { Injectable } from '@angular/core';
import { environment } from '@sdm/shared-ui-config';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ConfigurationSummary } from '@sdm/shared-util-types';

@Injectable({
  providedIn: 'root',
})
export class SummaryService {
  constructor(private httpClient: HttpClient) {}

  getConfigurationSummary(): Observable<ConfigurationSummary> {
    return this.httpClient.get<ConfigurationSummary>(
      `${environment.backendPath}/sdm-shared/summary`,
    );
  }
}
