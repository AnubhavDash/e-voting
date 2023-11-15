/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
import {NgModule} from '@angular/core';
import {RouterModule, Routes} from '@angular/router';
import {StartVotingComponent} from './start-voting/start-voting.component';
import {BackAction, RouteData} from '@vp/util-types';
import {confirmDeactivationIfNeeded} from '@vp/ui-guards';

const routes: Routes = [
  {
    path: 'start-voting',
    data: {
      stepKey: 'stepper.startVoting',
      allowedBackPaths: ['legal-terms'],
      backAction: BackAction.GoToLegalTermsPage,
    } as RouteData,
    canDeactivate: [confirmDeactivationIfNeeded],
    component: StartVotingComponent,
  },
];

@NgModule({
  declarations: [],
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule],
})
export class StartVotingRoutingModule {}
