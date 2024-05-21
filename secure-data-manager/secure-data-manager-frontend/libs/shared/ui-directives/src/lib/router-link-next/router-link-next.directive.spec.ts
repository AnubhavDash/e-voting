import {RouterLinkNextDirective} from './router-link-next.directive';
import {RouterLink} from "@angular/router";
import {RoutingService} from "@sdm/shared-ui-services";

describe('RouterLinkNextDirective', () => {
  it('should create an instance', () => {
    const directive = new RouterLinkNextDirective({} as RouterLink, {
      getLinkToNextStep: () => {
      }
    } as RoutingService);
    expect(directive).toBeTruthy();
  });
});
