/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, ElementRef, ViewChild } from '@angular/core';
import SimpleBar from 'simplebar';
import { FormBuilder, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import {
  PageActionsComponent,
  PolicyComponent,
} from '@sdm/shared-ui-components';
import { RouterLinkNextDirective } from '@sdm/shared-ui-directives';
import {
  AuthorizationSummary,
  ConfigurationSummary,
  ContestSummary,
  ElectionSummary,
  QuestionSummary,
  VoteSummary,
  WorkflowStatus,
  WorkflowStep,
} from '@sdm/shared-util-types';
import { NgxMaskDirective } from 'ngx-mask';
import { PreConfigureService } from './pre-configure.service';
import { ProgressComponent } from '@sdm/shared-feature-progress';
import { SummaryService, WorkflowStateService } from '@sdm/shared-ui-services';
import { filter, mergeMap, take } from 'rxjs';
import { MarkdownPipe } from 'ngx-markdown';
import { ScrollbarComponent } from '@sdm/shared-feature-scrollbar';

@Component({
  selector: 'sdm-preconfigure',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    TranslateModule,
    NgxMaskDirective,
    PolicyComponent,
    PageActionsComponent,
    RouterLinkNextDirective,
    ProgressComponent,
    FormsModule,
    MarkdownPipe,
    ScrollbarComponent,
  ],
  templateUrl: './pre-configure.component.html',
})
export class PreConfigureComponent implements AfterViewInit {
  configurationSummary: ConfigurationSummary | null = null;
  contests: ContestSummary[] = [];
  elections: ElectionSummary[] = [];
  votes: VoteSummary[] = [];
  regularAuthorizations: AuthorizationSummary[] = [];
  testAuthorizations: AuthorizationSummary[] = [];
  testAuthorizationsByElectionId = new Map<string, AuthorizationSummary[]>();
  regularAuthorizationsByElectionId = new Map<string, AuthorizationSummary[]>();
  testAuthorizationsByVoteId = new Map<string, AuthorizationSummary[]>();
  regularAuthorizationsByVoteId = new Map<string, AuthorizationSummary[]>();
  questionsByVoteId = new Map<string, QuestionSummary[]>();
  isLoadingConfiguration: boolean = false;
  isUploadError: boolean = false;

  isContestConfirmed = false;
  isSummaryValid = false;

  wasPreConfigurationStarted = false;

  @ViewChild('scrollable') private scrollableRef: ElementRef | undefined;

  constructor(
    private readonly translate: TranslateService,
    private readonly preConfigureService: PreConfigureService,
    private readonly summaryService: SummaryService,
    private readonly fb: FormBuilder,
    private readonly workflowStates: WorkflowStateService,
  ) {
    // if the pre-configuration is in progress or complete when the component loads, then retrieve the summary
    this.workflowStates
      .get(WorkflowStep.PreConfigure)
      .pipe(
        take(1),
        filter((state) => state.status === WorkflowStatus.Complete),
        mergeMap(() => this.summaryService.getConfigurationSummary()),
      )
      .subscribe((configurationSummary) => {
        this.setConfigurationSummary(configurationSummary);
      });

    // mark the pre-configuration as started as soon as a status in progress or complete is received
    this.workflowStates
      .get(WorkflowStep.PreConfigure)
      .pipe(
        filter((state) => state.status !== WorkflowStatus.Ready),
        take(1),
      )
      .subscribe(() => {
        this.wasPreConfigurationStarted = true;
      });
  }

  ngAfterViewInit() {
    new SimpleBar(this.scrollableRef?.nativeElement);
  }

  get eventName() {
    if (!this.configurationSummary) return '';
    return (
      this.configurationSummary.contestDescription[
        this.translate.currentLang
      ] ||
      this.configurationSummary.contestDescription[this.translate.defaultLang]
    );
  }

  uploadPreConfigurationFile(e: Event) {
    this.isUploadError = false;
    const { files } = e.target as HTMLInputElement;
    if (!files?.length) return;

    this.isLoadingConfiguration = true;
    this.preConfigureService
      .upload(files[0])
      .subscribe({
        next: (configurationSummary) => {
          this.setConfigurationSummary(configurationSummary);
        },
        error: () => {
          this.isUploadError = true;
        },
      })
      .add(() => {
        this.isLoadingConfiguration = false;
      });
  }

  getElectionGroupPosition(electionId: string): number {
    const electionGroup = this.configurationSummary?.electionGroups.find(
      (electionGroup) =>
        electionGroup.elections.find(
          (election) => election.electionId === electionId,
        ),
    );

    if (!electionGroup) return -1;

    return electionGroup.electionGroupPosition;
  }

  cancelPreConfiguration() {
    this.clearContestSummary();

    this.isSummaryValid = false;
    this.isContestConfirmed = false;
  }

  preConfigure() {
    if (!this.isSummaryValid) return;
    this.isContestConfirmed = this.isSummaryValid;
    this.preConfigureService.preConfigureElectionEvent();
  }

  private sortByName(a: AuthorizationSummary, b: AuthorizationSummary): number {
    return a.authorizationName.localeCompare(b.authorizationName);
  }

  private clearContestSummary() {
    this.configurationSummary = null;
    this.elections = [];
    this.votes = [];
    this.regularAuthorizations = [];
    this.testAuthorizations = [];
    this.testAuthorizationsByElectionId.clear();
    this.regularAuthorizationsByElectionId.clear();
    this.testAuthorizationsByVoteId.clear();
    this.regularAuthorizationsByVoteId.clear();
  }

  private setConfigurationSummary(configurationSummary: ConfigurationSummary) {
    this.configurationSummary = configurationSummary;

    this.elections = this.configurationSummary.electionGroups
      .sort((a, b) => a.electionGroupPosition - b.electionGroupPosition)
      .flatMap((electionGroup) => electionGroup.elections)
      .sort((a, b) => a.electionPosition - b.electionPosition);

    this.votes = this.configurationSummary.votes.sort(
      (a, b) => a.votePosition - b.votePosition,
    );

    const electionContests: ContestSummary[] = this.elections.map(
      (election) => {
        return {
          id: election.electionId,
          position: this.getElectionGroupPosition(election.electionId),
          election: election,
        };
      },
    );

    const voteContests: ContestSummary[] = this.votes.map((vote) => {
      return {
        id: vote.voteId,
        position: vote.votePosition,
        vote: vote,
      };
    });

    this.contests = [...electionContests, ...voteContests].sort(
      (a, b) => a.position - b.position,
    );

    const authorizations = this.configurationSummary.authorizations.sort(
        (a, b) => this.sortByName(a, b),
      );

    this.regularAuthorizations = authorizations.filter(
      (authorization) => !authorization.isTest,
    );

    this.testAuthorizations = authorizations.filter(
      (authorization) => authorization.isTest,
    );

    this.configurationSummary.electionGroups.forEach((electionGroup) => {
      const electionGroupTestAuthorizations = electionGroup.authorizations
        .filter((authorization) => authorization.isTest)
        .sort((a, b) => this.sortByName(a, b));

      electionGroup.elections.forEach((election) => {
        this.testAuthorizationsByElectionId.set(
          election.electionId,
          electionGroupTestAuthorizations,
        );
      });

      const electionGroupRegularAuthorizations = electionGroup.authorizations
        .filter((authorization) => !authorization.isTest)
        .sort((a, b) => this.sortByName(a, b));

      electionGroup.elections.forEach((election) => {
        this.regularAuthorizationsByElectionId.set(
          election.electionId,
          electionGroupRegularAuthorizations,
        );
      });
    });

    this.votes.forEach((vote) => {
      const voteTestAuthorizations = vote.authorizations
        .filter((authorization) => authorization.isTest)
        .sort((a, b) => this.sortByName(a, b));

      this.testAuthorizationsByVoteId.set(vote.voteId, voteTestAuthorizations);

      const voteRegularAuthorizations = vote.authorizations
        .filter((authorization) => !authorization.isTest)
        .sort((a, b) => this.sortByName(a, b));

      this.regularAuthorizationsByVoteId.set(
        vote.voteId,
        voteRegularAuthorizations,
      );

      const voteQuestions: QuestionSummary[] = vote.ballots.flatMap(
        (ballot) => ballot.questions,
      );
      this.questionsByVoteId.set(vote.voteId, voteQuestions);
    });
  }
}
