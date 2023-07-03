/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { QuestionsTestingComponent } from './components/questions-testing.component';
import { ParagraphsTestingDirective } from './directives/paragraphs-testing.directive';

@NgModule({
  declarations: [
    QuestionsTestingComponent,
    ParagraphsTestingDirective,
  ],
  imports: [
    CommonModule,
  ],
  exports: [
    QuestionsTestingComponent,
    ParagraphsTestingDirective,
  ],
})
export class SharedTestingModule {
}
