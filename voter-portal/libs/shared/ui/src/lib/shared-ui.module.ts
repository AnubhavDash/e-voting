/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterModule} from '@angular/router';
import {NgbAccordionModule, NgbModalModule, NgbTooltipModule} from '@ng-bootstrap/ng-bootstrap';
import {ConfirmationModalComponent} from './confirmation/confirmation-modal/confirmation-modal.component';
import {BackendErrorComponent} from './backend-error/backend-error.component';
import {FAQModalComponent} from './faq/faq-modal/faq-modal.component';
import {ProgressModalComponent} from './progress/progress-modal/progress-modal.component';
import {TranslateModule} from '@ngx-translate/core';
import {SharedIconsModule} from '@swiss-post/shared/icons';
import {MarkdownPipe} from './markdown/markdown.pipe';
import {SharedConfigurationModule} from '@swiss-post/shared/configuration';
import {AccordionComponent} from './accordion/accordion.component';
import {ClearableInputComponent} from './clearable-input/clearable-input.component';
import { ParagraphsDirective } from './paragraphs/paragraphs.directive';

@NgModule({
  imports: [
    CommonModule,
    RouterModule,
    TranslateModule,
    NgbModalModule,
    NgbAccordionModule,
    NgbTooltipModule,
    SharedIconsModule,
    SharedConfigurationModule,
  ],
  declarations: [
    FAQModalComponent,
    BackendErrorComponent,
    ProgressModalComponent,
    MarkdownPipe,
    AccordionComponent,
    ClearableInputComponent,
    ConfirmationModalComponent,
    ParagraphsDirective,
  ],
  exports: [
    FAQModalComponent,
    BackendErrorComponent,
    ProgressModalComponent,
    MarkdownPipe,
    AccordionComponent,
    ClearableInputComponent,
    ConfirmationModalComponent,
    ParagraphsDirective,
  ],
})
export class SharedUiModule {
}
