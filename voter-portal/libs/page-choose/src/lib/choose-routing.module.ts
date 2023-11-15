/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
import {NgModule} from '@angular/core';
import {RouterModule, Routes} from '@angular/router';
import {ChooseComponent} from './choose/choose.component';
import {BackAction, RouteData} from '@vp/util-types';
import {confirmDeactivationIfNeeded, isUserAuthenticated,} from '@vp/ui-guards';

const routes: Routes = [
  {
    path: 'choose',
    data: {
      stepKey: 'stepper.selectAnswers',
      allowedBackPaths: ['review'],
      backAction: BackAction.ShowCancelVoteDialog,
    } as RouteData,
    canMatch: [isUserAuthenticated],
    canDeactivate: [confirmDeactivationIfNeeded],
    component: ChooseComponent,
  },
];

@NgModule({
  declarations: [],
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule],
})
export class ChooseRoutingModule {}
