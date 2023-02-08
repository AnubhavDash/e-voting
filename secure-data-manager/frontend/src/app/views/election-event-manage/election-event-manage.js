/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
/*jshint maxparams: 13 */
export default angular
  .module('election-event-manage', [])
  .controller('election-event-manage', function (
    $scope,
    $rootScope,
    sessionService,
    endpoints,
    $http,
    $state,
    $mdDialog,
    $q,
    gettextCatalog,
    settler,
    $mdToast,
    toastCustom,
    entitiesCounterService,
  ) {
    'use strict';

    const electionEventIdPattern = '{electionEventId}';

    const SYNCHRONIZE_MSG_ID = 'Synchronize';
    const SYNCHRONIZE_ERROR_MSG_ID = 'Synchronization failed due to connectivity errors';

    // set state to be used in the HTML template
    $scope.state = $state.current.name;
    $rootScope.$on('$stateChangeSuccess', function (event, toState) {
      $scope.state = toState.name;
    });


    $scope.synchronizeInTabs = function () {
      sessionService.startSync();
      $scope.errors = {};

      const URLsToSynchronize = [
        endpoints.host() + endpoints.preconfiguration,
        (endpoints.host() + endpoints.synchronizeVoterPortalEEID).replace(
          electionEventIdPattern,
          sessionService.getSelectedElectionEvent().id,
        ),
        (endpoints.host() + endpoints.updateComputationStatus).replace(
          electionEventIdPattern,
          sessionService.getSelectedElectionEvent().id,
        )
      ];

      try {
        $q.allSettled(
          URLsToSynchronize.map(function (URL) {
            return $http.post(URL);
          }),
        ).then(function (responses) {
          sessionService.stopSync();
          const settled = settler.settle(responses);
          if (settled.ok) {
            entitiesCounterService.getTheMainItemsCount();
            entitiesCounterService.getElectionEventInfo(
              sessionService.getSelectedElectionEvent(),
            );
            switch ($state.current.name) {
              case 'ballots':
                $rootScope.$broadcast('refresh-ballots');
                break;
              case 'voting-cards':
                $rootScope.$broadcast('refresh-voting-card-sets');
                break;
              case 'electoral-authorities':
                $rootScope.$broadcast('refresh-authorities');
                break;
              case 'ballot-boxes':
                $rootScope.$broadcast('refresh-ballot-boxes');
                break;
              default:
                break;
            }
          } else {
            $scope.errors.synchronizeFailed = true;
            $mdDialog.show(
              $mdDialog.customAlert({
                locals: {
                  title: gettextCatalog.getString(SYNCHRONIZE_MSG_ID),
                  content: gettextCatalog.getString(SYNCHRONIZE_ERROR_MSG_ID),
                },
              }),
            );
          }
        });
      } catch (e) {
        sessionService.stopSync();
        $scope.data.message = e;
      }
    };

    $scope.activateAdminBoard = function () {
      // Dummy Admin board activation
      const adminBoardId = sessionService.getSelectedElectionEvent().administrationAuthority.id;
      (sessionService.getAdminBoards() || []).forEach(function (adminBoard) {
        if (adminBoard.id === adminBoardId) {
          sessionService.setSelectedAdminBoard(adminBoard);
        }
      });
    };

    $scope.deactivateAdminBoard = function () {
      // Dummy Admin board deactivation
      sessionService.setSelectedAdminBoard(null);
    };

    $scope.isAdminAuthorityActivated = function () {
      // Dummy Admin board activated status check
      const adminBoard = sessionService.getSelectedAdminBoard();
      return adminBoard && adminBoard.id;
    };
  });
