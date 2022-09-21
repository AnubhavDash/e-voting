/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.hashable;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableBigInteger;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.domain.xmlns.evotingconfig.AnswerInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.AuthorizationObjectType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.AuthorizationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.AuthorizationsType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.BallotDescriptionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.BallotQuestionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.BallotType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.CandidatePositionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.CandidateTextInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.CandidateType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ContestDescriptionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ContestType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.CountingCircleType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.DomainOfInfluenceType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.DwellingAddressType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ElectionDescriptionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ElectionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ElectionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ElectoralAuthorityMembersType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ElectoralAuthorityType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ElectronicAddressType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ExtendedAuthenticationKeyType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ExtendedAuthenticationKeysDefinitionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ExtendedAuthenticationKeysType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.HeaderType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.IncumbentTextInfoType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.IncumbentTextType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.IncumbentType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.LanguageType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ListDescriptionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ListType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ListUnionDescriptionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ListUnionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.OccupationalTitleInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.PartyAffiliationformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.PersonType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.PhysicalAddressType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.PropertyType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.ReferencedElectionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.RegisterType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.StandardAnswerType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.StandardBallotType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.StandardQuestionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.TieBreakQuestionType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.TiebreakAnswerType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.UiPropertiesType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VarListTextInfoType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VarListTextType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VariantBallotType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VoteDescriptionInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VoteInformationType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VoteType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VoterType;

public interface HashableContestConfigurationFactory {
	static Hashable fromConfiguration(final Configuration configuration) {
		return HashableList.of(
				fromHeader(configuration.getHeader()),
				fromContest(configuration.getContest()),
				fromAuthorizations(configuration.getAuthorizations()),
				fromRegister(configuration.getRegister())
		);
	}

	static Hashable fromConfigurationStreamedVoters(final Configuration configuration, final Hashable registerHash) {
		return HashableList.of(
				fromHeader(configuration.getHeader()),
				fromContest(configuration.getContest()),
				fromAuthorizations(configuration.getAuthorizations()),
				registerHash
		);
	}

	private static Hashable fromHeader(final HeaderType header) {
		return HashableList.of(
				HashableUtils.fromDate(header.getFileDate()),
				HashableBigInteger.from(header.getVoterTotal()),
				fromPartialDelivery(header.getPartialDelivery()));
	}

	private static Hashable fromPartialDelivery(
			@Nullable
			final HeaderType.PartialDelivery partialDelivery) {
		if (partialDelivery == null) {
			return HashableString.from("no partialDelivery value");
		} else {
			return HashableList.of(
					HashableBigInteger.from(partialDelivery.getVoterFrom()),
					HashableBigInteger.from(partialDelivery.getVoterTo())
			);
		}
	}

	private static Hashable fromContest(final ContestType contest) {
		return HashableList.of(
				HashableString.from(contest.getContestIdentification()),
				fromLanguage(contest.getContestDefaultLanguage()),
				HashableUtils.fromDate(contest.getContestDate()),
				fromContestDescriptions(contest.getContestDescription()),
				HashableUtils.fromDate(contest.getEvotingFromDate()),
				HashableUtils.fromDate(contest.getEvotingToDate()),
				fromElectoralAuthority(contest.getElectoralAuthority()),
				fromExtendedAuthenticationKeyReferences(contest.getExtendedAuthenticationKeys()),
				fromElectionInformations(contest.getElectionInformation()),
				fromVoteInformations(contest.getVoteInformation()),
				fromUiProperties(contest.getUiProperties())
		);
	}

	private static Hashable fromLanguage(final LanguageType language) {
		return HashableString.from(language.value());
	}

	private static Hashable fromContestDescriptions(final ContestDescriptionInformationType contestDescriptions) {
		return contestDescriptions.getContestDescriptionInfo().stream().map(HashableContestConfigurationFactory::fromContestDescription)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromContestDescription(final ContestDescriptionInformationType.ContestDescriptionInfo contestDescription) {
		return HashableList.of(
				fromLanguage(contestDescription.getLanguage()),
				HashableString.from(contestDescription.getContestDescription())
		);
	}

	private static Hashable fromElectoralAuthority(final ElectoralAuthorityType electoralAuthority) {
		return HashableList.of(
				HashableString.from(electoralAuthority.getElectoralAuthorityDescription()),
				HashableString.from(electoralAuthority.getElectoralAuthorityName()),
				HashableString.from(electoralAuthority.getElectoralAuthorityDescription()),
				HashableBigInteger.from(electoralAuthority.getElectoralAuthorityThresholdValue()),
				fromMembers(electoralAuthority.getElectoralAuthorityMembers())
		);
	}

	private static Hashable fromMembers(final ElectoralAuthorityMembersType members) {
		return members.getElectoralAuthorityMemberName().stream().collect(HashableUtils.stringsToHashableList());
	}

	private static Hashable fromExtendedAuthenticationKeyReferences(final ExtendedAuthenticationKeysDefinitionType extendedAuthenticationKeys) {
		return extendedAuthenticationKeys.getKeyName().stream().collect(HashableUtils.stringsToHashableList());
	}

	private static Hashable fromElectionInformations(final List<ElectionInformationType> electionInformations) {
		return electionInformations.stream().map(HashableContestConfigurationFactory::fromElectionInformation).collect(HashableList.toHashableList());
	}

	private static Hashable fromElectionInformation(final ElectionInformationType electionInformation) {
		return HashableList.of(
				fromElection(electionInformation.getElection()),
				fromCandidates(electionInformation.getCandidate()),
				fromLists(electionInformation.getList()),
				fromListUnions(electionInformation.getListUnion())
		);
	}

	private static Hashable fromElection(final ElectionType election) {
		return HashableList.of(
				HashableString.from(election.getElectionIdentification()),
				HashableString.from(election.getDomainOfInfluence()),
				HashableBigInteger.from(election.getTypeOfElection()),
				fromElectionDescriptions(election.getElectionDescription()),
				HashableBigInteger.from(election.getNumberOfMandates()),
				HashableString.from(Boolean.toString(election.isWriteInsAllowed())),
				HashableBigInteger.from(election.getCandidateAccumulation()),
				HashableBigInteger.from(election.getMinimalCandidateSelectionInList()),
				fromReferencedElections(election.getReferencedElection()),
				fromUiProperties(election.getUiProperties())
		);
	}

	private static Hashable fromElectionDescriptions(final ElectionDescriptionInformationType electionDescriptions) {
		return electionDescriptions.getElectionDescriptionInfo().stream().map(HashableContestConfigurationFactory::fromElectionDescription)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromElectionDescription(final ElectionDescriptionInformationType.ElectionDescriptionInfo electionDescriptionInfo) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(fromLanguage(electionDescriptionInfo.getLanguage()));
		elements.add(HashableString.from(electionDescriptionInfo.getElectionDescription()));
		if (electionDescriptionInfo.getElectionDescriptionShort() != null) {
			elements.add(HashableString.from(electionDescriptionInfo.getElectionDescriptionShort()));
		} else {
			elements.add(HashableString.from("no electionDescriptionShort value"));
		}

		return HashableList.from(elements);
	}

	private static Hashable fromReferencedElections(final List<ReferencedElectionInformationType> referencedElections) {
		return referencedElections.stream().map(HashableContestConfigurationFactory::fromReferencedElection).collect(HashableList.toHashableList());
	}

	private static Hashable fromReferencedElection(final ReferencedElectionInformationType referencedElection) {
		return HashableList.of(
				HashableString.from(referencedElection.getReferencedElection()),
				HashableBigInteger.from(referencedElection.getElectionRelation())
		);
	}

	private static Hashable fromUiProperties(
			@Nullable
			final UiPropertiesType uiProperties) {
		if (uiProperties == null) {
			return HashableString.from("no uiProperties value");
		} else {
			return uiProperties.getProperty().stream().map(HashableContestConfigurationFactory::fromUiProperty)
					.collect(HashableList.toHashableList());
		}
	}

	private static Hashable fromUiProperty(final PropertyType property) {
		return HashableList.of(
				HashableString.from(property.getKey()),
				HashableString.from(property.getValue())
		);
	}

	private static Hashable fromCandidates(final List<CandidateType> candidates) {
		return candidates.stream().map(HashableContestConfigurationFactory::fromCandidate).collect(HashableList.toHashableList());
	}

	private static Hashable fromCandidate(final CandidateType candidate) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(HashableString.from(candidate.getCandidateIdentification()));
		elements.add(HashableString.from(candidate.getMrMrs()));
		if (candidate.getTitle() != null) {
			elements.add(HashableString.from(candidate.getTitle()));
		} else {
			elements.add(HashableString.from("no title value"));
		}
		elements.add(HashableString.from(candidate.getFamilyName()));
		elements.add(HashableString.from(candidate.getFirstName()));
		elements.add(HashableString.from(candidate.getCallName()));
		elements.add(fromCandidateTextInformation(candidate.getCandidateText()));
		elements.add(HashableUtils.fromDate(candidate.getDateOfBirth()));
		elements.add(HashableString.from(candidate.getSex()));
		elements.add(fromIncumbent(candidate.getIncumbent()));
		elements.add(fromDwellingAddress(candidate.getDwellingAddress()));
		elements.add(fromSwiss(candidate.getSwiss()));
		elements.add(fromOccupationalTitleInformation(candidate.getOccupationalTitle()));
		elements.add(HashableBigInteger.from(candidate.getPosition()));
		elements.add(HashableString.from(candidate.getReferenceOnPosition()));
		if (candidate.getPartyAffiliation() != null) {
			elements.add(fromPartyAffiliationInformation(candidate.getPartyAffiliation()));
		}

		return HashableList.from(elements);
	}

	private static Hashable fromCandidateTextInformation(final CandidateTextInformationType candidateTexts) {
		return candidateTexts.getCandidateTextInfo().stream().map(HashableContestConfigurationFactory::fromCandidateText)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromCandidateText(final CandidateTextInformationType.CandidateTextInfo candidateText) {
		return HashableList.of(
				fromLanguage(candidateText.getLanguage()),
				HashableString.from(candidateText.getCandidateText())
		);
	}

	private static Hashable fromIncumbent(final IncumbentType incumbent) {
		return HashableList.of(HashableString.from(Boolean.toString(incumbent.isIncumbent())),
				fromIncumbentTexts(incumbent.getIncumbentText()));
	}

	private static Hashable fromIncumbentTexts(
			@Nullable
			final IncumbentTextType incumbentTexts) {
		if (incumbentTexts == null) {
			return HashableString.from("no incumbentText value");
		} else {
			return incumbentTexts.getIncumbentTextInfo().stream().map(HashableContestConfigurationFactory::fromIncumbentText)
					.collect(HashableList.toHashableList());
		}
	}

	private static Hashable fromIncumbentText(final IncumbentTextInfoType incumbentText) {
		return HashableList.of(
				fromLanguage(incumbentText.getLanguage()),
				HashableString.from(incumbentText.getIncumbentText())
		);
	}

	private static Hashable fromDwellingAddress(final DwellingAddressType dwellingAddress) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(HashableString.from(dwellingAddress.getStreet()));
		if (dwellingAddress.getHouseNumber() != null) {
			elements.add(HashableString.from(dwellingAddress.getHouseNumber()));
		} else {
			elements.add(HashableString.from("no houseNumber value"));
		}
		if (dwellingAddress.getSwissZipCode() != null) {
			elements.add(HashableBigInteger.from(BigInteger.valueOf(dwellingAddress.getSwissZipCode())));
		} else {
			elements.add(HashableString.from("no swissZipCode value"));
		}
		if (dwellingAddress.getForeignZipCode() != null) {
			elements.add(HashableString.from(dwellingAddress.getForeignZipCode()));
		} else {
			elements.add(HashableString.from("no foreignZipCode value"));
		}
		elements.add(HashableString.from(dwellingAddress.getTown()));
		return HashableList.from(elements);
	}

	private static Hashable fromSwiss(final CandidateType.Swiss swiss) {
		return swiss.getOrigin().stream().collect(HashableUtils.stringsToHashableList());
	}

	private static Hashable fromOccupationalTitleInformation(
			@Nullable
			final OccupationalTitleInformationType occupationalTitleInformation) {
		if (occupationalTitleInformation == null) {
			return HashableString.from("no occupationalTitleInformation value");
		} else {
			return occupationalTitleInformation.getOccupationalTitleInfo().stream().map(HashableContestConfigurationFactory::fromOccupationalTitle)
					.collect(HashableList.toHashableList());
		}
	}

	private static Hashable fromOccupationalTitle(final OccupationalTitleInformationType.OccupationalTitleInfo occupationalTitle) {
		return HashableList.of(
				fromLanguage(occupationalTitle.getLanguage()),
				HashableString.from(occupationalTitle.getOccupationalTitle())
		);
	}

	private static Hashable fromPartyAffiliationInformation(final PartyAffiliationformationType partyAffiliationformation) {
		return partyAffiliationformation.getPartyAffiliationInfo().stream().map(HashableContestConfigurationFactory::fromPartyAffiliation)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromPartyAffiliation(final PartyAffiliationformationType.PartyAffiliationInfo partyAffiliation) {
		return HashableList.of(
				fromLanguage(partyAffiliation.getLanguage()),
				HashableString.from(partyAffiliation.getPartyAffiliationLong()),
				HashableString.from(partyAffiliation.getPartyAffiliationShort())
		);
	}

	private static Hashable fromLists(final List<ListType> lists) {
		return lists.stream().map(HashableContestConfigurationFactory::fromList).collect(HashableList.toHashableList());
	}

	private static Hashable fromList(final ListType list) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(HashableString.from(list.getListIdentification()));
		elements.add(HashableString.from(list.getListIndentureNumber()));
		elements.add(fromListDescriptionInformation(list.getListDescription()));
		elements.add(HashableBigInteger.from(list.getListOrderOfPrecedence()));
		elements.add(HashableString.from(Boolean.toString(list.isListEmpty())));
		elements.add(fromCandidatePositions(list.getCandidatePosition()));
		elements.add(fromVarListTexts(list.getVarListText1()));
		elements.add(fromVarListTexts(list.getVarListText2()));

		return HashableList.from(elements);
	}

	private static Hashable fromListDescriptionInformation(final ListDescriptionInformationType listDescriptionInformation) {
		return listDescriptionInformation.getListDescriptionInfo().stream().map(HashableContestConfigurationFactory::fromListDescription)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromListDescription(final ListDescriptionInformationType.ListDescriptionInfo listDescription) {
		return HashableList.of(
				fromLanguage(listDescription.getLanguage()),
				HashableString.from(listDescription.getListDescription()),
				HashableString.from(listDescription.getListDescriptionShort())
		);
	}

	private static Hashable fromCandidatePositions(final List<CandidatePositionType> candidatePositions) {
		return candidatePositions.stream().map(HashableContestConfigurationFactory::fromCandidatePosition).collect(HashableList.toHashableList());
	}

	private static Hashable fromCandidatePosition(final CandidatePositionType candidatePosition) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(HashableString.from(candidatePosition.getCandidateListIdentification()));
		elements.add(HashableBigInteger.from(candidatePosition.getPositionOnList()));
		elements.add(HashableString.from(candidatePosition.getCandidateReferenceOnPosition()));
		if (candidatePosition.getCandidateIdentification() != null) {
			elements.add(HashableString.from(candidatePosition.getCandidateIdentification()));
		} else {
			elements.add(HashableString.from("no candidateIdentification value"));
		}
		elements.add(fromCandidateTextInformation(candidatePosition.getCandidateTextOnPosition()));

		return HashableList.from(elements);
	}

	private static Hashable fromVarListTexts(
			@Nullable
			final VarListTextType varListTexts) {
		if (varListTexts == null) {
			return HashableString.from("no varListText value");
		} else {
			return varListTexts.getVarListTextInfo().stream().map(HashableContestConfigurationFactory::fromVarListText)
					.collect(HashableList.toHashableList());
		}
	}

	private static Hashable fromVarListText(final VarListTextInfoType varListText) {
		return HashableList.of(
				fromLanguage(varListText.getLanguage()),
				HashableString.from(varListText.getVarListText())
		);
	}

	private static Hashable fromListUnions(final List<ListUnionType> listUnions) {
		return listUnions.stream().map(HashableContestConfigurationFactory::fromListUnion).collect(HashableList.toHashableList());
	}

	private static Hashable fromListUnion(final ListUnionType listUnion) {
		return HashableList.of(
				HashableString.from(listUnion.getListUnionIdentification()),
				fromListUnionDescriptions(listUnion.getListUnionDescription()),
				HashableBigInteger.from(listUnion.getListUnionType()),
				listUnion.getReferencedList().stream().collect(HashableUtils.stringsToHashableList())
		);
	}

	private static Hashable fromListUnionDescriptions(final ListUnionDescriptionType listUnionDescriptions) {
		return listUnionDescriptions.getListUnionDescriptionInfo().stream().map(HashableContestConfigurationFactory::fromListUnionDescription)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromListUnionDescription(final ListUnionDescriptionType.ListUnionDescriptionInfo listUnionDescription) {
		return HashableList.of(
				fromLanguage(listUnionDescription.getLanguage()),
				HashableString.from(listUnionDescription.getListUnionDescription())
		);
	}

	private static Hashable fromVoteInformations(final List<VoteInformationType> voteInformations) {
		return voteInformations.stream()
				.map(VoteInformationType::getVote)
				.map(HashableContestConfigurationFactory::fromVote).collect(HashableList.toHashableList());
	}

	private static Hashable fromVote(final VoteType vote) {
		return HashableList.of(
				HashableString.from(vote.getVoteIdentification()),
				HashableString.from(vote.getDomainOfInfluence()),
				fromVoteDescriptionInformation(vote.getVoteDescription()),
				fromBallots(vote.getBallot())
		);
	}

	private static Hashable fromVoteDescriptionInformation(final VoteDescriptionInformationType voteDescriptionInformation) {
		return voteDescriptionInformation.getVoteDescriptionInfo().stream().map(HashableContestConfigurationFactory::fromVoteDescription)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromVoteDescription(final VoteDescriptionInformationType.VoteDescriptionInfo voteDescription) {
		return HashableList.of(
				fromLanguage(voteDescription.getLanguage()),
				HashableString.from(voteDescription.getVoteDescription())
		);
	}

	private static Hashable fromBallots(final List<BallotType> ballots) {
		return ballots.stream().map(HashableContestConfigurationFactory::fromBallot).collect(HashableList.toHashableList());
	}

	private static Hashable fromBallot(final BallotType ballot) {
		// As per the XSD, a ballot is either
		// - a standard ballot OR
		// - a variant ballot
		final boolean isStandard = ballot.getStandardBallot() != null;
		return HashableList.of(
				HashableString.from(ballot.getBallotIdentification()),
				HashableBigInteger.from(ballot.getBallotPosition()),
				fromBallotDescriptionInformation(ballot.getBallotDescription()),
				isStandard ? fromStandardBallot(ballot.getStandardBallot()) : fromVariantBallot(ballot.getVariantBallot())
		);
	}

	private static Hashable fromBallotDescriptionInformation(final BallotDescriptionInformationType ballotDescriptionInformation) {
		return ballotDescriptionInformation.getBallotDescriptionInfo().stream().map(HashableContestConfigurationFactory::fromBallotDescription)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromBallotDescription(final BallotDescriptionInformationType.BallotDescriptionInfo ballotDescription) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(fromLanguage(ballotDescription.getLanguage()));
		elements.add(HashableString.from(ballotDescription.getBallotDescriptionLong()));
		if (ballotDescription.getBallotDescriptionShort() != null) {
			elements.add(HashableString.from(ballotDescription.getBallotDescriptionShort()));
		} else {
			elements.add(HashableString.from("no ballotDescriptionShort value"));
		}

		return HashableList.from(elements);
	}

	private static Hashable fromStandardBallot(final StandardBallotType standardBallot) {
		return HashableList.of(
				HashableString.from(standardBallot.getQuestionIdentification()),
				HashableBigInteger.from(standardBallot.getAnswerType()),
				fromBallotQuestions(standardBallot.getBallotQuestion()),
				fromAnswers(standardBallot.getAnswer())
		);
	}

	private static Hashable fromBallotQuestions(final BallotQuestionType ballotQuestions) {
		return ballotQuestions.getBallotQuestionInfo().stream().map(HashableContestConfigurationFactory::fromBallotQuestion)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromBallotQuestion(final BallotQuestionType.BallotQuestionInfo question) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(fromLanguage(question.getLanguage()));
		if (question.getBallotQuestionTitle() != null) {
			elements.add(HashableString.from(question.getBallotQuestionTitle()));
		} else {
			elements.add(HashableString.from("no ballotQuestionTitle value"));
		}
		elements.add(HashableString.from(question.getBallotQuestion()));

		return HashableList.from(elements);
	}

	private static Hashable fromAnswers(final List<StandardAnswerType> answers) {
		return answers.stream().map(HashableContestConfigurationFactory::fromAnswer).collect(HashableList.toHashableList());
	}

	private static Hashable fromAnswer(final StandardAnswerType answer) {
		final List<Hashable> elements = new ArrayList<>();
		elements.add(HashableString.from(answer.getAnswerIdentification()));
		elements.add(HashableBigInteger.from(answer.getAnswerPosition()));
		elements.add(HashableString.from(answer.getStandardAnswerType()));
		if (answer.isHiddenAnswer() != null) {
			elements.add(HashableString.from(Boolean.toString(answer.isHiddenAnswer())));
		} else {
			elements.add(HashableString.from("no hiddenAnswer value"));
		}
		elements.add(fromAnswerInfos(answer.getAnswerInfo()));
		return HashableList.from(elements);
	}

	private static Hashable fromAnswerInfos(final List<AnswerInformationType> answerInformations) {
		return answerInformations.stream().map(HashableContestConfigurationFactory::fromAnswerInfo).collect(HashableList.toHashableList());
	}

	private static Hashable fromAnswerInfo(final AnswerInformationType answerInformation) {
		return HashableList.of(
				fromLanguage(answerInformation.getLanguage()),
				HashableString.from(answerInformation.getAnswer())
		);
	}

	private static Hashable fromVariantBallot(final VariantBallotType variantBallot) {
		return HashableList.of(
				variantBallot.getStandardQuestion().stream().map(HashableContestConfigurationFactory::fromStandardQuestion)
						.collect(HashableList.toHashableList()),
				variantBallot.getTieBreakQuestion().stream().map(HashableContestConfigurationFactory::fromTiebreakQuestion)
						.collect(HashableList.toHashableList())
		);
	}

	private static Hashable fromStandardQuestion(final StandardQuestionType question) {
		return HashableList.of(
				HashableString.from(question.getQuestionIdentification()),
				HashableBigInteger.from(question.getQuestionPosition()),
				HashableString.from(question.getQuestionNumber()),
				HashableBigInteger.from(question.getAnswerType()),
				fromBallotQuestions(question.getBallotQuestion()),
				fromAnswers(question.getAnswer())
		);
	}

	private static Hashable fromTiebreakQuestion(final TieBreakQuestionType question) {
		return HashableList.of(
				HashableString.from(question.getQuestionIdentification()),
				HashableBigInteger.from(question.getQuestionPosition()),
				HashableString.from(question.getQuestionNumber()),
				HashableBigInteger.from(question.getAnswerType()),
				fromBallotQuestions(question.getBallotQuestion()),
				fromTiebreakAnswers(question.getAnswer())
		);
	}

	private static Hashable fromTiebreakAnswers(final List<TiebreakAnswerType> answers) {
		return answers.stream().map(HashableContestConfigurationFactory::fromTiebreakAnswer).collect(HashableList.toHashableList());
	}

	private static Hashable fromTiebreakAnswer(final TiebreakAnswerType answer) {
		return HashableList.of(
				HashableString.from(answer.getAnswerIdentification()),
				HashableBigInteger.from(answer.getAnswerPosition()),
				HashableString.from(answer.getStandardQuestionReference()),
				HashableString.from(Boolean.toString(answer.isHiddenAnswer())),
				fromAnswerInfos(answer.getAnswerInfo())
		);
	}

	private static Hashable fromAuthorizations(final AuthorizationsType authorizations) {
		return authorizations.getAuthorization().stream().map(HashableContestConfigurationFactory::fromAuthorization)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromAuthorization(final AuthorizationType authorization) {
		return HashableList.of(
				HashableString.from(authorization.getAuthorizationIdentification()),
				HashableString.from(authorization.getAuthorizationName()),
				HashableString.from(authorization.getAuthorizationAlias()),
				HashableString.from(Boolean.toString(authorization.isAuthorizationTest())),
				HashableUtils.fromDate(authorization.getAuthorizationFromDate()),
				HashableUtils.fromDate(authorization.getAuthorizationToDate()),
				HashableBigInteger.from(authorization.getAuthorizationGracePeriod()),
				fromAuthorizationObjects(authorization.getAuthorizationObject())
		);
	}

	private static Hashable fromAuthorizationObjects(final List<AuthorizationObjectType> authorizationObjects) {
		return authorizationObjects.stream().map(HashableContestConfigurationFactory::fromAuthorizationObject).collect(HashableList.toHashableList());
	}

	private static Hashable fromAuthorizationObject(final AuthorizationObjectType authorizationObject) {
		return HashableList.of(
				fromDomainOfInfluence(authorizationObject.getDomainOfInfluence()),
				fromCountingCircle(authorizationObject.getCountingCircle())
		);
	}

	private static Hashable fromDomainOfInfluence(final DomainOfInfluenceType domainOfInfluence) {
		return HashableList.of(
				HashableString.from(domainOfInfluence.getId()),
				HashableString.from(domainOfInfluence.getCantonCode()),
				HashableString.from(domainOfInfluence.getType()),
				HashableString.from(domainOfInfluence.getLocalId())
		);
	}

	private static Hashable fromCountingCircle(final CountingCircleType countingCircle) {
		return HashableList.of(
				HashableString.from(countingCircle.getId()),
				HashableString.from(countingCircle.getName())
		);
	}

	private static Hashable fromRegister(final RegisterType register) {
		return register.getVoter().stream().map(HashableContestConfigurationFactory::fromVoter).collect(HashableList.toHashableList());
	}

	static Hashable fromVoter(final VoterType voter) {
		return HashableList.of(
				HashableString.from(voter.getVoterIdentification()),
				HashableString.from(voter.getAuthorization()),
				fromExtendedAuthenticationKeys(voter.getExtendedAuthenticationKeys()),
				HashableString.from(voter.getSex().value()),
				HashableString.from(voter.getVoterType().value()),
				fromPerson(voter.getPerson())
		);
	}

	private static Hashable fromExtendedAuthenticationKeys(final ExtendedAuthenticationKeysType extendedAuthenticationKeys) {
		return extendedAuthenticationKeys.getExtendedAuthenticationKey().stream()
				.map(HashableContestConfigurationFactory::fromExtendedAuthenticationKey)
				.collect(HashableList.toHashableList());
	}

	private static Hashable fromExtendedAuthenticationKey(final ExtendedAuthenticationKeyType extendedAuthenticationKey) {
		return HashableList.of(
				HashableString.from(extendedAuthenticationKey.getName()),
				HashableString.from(extendedAuthenticationKey.getValue())
		);
	}

	private static Hashable fromPerson(
			@Nullable
			final PersonType person) {
		if (person == null) {
			return HashableString.from("no person information");
		} else {
			return HashableList.of(
					HashableString.from(person.getOfficialName()),
					HashableString.from(person.getFirstName()),
					HashableString.from(person.getSex()),
					HashableUtils.fromDate(person.getDateOfBirth()),
					fromLanguage(person.getLanguageOfCorrespondance()),
					HashableString.from(person.getResidenceCountryId()),
					fromMunicipality(person.getMunicipality()),
					fromPhysicalAddress(person.getPhysicalAddress()),
					fromElectronicAddresses(person.getElectronicAddress())
			);
		}
	}

	private static Hashable fromMunicipality(final PersonType.Municipality municipality) {
		return HashableList.of(
				HashableBigInteger.from(BigInteger.valueOf(municipality.getMunicipalityId())),
				HashableString.from(municipality.getMunicipalityName())
		);
	}

	private static Hashable fromPhysicalAddress(final PhysicalAddressType physicalAddress) {
		return HashableList.of(
				HashableString.from(physicalAddress.getMrMrs()),
				HashableString.from(physicalAddress.getTitle()),
				HashableString.from(physicalAddress.getFirstName()),
				HashableString.from(physicalAddress.getLastName()),
				HashableString.from(physicalAddress.getStreet()),
				HashableString.from(physicalAddress.getHouseNumber()),
				HashableString.from(physicalAddress.getDwellingNumber()),
				HashableString.from(physicalAddress.getPostOfficeBoxText()),
				HashableBigInteger.from(BigInteger.valueOf(physicalAddress.getPostOfficeBoxNumber())),
				HashableString.from(physicalAddress.getZipCode()),
				HashableString.from(physicalAddress.getTown()),
				HashableString.from(physicalAddress.getCountry()),
				physicalAddress.getBelowTitleLine().stream().collect(HashableUtils.stringsToHashableList()),
				physicalAddress.getBelowNameLine().stream().collect(HashableUtils.stringsToHashableList()),
				physicalAddress.getBelowStreetLine().stream().collect(HashableUtils.stringsToHashableList()),
				physicalAddress.getBelowPostOfficeBoxLine().stream().collect(HashableUtils.stringsToHashableList()),
				physicalAddress.getBelowTownLine().stream().collect(HashableUtils.stringsToHashableList()),
				physicalAddress.getBelowCountryLine().stream().collect(HashableUtils.stringsToHashableList()),
				HashableString.from(physicalAddress.getFrankingArea().value())
		);
	}

	private static Hashable fromElectronicAddresses(final List<ElectronicAddressType> electronicAddresses) {
		return electronicAddresses.stream().map(HashableContestConfigurationFactory::fromElectronicAddress).collect(HashableList.toHashableList());
	}

	private static Hashable fromElectronicAddress(final ElectronicAddressType electronicAddress) {
		return HashableList.of(
				HashableBigInteger.from(BigInteger.valueOf(electronicAddress.getElectronicAddressType())),
				HashableString.from(electronicAddress.getElectronicAddressValue())
		);
	}
}
