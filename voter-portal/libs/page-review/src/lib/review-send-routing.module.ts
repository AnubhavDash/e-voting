/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
import {NgModule} from '@angular/core';
import {RouterModule, Routes} from '@angular/router';
import {ReviewComponent} from './review/review.component';
import {RouteData} from '@vp/util-types';
import {confirmDeactivationIfNeeded, isUserAuthenticated,} from '@vp/ui-guards';

const routes: Routes = [
  {
    path: 'review',
    data: {
      stepKey: 'stepper.reviewAndSeal',
      allowedBackPaths: ['choose'],
    } as RouteData,
    canMatch: [isUserAuthenticated],
    canDeactivate: [confirmDeactivationIfNeeded],
    component: ReviewComponent,
  },
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule],
})
export class ReviewSendRoutingModule {}
