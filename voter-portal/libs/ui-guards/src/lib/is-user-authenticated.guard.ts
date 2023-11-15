/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
import {inject} from '@angular/core';
import {Router, UrlTree} from '@angular/router';
import {Store} from '@ngrx/store';
import {getConfig, getIsAuthenticated} from '@vp/ui-state';
import {merge, Observable, partition} from 'rxjs';
import {map, mergeMap} from 'rxjs/operators';

export const isUserAuthenticated = (): Observable<boolean | UrlTree> => {
  const store = inject(Store);
  const router = inject(Router);

  const [canLoad$, cannotLoad$] = partition(
    store.select(getIsAuthenticated),
    Boolean
  );

  const redirectToLandingPage$ = cannotLoad$.pipe(
    mergeMap(() => store.select(getConfig)),
    map((config) => {
      if (config.electionEventId) {
        return router.createUrlTree(['legal-terms', config.electionEventId]);
      }
      return router.createUrlTree(['']);
    })
  );

  return merge(canLoad$, redirectToLandingPage$);
};
