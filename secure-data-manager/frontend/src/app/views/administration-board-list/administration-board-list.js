/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/*jshint maxparams: 13 */
/*jshint maxlen: 1800 */

import dialogShowMembersTemplate from '../dialogs/dialog-show-members.html';

export default angular
	.module('administration-board-list', ['app.dialogs'])
	.controller('administration-board-list', function (
		$scope,
		$mdDialog,
		sessionService,
		endpoints,
		$http,
		$mdToast,
		$timeout,
		$q,
		CustomDialog,
		gettextCatalog,
		toastCustom,
	) {
		// initialize & populate view
		let alreadySync = false;
		$scope.alert = '';
		$scope.selectedAuthority = null;
		$scope.adminBoardMembers = [];
		$scope.showMembersDialogTitle = '';

		$scope.checkAutoSynch = function () {
			if (sessionService.isSync()) {
				alreadySync = true;
			}

			// perform autosync if needed

			if (
				!alreadySync &&
				(!$scope.administrationBoards ||
					$scope.administrationBoards.length === 0)
			) {
				alreadySync = true;
				$scope.synchronize();
			}
		};

		$scope.showMembers = function (adminBoardId, ev) {
			$scope.showMembersDialogTitle = gettextCatalog.getString(
				'Administration Board Members',
			);
			$scope.adminBoardMembers = [];
			$scope.administrationBoards.forEach(function (adminBoard) {
				if (adminBoard.id === adminBoardId) {
					adminBoard.administrationBoard.forEach(function (adminBoardMember) {
						$scope.adminBoardMembers.push(adminBoardMember);
					});
				}
			});

			$scope.listOfMembers = $scope.adminBoardMembers;
			$scope.closeDialog = () => $mdDialog.cancel();
			$mdDialog.show({
				template: dialogShowMembersTemplate,
				parent: angular.element(document.body),
				targetEvent: ev,
				clickOutsideToClose: true,
				scope: $scope,
				escapeToClose: true,
				preserveScope: true,
			});
		};

		$scope.checkSelected = function () {
			return !$scope.selectedAuthority;
		};

		$scope.isConstituteVisible = function () {
			return sessionService.isSetupMode();
		};

		$scope.checkSelectedText = function () {
			const check = $scope.checkSelected();
			const selectAdminBoardText = gettextCatalog.getString(
				'Please select first an Administration board',
			);

			return check ? selectAdminBoardText : '';
		};

		$scope.uniqueChoice = function (adminBoardsList, adminBoard) {
			if (adminBoard.selected) {
				adminBoardsList.forEach(function (a) {
					if (a.id !== adminBoard.id) {
						a.selected = false;
					}
				});
			}

			if (adminBoard.selected) {
				$scope.selectedAuthority = adminBoard;
				$scope.selectedAuthority.ready = false;
			} else {
				$scope.selectedAuthority = null;
			}

			sessionService.setSelectedAdminBoard($scope.selectedAuthority);

			$scope.adminBoardMembers = [];
			$scope.administrationBoards.forEach(function (a) {
				if (a.id === adminBoard.id) {
					$scope.adminBoardMembers = a.administrationBoard;
				}
			});
		};

		$scope.constituteAdminBoard = function () {
			if ($scope.selectedAuthority.status !== 'LOCKED') {
				new CustomDialog()
					.title(gettextCatalog.getString('Constitute administration board'))
					.cannotPerform(gettextCatalog.getString('Administration Board'))
					.show();
				return;
			}

			const successCallback = function successCallback() {
				$scope.selectedAuthority.ready = true;
				sessionService.setSelectedAdminBoard($scope.selectedAuthority);

				$scope.listAdminBoards();

				$mdToast.show(
					toastCustom.topCenter(
						gettextCatalog.getString('Administration board successfully constituted'),
						'success',
					),
				);
			};

			const errorCallback = function errorCallback() {
				new CustomDialog()
					.title('Error')
					.error()
					.show();
			};

			// Dummy Admin board constitution
			const url =
				endpoints.host() +
				endpoints.constituteAdminBoard
					.replace('{electionEventId}', $scope.selectedElectionEventId)
					.replace('{adminBoardId}', $scope.selectedAuthority.id);

			const passwords = [];
			const membersPasswords = ['Password_AB1', 'Password_AB2'];
			membersPasswords.forEach(pwd => passwords.push([...pwd]));
			$http.post(url, passwords).then(successCallback, errorCallback);
		};

		$scope.capitalizeFirstLetter = function (string) {
			const lowerCaseString = string.toLowerCase();
			return (
				lowerCaseString.charAt(0).toUpperCase() + lowerCaseString.slice(1)
			);
		};
	});
