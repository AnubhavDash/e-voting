/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
import {Component, OnDestroy, OnInit} from '@angular/core';
import {FormArray, FormBuilder, FormGroup} from '@angular/forms';
import {Store} from '@ngrx/store';
import {ProcessCancellationService} from '@vp/ui-services';
import {ChooseActions, getContests, getContestsAndContestsUserData, getElectionTexts, getVoteTexts,} from '@vp/ui-state';
import {
	AnswerType,
	CandidatesQuestion,
	Contest,
	ElectionInformation,
	ElectionTexts,
	EmptyList,
	EmptyPositionId,
	isStandardBallot,
	isVariantBallot,
	NewBallot,
	Question,
	TemplateType,
	VoteTexts,
	WriteInCandidate,
} from '@vp/util-types';
import {debounceTime, take} from 'rxjs/operators';
import {Subscription, switchMap} from 'rxjs';

@Component({
	selector: 'vp-choose',
	templateUrl: './choose.component.html',
})
export class ChooseComponent implements OnInit, OnDestroy {
	ballotFormGroup!: FormGroup;
	contests$ = this.store.select(getContests);
	voterAnswersFormGroup!: FormGroup;
	voteTexts$ = this.store.select(getVoteTexts);
	electionTexts$ = this.store.select(getElectionTexts);
	private subscription!: Subscription;

	constructor(
		private readonly store: Store,
		private readonly cancelProcessService: ProcessCancellationService,
		private readonly fb: FormBuilder
	) {
	}

	ngOnInit() {
		this.subscription = this.store
			.select(getContestsAndContestsUserData)
			.pipe(
				take(1),
				switchMap(({contests, contestsUserData}) => {
					this.ballotFormGroup = this.fb.group({
						contests: this.getContestsFormArray(contests),
					});

					if (contestsUserData) {
						this.ballotFormGroup.patchValue({contests: contestsUserData});
					}

					this.store.dispatch(
						ChooseActions.voterAnswersChanges({
							voterAnswers: {}
						})
					);

					return this.ballotFormGroup.valueChanges;
				}),
				debounceTime(400)
			)
			.subscribe((ballotUserData) => {
				this.store.dispatch(
					ChooseActions.voterAnswersChanges({
						voterAnswers: {},
					})
				);
			});
	}

	ngOnDestroy() {
		this.subscription.unsubscribe();
	}

	confirmCancel() {
		this.cancelProcessService.cancelVote();
	}

	review() {
		if (this.ballotFormGroup.invalid) {
			const firstInvalid =
				document.querySelector<HTMLInputElement>('input.ng-invalid');
			if (firstInvalid) {
				firstInvalid.focus();
			}
			return;
		}

		this.store.dispatch(ChooseActions.reviewClicked());
	}

	getContestFormGroup(index: number): FormGroup {
		const contestFromArray = this.ballotFormGroup.get('contests') as FormArray;
		return contestFromArray.controls[index] as FormGroup;
	}

	getVoteAnswersFormGroup(index: number): FormGroup {
		const voteAnswersFromArray = this.voterAnswersFormGroup.get('voteAnswers') as FormArray;
		return voteAnswersFromArray.controls[index] as FormGroup;
	}

	getElectionAnswersFormGroup(index: number): FormGroup {
		const electionAnswersFromArray = this.voterAnswersFormGroup.get('electionAnswers') as FormArray;
		return electionAnswersFromArray.controls[index] as FormGroup;
	}

	private getContestsFormArray(contests: Contest[] | undefined): FormArray {
		const contestsFormGroups = contests?.map((contest) => {
			if (contest.template === TemplateType.Options) {
				return this.fb.group({
					questions: this.getOptionsFormArray(contest.questions),
				});
			}

			const listAndCandidatesFormGroup: FormGroup = this.fb.group({
				candidates: this.getCandidatesFormArray(contest.candidatesQuestion),
			});

			if (contest.listQuestion && contest.listQuestion.maxChoices > 0) {
				listAndCandidatesFormGroup.setControl('listId', this.fb.control(null));
			}

			return listAndCandidatesFormGroup;
		});

		return this.fb.array(contestsFormGroups || []);
	}

	private getCandidatesFormArray(
		candidateQuestions: CandidatesQuestion | undefined
	): FormArray {
		const candidateFormGroups = Array.from(
			{length: candidateQuestions?.maxChoices || 0},
			() => {
				return this.fb.group({
					candidateId: this.fb.control(null),
					writeIn: this.fb.control(null),
				});
			}
		);

		return this.fb.array(candidateFormGroups);
	}

	private getOptionsFormArray(questions: Question[] | undefined): FormArray {
		const questionFormGroups = questions?.map((question) => {
			return this.fb.group({
				id: this.fb.control(question.id),
				chosenOption: this.fb.control(null),
			});
		});

		return this.fb.array(questionFormGroups ?? []);
	}

	private getVoteAnswersFormArray(voteTexts: VoteTexts[] | undefined): FormArray {
		const voteAnswersFormGroups = voteTexts?.map((texts) => {
			return this.fb.group({
				voteIdentification: this.fb.control(texts.voteIdentification),
				chosenAnswers: this.getChosenAnswersFormArray(texts.ballots),
			});
		});

		return this.fb.array(voteAnswersFormGroups || []);
	}

	private getElectionAnswersFormArray(electionTexts: ElectionTexts[] | undefined): FormArray {
		const electionAnswersFormGroups = electionTexts?.map((texts) => {
			return this.fb.group({
				electionGroupIdentification: this.fb.control(texts.electionGroupIdentification),
				electionsInformation: this.getElectionInformationAnswersFormArray(texts.electionsInformation),
			});
		});

		return this.fb.array(electionAnswersFormGroups || []);
	}

	private getChosenAnswersFormArray(ballots: NewBallot[] | undefined): FormArray {
		const chosenAnswersFormGroups = ballots?.map((ballot) => {
			if (isStandardBallot(ballot)) {
				const blankAnswerIdentification: string = ballot.answers.filter(answer => answer.answerType === AnswerType.EMPTY)
					.map(answer => answer.answerIdentification)
					.pop() ?? '';
				return this.getChosenAnswerFormGroup(ballot.ballotIdentification, ballot.questionIdentification, blankAnswerIdentification);
			} else if (isVariantBallot(ballot)) {
				const standardQuestionsFormGroups = ballot.standardQuestions.map((question) => {
					const blankAnswerIdentification: string = question.answers.filter(answer => answer.answerType === AnswerType.EMPTY)
						.map(answer => answer.answerIdentification)
						.pop() ?? '';
					return this.getChosenAnswerFormGroup(ballot.ballotIdentification, question.questionIdentification, blankAnswerIdentification);
				});
				const tieBreakQuestionsFormGroups = ballot.tieBreakQuestions?.map((question) => {
					const blankAnswerIdentification: string = question.answers.filter(answer => answer.hiddenAnswer)
						.map(answer => answer.answerIdentification)
						.pop() ?? '';
					return this.getChosenAnswerFormGroup(ballot.ballotIdentification, question.questionIdentification, blankAnswerIdentification);
				});
				return standardQuestionsFormGroups.concat(tieBreakQuestionsFormGroups ?? []);
			} else {
				throw new Error('Unsupported ballot type.');
			}
		});

		return this.fb.array(chosenAnswersFormGroups ?? []);
	}

	private getChosenAnswerFormGroup(ballotIdentification: string, questionIdentification: string, blankAnswerIdentification: string): FormGroup {
		return this.fb.group({
			ballotIdentification: this.fb.control(ballotIdentification),
			questionIdentification: this.fb.control(questionIdentification),
			answerIdentification: this.fb.control(blankAnswerIdentification),
		});
	}

	private getElectionInformationAnswersFormArray(electionInformation: ElectionInformation[] | undefined): FormArray {
		const electionInformationAnswersFormGroups = electionInformation?.map((electionInformation) => {
			return this.getElectionInformationAnswersFormGroup(electionInformation);
		});

		return this.fb.array(electionInformationAnswersFormGroups ?? []);
	}

	private getElectionInformationAnswersFormGroup(electionInformation: ElectionInformation | undefined): FormGroup {
		const electionInformationAnswersFormGroup: FormGroup = this.fb.group({
			electionIdentification: this.fb.control(electionInformation?.election.electionIdentification),
			chosenCandidates: this.getChosenCandidatesFormArray(electionInformation?.election.numberOfMandates),
		});

		if (electionInformation?.lists) {
			electionInformationAnswersFormGroup.setControl('chosenList', this.fb.control(null));
		}

		electionInformationAnswersFormGroup.setControl('emptyListIds', this.getEmptyListIdsFormGroup(electionInformation?.emptyList));

		if (electionInformation?.election.writeInsAllowed) {
			electionInformationAnswersFormGroup.setControl('chosenWriteInCandidates', this.getChosenWriteInCandidatesFormArray(electionInformation.writeInCandidates));
		}

		return electionInformationAnswersFormGroup;
	}

	private getChosenCandidatesFormArray(numberOfMandates: number | undefined): FormArray {
		const chosenCandidatesFormGroups = Array.from(
			{length: numberOfMandates ?? 0},
			() => {
				return this.fb.group({
					candidateIdentification: this.fb.control(null),
					candidateListIdentification: this.fb.control(null),
				});
			});

		return this.fb.array(chosenCandidatesFormGroups ?? []);
	}

	private getEmptyListIdsFormGroup(emptyList: EmptyList | undefined): FormGroup {
		return this.fb.group({
			listIdentification: this.fb.control(emptyList?.listIdentification),
			emptyPositionIds: this.getEmptyPositionIdsFormArray(emptyList?.emptyPositions),
		});
	}

	private getEmptyPositionIdsFormArray(emptyPositionIds: EmptyPositionId[] | undefined): FormArray {
		const emptyPositionIdsFormGroups = emptyPositionIds?.map((emptyPositionId) => {
			return this.fb.group({
				emptyPositionIdentification: this.fb.control(emptyPositionId),
			});
		});

		return this.fb.array(emptyPositionIdsFormGroups ?? []);
	}

	private getChosenWriteInCandidatesFormArray(writeInCandidates: WriteInCandidate[] | undefined): FormArray {
		const chosenWriteInCandidatesFormGroups = writeInCandidates?.map((writeInCandidate) => {
			return this.fb.group({
				writeInCandidateIdentification: this.fb.control(writeInCandidate.writeInCandidateIdentification),
				writeIn: this.fb.control(null),
			});
		});

		return this.fb.array(chosenWriteInCandidatesFormGroups ?? []);
	}
}
