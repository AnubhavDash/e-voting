/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
import { Directive, Input, TemplateRef, ViewContainerRef } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { race } from 'rxjs';
import { take, tap } from 'rxjs/operators';

@Directive({
  selector: '[swpParagraphs]',
})
export class ParagraphsDirective {
  translationKey: string | undefined;

  constructor(
    private readonly templateRef: TemplateRef<{ paragraphKey: string }>,
    private readonly viewContainer: ViewContainerRef,
    private readonly translate: TranslateService,
  ) {
  }

  @Input() set swpParagraphs(translationKey: string | undefined) {
    if (!translationKey) {
      return;
    }

    this.translationKey = translationKey;

    const singleParagraph$ = this.translate.get(translationKey)
      .pipe(tap(() => this.showSingleParagraph()));

    const multipleParagraphs$ = this.translate.get(`${translationKey}.p1`)
      .pipe(tap(() => this.showMultipleParagraphs()));

    race(singleParagraph$, multipleParagraphs$).pipe(take(1)).subscribe();
  }

  private showSingleParagraph(): void {
    this.viewContainer.createEmbeddedView(this.templateRef, { paragraphKey: this.translationKey });
  }

  private showMultipleParagraphs(): void {
    let position = 1;
    let paragraphKey: string;
    while ((paragraphKey = `${this.translationKey}.p${position}`) && this.translationExists(paragraphKey)) {
      this.viewContainer.createEmbeddedView(this.templateRef, { paragraphKey });
      position++;
    }
  }

  private translationExists(key: string): boolean {
    const translation = this.translate.instant(key);
    return translation && translation !== key;
  }
}
