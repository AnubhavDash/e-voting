import { Directive, Input, TemplateRef, ViewContainerRef } from '@angular/core';

@Directive({
  selector: '[swpParagraphs]',
})
export class ParagraphsTestingDirective {
  constructor(
    private readonly templateRef: TemplateRef<{ paragraphKey: string }>,
    private readonly viewContainer: ViewContainerRef,
  ) {
  }

  @Input() set swpParagraphs(translationKey: string | undefined) {
    if (translationKey) {
      this.viewContainer.createEmbeddedView(this.templateRef, { paragraphKey: translationKey });
    }
  }
}
